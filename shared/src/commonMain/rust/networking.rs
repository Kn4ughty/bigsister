use std::sync::{Arc, Mutex};

use serde::{Deserialize, Serialize};

use reqwest::{RequestBuilder, Response, StatusCode};

use crate::KeyProvider;
use crate::{error::AppError, openmls_control::MlsMessage, storage::AppStorage};

#[derive(uniffi::Object, Debug)]
pub struct NetworkManager {
    db: Mutex<AppStorage>,
    remote_server_url: reqwest::Url,
    client: reqwest::Client,
    user_id: String,
    user_password: String,
}

#[uniffi::export(async_runtime = "tokio")]
impl NetworkManager {
    /// `remote_server_url` should be a url starting with "https://"
    #[uniffi::constructor]
    pub fn new(
        // this has to be a String because PathBuf is not unffi::Lift.
        // Also cannot be `impl AsRef<Path>` because generics are not supported over FFI
        mut path: String,
        remote_server_url: String,
        key_provider: Arc<dyn KeyProvider>,
        user_id: String,
        user_password: String,
    ) -> Result<Self, AppError> {
        let db = AppStorage::new_in_dir(&path, key_provider)?;

        let client = reqwest::Client::new();

        let remote_server_url = reqwest::Url::parse(&remote_server_url)?;

        // Must be https in production. Should prevent accidental mistakes
        #[cfg(not(test))]
        assert_eq!(remote_server_url.scheme(), "https");

        if !path.ends_with("/") {
            path.push('/');
        }

        Ok(Self {
            db: Mutex::new(db),
            remote_server_url,
            client,
            user_id,
            user_password,
        })
    }

    /// Returns a bool indicating if the account was created (true), or if it already existed (false)
    pub async fn create_server_account_if_does_not_exist(&self) -> Result<bool, AppError> {
        {
            let db = self.db.lock()?;
            if db.is_account_creation_confirmed()? {
                return Ok(false);
            }
        }

        let response = self
            .req_with_auth(self.client.post(self.remote_server_url.join("/v1/create")?))
            .send()
            .await?;

        match response.status() {
            StatusCode::OK => {
                let db = self.db.lock()?;
                db.set_account_creation_confirmed(true)?;
                Ok(true)
            }
            StatusCode::BAD_REQUEST => {
                log::warn!(
                    "Account was created on server with these creds, but wasn't confirmed in the db. This is kinda a weird state"
                );
                let db = self.db.lock()?;
                db.set_account_creation_confirmed(true)?;
                Ok(false)
            }
            StatusCode::INTERNAL_SERVER_ERROR => Err(Self::server_error(response).await),
            _ => Err(Self::generic_server_error(response).await),
        }
    }

    pub async fn send_pending_messages(&self) -> Result<(), AppError> {
        let send_request = {
            let db = self.db.lock()?;
            let messages = db.pop_message_queue()?;

            SendRequests(messages)
        };

        self.send_messages(send_request).await?;

        Ok(())
    }

    pub async fn poll_messages(&self) -> Result<Vec<MlsMessage>, AppError> {
        let response = self
            .req_with_auth(self.client.get(self.remote_server_url.join("/v1/poll")?))
            .send()
            .await?;

        match response.status() {
            StatusCode::OK => {}
            StatusCode::UNAUTHORIZED => {
                let fmt_string = format!(
                    "Unable to poll messages. Got 401 unauthorised. response: {response:?}"
                );
                log::error!("{}", fmt_string);
                return Err(AppError::UnauthorisedServerError(fmt_string));
            }
            StatusCode::INTERNAL_SERVER_ERROR => return Err(Self::server_error(response).await),
            _ => return Err(Self::generic_server_error(response).await),
        }

        let bytes = response.bytes().await?;

        let deserialised: PollResponse = serde_cbor::from_slice(&bytes)?;

        // hope this isn't expensive cause this can be refactored to remove the map and collect ...
        let out = deserialised
            .0
            .into_iter()
            .map(|message| MlsMessage { bytes: message })
            .collect();

        Ok(out)
    }
}

impl NetworkManager {
    fn req_with_auth(&self, request: RequestBuilder) -> RequestBuilder {
        request
            .header("User", self.user_id.clone())
            .header("Passkey", self.user_password.clone())
    }

    async fn server_error(response: Response) -> AppError {
        AppError::InternalServerError {
            endpoint: response.url().to_string(),
            response: format!("{:?}", response.text().await),
        }
    }

    async fn generic_server_error(response: Response) -> AppError {
        AppError::GenericError(format!(
            "Unknown server response status {:?}. body: {:?}",
            response.status(),
            response.text().await
        ))
    }

    async fn send_messages(&self, send_request: SendRequests) -> Result<(), AppError> {
        let response = self
            .req_with_auth(self.client.post(self.remote_server_url.join("/v1/send")?))
            .body(serde_cbor::ser::to_vec(&send_request)?)
            .send()
            .await?;

        match response.status() {
            reqwest::StatusCode::OK => Ok(()),

            reqwest::StatusCode::UNAUTHORIZED => Err(AppError::UnauthorisedServerError(format!(
                "got unauthorised send message response. {:#?}",
                response
            ))),
            reqwest::StatusCode::INTERNAL_SERVER_ERROR => Err(Self::server_error(response).await),
            _ => Err(Self::generic_server_error(response).await),
        }
    }
}

