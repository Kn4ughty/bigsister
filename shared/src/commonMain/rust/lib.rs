/// To users of this library,
/// The two modules you need to interact with directly are `openmls_control`, and `networking`.
///
/// `openmls_control` exports the `AppState` object, which contains all the syncronous client code
/// for queuing messages, and processing openmls messages coming in.
///
/// `networking` exports the `NetworkManager` object, which then handles actually sending the mls
/// messages to the server.
pub mod client_messaging;
pub mod error;
pub mod networking;
pub mod openmls_control;

mod storage;

/* UNIFFI stuff
 * Official mozilla docs: https://mozilla.github.io/uniffi-rs/latest/
 * Those docs are more general and cover multiple languages, but are still a useful reference
 *
 * Docs for the specific kotlin plugin we use: https://docs.oxikt.dev/
 *
 * A few things to note.
 * There a different types of exports, with different restrictions.
 * If you export a struct as a `uniffi::Record`, then you can pass owned versions of it into
 * exported functions. However, the struct has to consist only of primitive types, or other records
 * and enums.
 *
 * You can also export enums as `uniffi:Enum`, with the same rules as above.
 *
 * Then there are `uniffi::Objects`, which allow you to hold any rust type, but it's required that the
 * struct is Send+Sync. This is because yk kotlin is GC+RC so objects are sent between things
 * freely. So structs need to use interior mutability to work (`Mutex<T>`)
 * Due to this, in exported functions, you cannot have an owned `Object` be passed in as a
 * paramater, only a reference to it.
 *
 * Async is supported over the ffi boundary which is really cool, but the returned future needs to
 * be Send+Sync. This leads to some interesting code where non Sync values are put into expr blocks
 * so the compiler can know the value wont get used across .await calls.
 */

const OPENMLS_STORAGE_FILENAME: &str = "openmls.db";
const RUST_STORAGE_FILENAME: &str = "rust.db";

#[uniffi::export]
pub fn android_logger_init() {
    android_logger::init_once(
        android_logger::Config::default()
            .with_max_level(log::LevelFilter::Trace)
            .with_tag("BigSister_rust_client"),
    );
}

use uuid::Uuid;
uniffi::custom_type!(Uuid, Vec<u8>, {
    remote,
    lower: |u| u.as_bytes().to_vec(),
    try_lift: |u| Ok(Uuid::from_slice(&u)?),
});

/// The implementer of this should not store the keys as fields in the type, and retrieve values
/// directly from the keystore.
#[uniffi::export(with_foreign)]
pub trait KeyProvider: Send + Sync {
    /// Should securely generate and store a random 32bit key in the system keychain
    fn db_key(&self) -> Vec<u8>;

    /// If the keypair is not already generated, the caller should call
    /// `openmls_control::generate_public_private_key_pair`
    fn user_key_pair(&self) -> Vec<u8>;
}

/// this implementation is WRONG. **NEVER** use outside of testing!
struct TestingKeyProvider {
    key_pair: Vec<u8>,
    db_key: Vec<u8>,
}

impl TestingKeyProvider {
    fn new() -> Self {
        Self {
            key_pair: openmls_control::generate_public_private_key_pair().unwrap(),
            db_key: vec![4],
        }
    }
}

impl KeyProvider for TestingKeyProvider {
    fn db_key(&self) -> Vec<u8> {
        self.db_key.clone()
    }

    fn user_key_pair(&self) -> Vec<u8> {
        self.key_pair.clone()
    }
}

uniffi::setup_scaffolding!();
