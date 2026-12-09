use std::sync::LazyLock;
use std::sync::atomic::AtomicBool;

use crate::requests::PollResponse;
use crate::requests::SendRequest;
use crate::requests::SendResponse;
use argon2::Argon2;
use argon2::PasswordHash;
use argon2::PasswordHasher;
use argon2::PasswordVerifier;
use requests::AuthInfo;
use requests::SendRequests;
use rocket::http::Status;
use sqlx::Pool;
use sqlx::Postgres;
use sqlx::postgres::PgPoolOptions;
use std::env;

#[macro_use]
extern crate rocket;

mod requests;

// A connection pool to the database. Pass into [[`Query::execute()`]] or similar as `&*DATABASE` to
// execute the query.
static DATABASE: LazyLock<Pool<Postgres>> = LazyLock::new(|| {
    PgPoolOptions::new()
        .max_connections(10)
        .connect_lazy(
            env::var("DATABASE_URL")
                .expect("DATABASE_URL REQUIRED")
                .as_str(),
        )
        .expect("Could not connect to the server. is it running?")
});

pub async fn rocket(port: u16) -> rocket::Rocket<rocket::Build> {
    dotenvy::dotenv().expect("Couldn't load environment variables!");

    // For testing——prevents logger from being initialised twice, which would cause a panic.
    static LOGGER_INITIALISED: AtomicBool = AtomicBool::new(false);

    if !LOGGER_INITIALISED.swap(true, std::sync::atomic::Ordering::Relaxed) {
        env_logger::init();
    }

    sqlx::migrate!()
        .run(&*DATABASE)
        .await
        .expect("Migration failed!!");

    info!("Rocket Launched!");
    rocket::build()
        .configure(rocket::Config::figment().merge(("port", port)))
        .mount("/v1/", routes![index, create, send, poll, delete])
}

// Todo: landing page ?
#[get("/")]
fn index() -> &'static str {
    "Goodbye, world!"
}

#[post("/create")]
async fn create(auth_info: AuthInfo) -> Status {
    if account_exists(&auth_info.uuid).await {
        return Status::BadRequest; // Account already exists
    }

    let passkey_bytes = auth_info.passkey.clone().into_bytes();
    let password_hasher = Argon2::default();

    let Ok(hashed_password) = password_hasher.hash_password(&passkey_bytes) else {
        return Status::InternalServerError;
    };
    let hashed_password = hashed_password.to_string();

    let insertion_result = sqlx::query!(
        "INSERT INTO users VALUES ( $1, $2 );",
        auth_info.uuid,
        hashed_password
    )
    .execute(&*DATABASE)
    .await;

    if let Err(error) = insertion_result {
        error!("Failed to create a new user: {error}",);
        return Status::InternalServerError; // Insertion failed
    }

    Status::Ok // Yay Yippee welcome to Big Sister !!!
}

// Helper. Used... once, I think?
async fn account_exists(uuid: &str) -> bool {
    sqlx::query!("SELECT * FROM users WHERE uuid = $1 ", uuid)
        .fetch_optional(&*DATABASE)
        .await
        .is_ok_and(|result| result.is_some())
}

// Also a helper, but a more helpful helper.
async fn validate_credentials(auth_info: &AuthInfo) -> bool {
    let passkey_bytes = auth_info.passkey.clone().into_bytes();
    let Ok(phc_string) = sqlx::query!("SELECT passkey FROM users WHERE uuid = $1", auth_info.uuid,)
        .fetch_one(&*DATABASE)
        .await
    else {
        return false;
    };
    let Ok(parsed_hash) = PasswordHash::new(&phc_string.passkey) else {
        return false;
    };

    Argon2::default()
        .verify_password(&passkey_bytes, &parsed_hash)
        .map_err(|error| error!("Verification Failed: {error}"))
        .is_ok()
}