#[derive(Debug, Deserialize, Serialize)]
pub struct SendRequests(pub Vec<SendRequest>);

#[derive(Debug, Deserialize, Serialize)]
pub struct SendRequest {
    pub recipient: String,
    pub message_blob: Vec<u8>,
}

#[derive(Debug, Serialize, Deserialize)]
pub struct PollResponse(pub Vec<Vec<u8>>);

#[cfg(test)]
mod tests {

    use crate::{
        client_messaging,
        networking::NetworkManager,
        openmls_control::{PendingProccessedMessageOutput, TestingAppState},
    };

    fn get_bigsister_address() -> String {
        let Ok(out) = std::env::var("BIGSISTER_ADDRESS") else {
            panic!(
                "BIGSISTER_ADDRESS environment variable not set. Please ensure the server is running, and set it to something like: `BIGSISTER_ADDRESS=http://127.0.0.1:8000`"
            )
        };
        out
    }

    fn make_nm_from_testingappstate(
        t_app_state: &TestingAppState,
        remote_server_url: String,
    ) -> NetworkManager {
        NetworkManager::new(
            t_app_state.path.to_str().unwrap().to_string(),
            remote_server_url,
            t_app_state.key_provider.clone(),
            t_app_state.app_state.user_credential.value.to_string(),
            String::from("TEST-PASSWORD"),
        )
        .unwrap()
    }

    #[tokio::test]
    async fn two_clients_talk_over_network() {
        let remote_server_url = get_bigsister_address();

        let wrapped_client1 = TestingAppState::new();
        let wrapped_client2 = TestingAppState::new();

        let client1 = wrapped_client1.get_app_state();
        let client2 = wrapped_client2.get_app_state();

        let nm1 = make_nm_from_testingappstate(&wrapped_client1, remote_server_url.clone());
        let nm2 = make_nm_from_testingappstate(&wrapped_client2, remote_server_url.clone());

        assert!(nm1.create_server_account_if_does_not_exist().await.unwrap());
        assert!(nm2.create_server_account_if_does_not_exist().await.unwrap());

        // client1 sends a group invite
        {
            client1
                .queue_group_welcome_from_raw_key_package(client2.get_key_package_bytes().unwrap())
                .unwrap();
            nm1.send_pending_messages().await.unwrap();
        }

        // client 2 receives it from the server
        {
            let messages = nm2.poll_messages().await.unwrap();

            assert_eq!(messages.len(), 1);

            for message in messages {
                let output = client2.process_message_in(message).unwrap();

                match output {
                    crate::openmls_control::PendingProccessedMessageOutput::PendingGroupInvite(
                        invite,
                    ) => client2.accept_group_invite(&invite).unwrap(),
                    unexpected => panic!("Unexpected message received: {unexpected:?}"),
                };
            }
        }

        let location_update = client_messaging::LocationUpdate {
            lat: 41.943321,
            long: -87.676881,
            error: 0.0,
            time: 1798890483,
        };

        // client1 sends a location update
        {
            client1
                .queue_client_message(
                    &client_messaging::ClientMessageVariant::LocationUpdate(location_update),
                    &client2.user_credential.value,
                )
                .unwrap();
            nm1.send_pending_messages().await.unwrap();
        }

        // client2 receives it
        {
            let messages = nm2.poll_messages().await.unwrap();

            for message in messages {
                let output = client2.process_message_in(message).unwrap();

                match output {
                    crate::openmls_control::PendingProccessedMessageOutput::UnhandledClientVariant(
                        client_messaging::ClientMessageVariant::LocationUpdate(l),
                    ) => {
                        assert_eq!(location_update, l)
                    }
                    unexpected => panic!("Unexpected message received: {unexpected:?}"),
                }
            }
        }

        let new_client2_name = String::from("Clementine2");

        let new_client2_pfp = vec![104, 105, 105, 105, 32, 58, 51];

        // client2 updates their name, and their pfp
        {
            client2
                .queue_update_display_name(new_client2_name.clone())
                .unwrap();

            assert_eq!(
                client2
                    .get_display_name_for_user(&client2.user_credential.value)
                    .unwrap(),
                Some(Some(new_client2_name.clone()))
            );

            client2.queue_update_pfp(&new_client2_pfp).unwrap();

            assert_eq!(
                client2
                    .get_pfp_for_user(&client2.user_credential.value)
                    .unwrap(),
                Some(Some(new_client2_pfp.clone()))
            );

            nm2.send_pending_messages().await.unwrap();
        }

        // client1 receives it
        {
            let messages = nm1.poll_messages().await.unwrap();

            assert_eq!(messages.len(), 2);

            for message in messages {
                let output = client1.process_message_in(message).unwrap();
                assert_eq!(output, PendingProccessedMessageOutput::NothingToDo)
            }

            let transmitted_name = client1
                .get_display_name_for_user(&client2.user_credential.value)
                .unwrap();

            assert_eq!(transmitted_name, Some(Some(new_client2_name)));

            let transmitted_pfp = client1
                .get_pfp_for_user(&client2.user_credential.value)
                .unwrap();

            assert_eq!(transmitted_pfp, Some(Some(new_client2_pfp)));
        }
    }
}
