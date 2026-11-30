use rocket::Data;
use rocket::data::Outcome as DataOutcome;
use rocket::data::{FromData, ToByteUnit};
use rocket::http::Status;
use rocket::request::Outcome as RequestOutcome;
use rocket::request::{FromRequest, Request};
use serde::{Deserialize, Serialize};

#[derive(Debug)]
pub struct AuthInfo {
    pub uuid: String,
    pub passkey: String,
}

#[rocket::async_trait]
impl<'r> FromRequest<'r> for AuthInfo {
    type Error = DeserialisationError;

    async fn from_request(req: &'r Request<'_>) -> RequestOutcome<Self, Self::Error> {
        log::info!("Parsing!");

        match (
            req.headers().get_one("User"),
            req.headers().get_one("Passkey"),
        ) {
            (None, _) => {
                RequestOutcome::Error((Status::BadRequest, DeserialisationError::UUIDMissing))
            }
            (_, None) => {
                RequestOutcome::Error((Status::BadRequest, DeserialisationError::TokenMissing))
            }
            (Some(uuid), Some(passkey)) => RequestOutcome::Success(AuthInfo {
                uuid: uuid.to_string(),
                passkey: passkey.to_string(),
            }),
        }
    }
}

#[derive(Deserialize, Serialize)]
pub struct SendRequests(pub Vec<SendRequest>);

#[derive(Deserialize, Serialize)]
pub struct SendRequest {
    pub recipient: String,
    pub message_blob: Vec<u8>,
}

#[rocket::async_trait]
impl<'r> FromData<'r> for SendRequests {
    type Error = DeserialisationError;

    async fn from_data(_: &'r Request<'_>, data: Data<'r>) -> DataOutcome<'r, Self, Self::Error> {
        let Ok(bytes) = data.open(1.mebibytes()).into_bytes().await else {
            return DataOutcome::Error((
                Status::InternalServerError,
                DeserialisationError::IOError,
            ));
        };

        let Ok(request) = serde_cbor::from_slice(&bytes) else {
            return DataOutcome::Error((
                Status::BadRequest,
                DeserialisationError::SerdeDeserialisationError,
            ));
        };

        DataOutcome::Success(request)
    }
}

impl SendRequests {
    pub fn get_recipients(&self) -> Vec<String> {
        self.0
            .iter()
            .map(|message| message.recipient.clone())
            .collect()
    }
    pub fn get_message_blobs(&self) -> Vec<Vec<u8>> {
        self.0
            .iter()
            .map(|message| message.message_blob.clone())
            .collect()
    }
}

#[derive(Serialize, Deserialize)]
pub struct SendResponse(pub Vec<String>);

#[derive(Serialize, Deserialize)]
pub struct PollResponse(pub Vec<Vec<u8>>);
impl FromIterator<Vec<u8>> for PollResponse {
    fn from_iter<T: IntoIterator<Item = Vec<u8>>>(iter: T) -> Self {
        PollResponse(iter.into_iter().collect())
    }
}

#[derive(Debug, Clone, Copy)]
pub enum DeserialisationError {
    UUIDMissing,
    TokenMissing,
    SerdeDeserialisationError,
    IOError,
}