#[post("/send", data = "<send_request>")]
async fn send(auth_info: AuthInfo, send_request: SendRequests) -> Result<Vec<u8>, Status> {
    if !validate_credentials(&auth_info).await {
        return Err(Status::Unauthorized); // Authentication invalid
    }

    // Validate recipients' existance.
    let mut invalid_recipients: Vec<String> = vec![];
    let mut valid_recipients: Vec<SendRequest> = vec![];

    for message in send_request.0 {
        if account_exists(&message.recipient).await {
            valid_recipients.push(message);
        } else {
            invalid_recipients.push(message.recipient);
        }
    }

    let valid_recipients = SendRequests(valid_recipients);
    let invalid_recipients = SendResponse(invalid_recipients);

    let recipients = valid_recipients.get_recipients();
    let message_blobs = valid_recipients.get_message_blobs();

    // Actually make the request
    let insertion_result = sqlx::query!(
        "INSERT INTO messages(recipient, message) \
                SELECT * FROM UNNEST($1::varchar[], $2::bytea[])",
        recipients.as_slice(),
        message_blobs.as_slice(),
    )
    .execute(&*DATABASE)
    .await;

    let response_body = serde_cbor::to_vec(&invalid_recipients);
    if insertion_result.is_ok()
        && let Ok(response_body) = response_body
    {
        Ok(response_body) // Messages sent !
    } else {
        if let Err(error) = insertion_result {
            error!("Message insertion failed: {error}",);
        } else {
            error!(
                "Response serialisation failed: {}",
                response_body.unwrap_err()
            );
        }

        Err(Status::InternalServerError) // Server Error :(
    }
}

#[get("/poll")]
async fn poll(auth_info: AuthInfo) -> Result<Vec<u8>, Status> {
    if !validate_credentials(&auth_info).await {
        return Err(Status::Unauthorized); // Authentication invalid
    }

    // Grabby le messages
    let messages = sqlx::query!(
        "
        WITH deleted AS (
	    DELETE FROM messages
	    WHERE recipient = $1
	    RETURNING message, message_receive_time
        )
        SELECT message
        FROM deleted
        ORDER BY message_receive_time;",
        auth_info.uuid
    )
    .fetch_all(&*DATABASE)
    .await;

    let Ok(messages) = messages else {
        return Err(Status::InternalServerError);
    };

    // Extract message from the anonymous structs
    let messages = messages
        .into_iter()
        .map(|message| message.message)
        .collect::<PollResponse>();

    let messages_serialised = serde_cbor::to_vec(&messages);
    if let Ok(messages_serialised) = messages_serialised {
        Ok(messages_serialised)
    } else {
        error!(
            "Poll response serialisation failed: {}",
            messages_serialised.unwrap_err()
        );
        Err(Status::InternalServerError) // Server fucked up </3
    }
}

#[post("/delete")]
async fn delete(auth_info: AuthInfo) -> Status {
    if !validate_credentials(&auth_info).await {
        return Status::Unauthorized; // Authentication Invalid
    }

    // Delete account register
    let user_deletion_result = sqlx::query!("DELETE FROM users WHERE uuid = $1", auth_info.uuid)
        .execute(&*DATABASE)
        .await;

    if let Err(error) = user_deletion_result {
        error!("Failed to delete user: {error}");
        return Status::InternalServerError;
    }

    Status::Ok //byebyebye friend
}

#[cfg(test)]
mod tests {

    // Ensures tests run one at a time, which prevents the 1 in 20 tokio error from interceding
    // clients (or whatever i dont actually get what's happening but dawn says this works)
    // static SEQUENCER: Mutex<()> = Mutex::new(());

    use std::io::Read;

    use rocket::{http::Header, local::blocking::Client, tokio::runtime::Runtime};

    use crate::{
        DATABASE,
        requests::{PollResponse, SendRequest, SendRequests, SendResponse},
    };

    struct TestUser {
        id: &'static str,
        passkey: &'static str,
    }

    impl TestUser {
        pub fn new(id: &'static str, passkey: &'static str) -> Self {
            Self { id, passkey }
        }
        pub fn create(&self, client: &Client) -> u16 {
            client
                .post("/v1/create")
                .header(Header::new("User", self.id))
                .header(Header::new("Passkey", self.passkey))
                .dispatch()
                .status()
                .code
        }

        pub fn poll(&self, client: &Client) -> (u16, PollResponse) {
            let mut response = client
                .get("/v1/poll")
                .header(Header::new("User", self.id))
                .header(Header::new("Passkey", self.passkey))
                .dispatch();
            let mut out = Vec::new();
            let _ = response.read_to_end(&mut out).expect("Can read response");
            (
                response.status().code,
                serde_cbor::from_slice(out.as_slice()).unwrap_or(PollResponse(vec![])),
            )
        }

        pub fn delete(&self, client: &Client) -> u16 {
            client
                .post("/v1/delete")
                .header(Header::new("User", self.id))
                .header(Header::new("Passkey", self.passkey))
                .dispatch()
                .status()
                .code
        }

        pub fn send(&self, client: &Client, body: SendRequests) -> (u16, SendResponse) {
            let mut result = client
                .post("/v1/send")
                .header(Header::new("User", self.id))
                .header(Header::new("Passkey", self.passkey))
                .body(serde_cbor::to_vec(&body).unwrap())
                .dispatch();
            let code = result.status().code;
            let mut body = Vec::new();
            let _ = result.read_to_end(&mut body);

            (
                code,
                serde_cbor::from_slice(body.as_slice()).unwrap_or(SendResponse(vec![])),
            )
        }
    }

    // The runtime is used to do asynchronous access in a synchronous function; tokio's async tests
    // don't work because rocket tries to create its own async runtime within and that clashes or
    // something idfk.
    #[test]
    fn user_interaction_works() {
        // let _lock = SEQUENCER.lock();

        // The cleanup_db function clears the specific data created by the test in which it's declared.
        // This is run at the start and end to handle the test exiting early
        let cleanup_db = async || {
            sqlx::query!(
                "DELETE FROM users WHERE uuid IN ('test_user_1', 'test_user_2', 'test_user_3')"
            )
            .execute(&*DATABASE)
            .await
            .expect("Couldn't clean up database");

            sqlx::query!(
                "DELETE FROM messages WHERE recipient IN ('test_user_1', 'test_user_2', 'test_user_3')"
            )
            .execute(&*DATABASE)
            .await
            .expect("Couldn't clean up database");
        };

        let rt = Runtime::new().unwrap();

        let client = Client::tracked(rt.block_on(crate::rocket(8000))).unwrap();

        rt.block_on(cleanup_db());

        // Create Users
        let test_user_1 = TestUser::new("test_user_1", "test_user_1_token");

        let test_user_2 = TestUser::new("test_user_2", "test_user_2_token");

        let test_user_3 = TestUser::new("test_user_3", "test_user_3_token");

        let test_user_4 = TestUser::new("test_user_3", "test_user_3_token");

        // Deliberately not created
        let test_user_5 = TestUser::new("test_user_5", "test_user_5_token");

        assert_eq!(200, test_user_1.create(&client));
        assert_eq!(200, test_user_2.create(&client));
        assert_eq!(200, test_user_3.create(&client));
        assert_eq!(400, test_user_4.create(&client));

        // Send a message
        const MSG: &str = "Message #1";
        const MSG_2: &str = "Message #2";
        let send_response = test_user_1.send(
            &client,
            SendRequests(vec![
                SendRequest {
                    recipient: String::from(test_user_2.id),
                    message_blob: String::from(MSG).into_bytes(),
                },
                SendRequest {
                    recipient: String::from(test_user_2.id),
                    message_blob: String::from(MSG_2).into_bytes(),
                },
                SendRequest {
                    recipient: String::from("Nonexistant User"),
                    message_blob: vec![],
                },
            ]),
        );
        assert_eq!(200, send_response.0);

        let send_response_2 =
            TestUser::new("Invalid UUID", "Invalid Token").send(&client, SendRequests(vec![]));
        assert_eq!(401, send_response_2.0);

        let send_response_body = send_response.1;

        // Failed to send to nonexistant user; it'll now return that fact.
        assert_eq!(vec![String::from("Nonexistant User")], send_response_body.0);

        //Receive messages
        let receive_response_2 = test_user_2.poll(&client).1;

        let receive_response_3 = test_user_3.poll(&client).1;

        let receive_response_5 = test_user_5.poll(&client).0;

        assert_eq!(401, receive_response_5);

        assert_eq!(
            vec![
                String::from(MSG).into_bytes(),
                String::from(MSG_2).into_bytes()
            ],
            receive_response_2.0
        );
        let vec_u8: Vec<Vec<u8>> = Vec::new();
        assert_eq!(vec_u8, receive_response_3.0);

        // Delete accounts
        assert_eq!(200, test_user_1.delete(&client));
        assert_eq!(200, test_user_2.delete(&client));
        assert_eq!(200, test_user_3.delete(&client));

        assert_eq!(
            401,
            TestUser::new("Invalid UUID", "Invalid Token").delete(&client)
        );
    }
}
