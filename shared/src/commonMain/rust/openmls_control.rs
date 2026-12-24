/* Useful Reading:
 * https://en.wikipedia.org/wiki/Messaging_Layer_Security
 * https://datatracker.ietf.org/doc/rfc9420/
 * https://book.openmls.tech/introduction.html
 */

use std::{
    path::PathBuf,
    sync::{Arc, Mutex},
};

use anyhow::anyhow;

use openmls::{
    credentials::CredentialWithKey,
    framing::{MlsMessageIn, ProcessedMessage},
    group::{self, GroupId, MlsGroup, StagedWelcome},
    key_packages::KeyPackage,
    prelude::{
        Ciphersuite, DeserializeBytes, MlsMessageBodyIn, OpenMlsProvider,
        tls_codec::{Deserialize, Serialize},
    },
};
use openmls_basic_credential::SignatureKeyPair;
use openmls_rust_crypto::RustCrypto;
use uuid::Uuid;

use crate::client_messaging::{self, ClientCredentialV0, ClientMessageV0};
use crate::error::AppError;
use crate::{KeyProvider, TestingKeyProvider};
use crate::{
    client_messaging::{ClientCredential, ClientMessageVariant, Versioned},
    storage::{self, AppStorage, OpenMLSStorage},
};

const CIPHER_SUIT: Ciphersuite = Ciphersuite::MLS_128_DHKEMX25519_AES128GCM_SHA256_Ed25519;

const GROUP_CONFIG: fn() -> group::MlsGroupCreateConfig = || {
    group::MlsGroupCreateConfig::builder()
        .ciphersuite(CIPHER_SUIT)
        .use_ratchet_tree_extension(true)
        .padding_size(64)
        .build()
};

/// Generates a persistent public key pair. This should be saved on the kotlin side and re-used.
/// Should only be called once, on very first app startup.
/// The keypair should be securely stored in some android keystore.
#[uniffi::export]
pub fn generate_public_private_key_pair() -> Result<Vec<u8>, AppError> {
    let signature_keys = SignatureKeyPair::new(CIPHER_SUIT.signature_algorithm())?;

    let key_pair_bytes = signature_keys.tls_serialize_detached()?;

    Ok(key_pair_bytes)
}

pub struct BigSisterOpenMlsProvider {
    storage: OpenMLSStorage,
    crypto: RustCrypto,
}

// sqliteStorageProvider doesnt provide debug implemtnation
impl std::fmt::Debug for BigSisterOpenMlsProvider {
    fn fmt(&self, f: &mut std::fmt::Formatter<'_>) -> std::fmt::Result {
        f.debug_struct("BigSisterOpenMlsProvider")
            .field("storage", &())
            .field("crypto", &self.crypto)
            .finish()
    }
}

impl BigSisterOpenMlsProvider {
    pub fn new(path: PathBuf) -> Result<Self, anyhow::Error> {
        Ok(BigSisterOpenMlsProvider {
            storage: storage::openmls_storage(path)?,
            crypto: RustCrypto::default(),
        })
    }
}

impl OpenMlsProvider for BigSisterOpenMlsProvider {
    type CryptoProvider = RustCrypto;
    type RandProvider = RustCrypto;
    type StorageProvider = OpenMLSStorage;

    fn storage(&self) -> &Self::StorageProvider {
        &self.storage
    }

    fn rand(&self) -> &Self::RandProvider {
        &self.crypto
    }

    fn crypto(&self) -> &Self::CryptoProvider {
        &self.crypto
    }
}

#[expect(clippy::large_enum_variant, reason = "Don't care")]
#[derive(uniffi::Object, Debug, PartialEq)]
#[non_exhaustive]
pub enum PendingProccessedMessageOutput {
    PendingGroupInvite(PendingGroupInvite),
    UnhandledClientVariant(ClientMessageVariant),
    NothingToDo,
}

#[derive(uniffi::Object, Debug)]
pub struct PendingGroupInvite {
    pub safety_number: Vec<u8>,
    pub source_id: String,
    staged_welcome: Mutex<Option<StagedWelcome>>,
}

impl PartialEq for PendingGroupInvite {
    fn eq(&self, other: &Self) -> bool {
        // i dont check mutexs since it doesnt really matter and may easily break stuff through
        // double locking
        self.safety_number == other.safety_number && self.source_id == other.source_id
    }
}

/// Wrapper around raw bytes to make intention clear
#[derive(uniffi::Record)]
pub struct MlsMessage {
    pub bytes: Vec<u8>,
}

#[derive(uniffi::Object, Debug)]
pub struct AppState {
    provider: Mutex<BigSisterOpenMlsProvider>,
    db: Mutex<AppStorage>,
    signature_key_pair: SignatureKeyPair,
    user_credential: ClientCredentialV0,
    base_dirpath: String,
}

// This impl block contains getters nd settings for the app state
#[uniffi::export]
impl AppState {
    pub fn get_self_uuid(&self) -> ClientCredential {
        self.user_credential.value
    }
}

// This impl block contains public functions exported to users of this code
#[uniffi::export]
impl AppState {
    /// The caller of this function should pass in the directory for where all the rust side
    /// database files should go. Path should include leading /
    ///
    /// `signature_key_pair_bytes` is the private public key pair generated earlier. It is passed in
    /// here so that it can securely be stored in the
    #[uniffi::constructor]
    pub fn from_directory_path(
        path: String,
        key_provider: Arc<dyn KeyProvider>,
        uuid: &ClientCredential,
    ) -> Result<Self, AppError> {
        let signature_key_pair =
            SignatureKeyPair::tls_deserialize_exact_bytes(&key_provider.user_key_pair())?;

        let mut open_mls_filename = PathBuf::from(path.clone());
        open_mls_filename.push(crate::OPENMLS_STORAGE_FILENAME);

        let db_filename = PathBuf::from(path.clone());

        let sqlite_connection = AppStorage::new_in_dir(db_filename, key_provider)?;

        let user_credential = Versioned::new(*uuid);

        Ok(AppState {
            provider: Mutex::new(BigSisterOpenMlsProvider::new(open_mls_filename)?),
            db: Mutex::new(sqlite_connection),
            signature_key_pair,
            user_credential,
            base_dirpath: path,
        })
    }

    pub fn get_all_known_users(&self) -> Result<Vec<client_messaging::UserProfile>, AppError> {
        Ok(self.db.lock()?.get_all_known_users_full()?)
    }

    pub fn queue_group_welcome_from_raw_key_package(
        &self,
        key_package_bytes: Vec<u8>,
    ) -> Result<(), AppError> {
        let (welcome_bytes, destination) =
            self.create_group_welcome_from_raw_key_package(key_package_bytes)?;

        let db = self.db.lock()?;

        db.push_message_queue(destination.value.0, welcome_bytes.bytes)?;

        Ok(())
    }

    pub fn queue_client_message(
        &self,
        message: &ClientMessageVariant,
        target: &ClientCredential,
    ) -> Result<(), AppError> {
        let provider = self.provider.lock()?;

        let message = self.create_client_message_for_target(&provider, message, target)?;

        self.db
            .lock()?
            .push_message_queue(target.0, message.bytes)?;

        Ok(())
    }

    pub fn process_message_in(
        &self,
        message: MlsMessage,
    ) -> Result<PendingProccessedMessageOutput, AppError> {
        let provider = self.provider.lock()?;

        let mls_message_in = MlsMessageIn::tls_deserialize_exact(message.bytes.as_slice())?;

        match mls_message_in.extract() {
            MlsMessageBodyIn::Welcome(welcome) => self
                .handle_group_welcome(&provider, welcome)
                .map(PendingProccessedMessageOutput::PendingGroupInvite),
            MlsMessageBodyIn::PrivateMessage(private_message) => {
                let mut group =
                    self.get_group_by_id(&provider, private_message.group_id().as_slice())?;

                let processed_message = group.process_message(&*provider, private_message)?;

                self.handle_private_message(&provider, processed_message)
            }
            other => {
                todo!("Unhandled message : {other:?}")
            }
        }
    }

    /// The caller of this function promises to only use a PendingGroupInvite ONCE
    pub fn accept_group_invite(
        &self,
        pending_group_invite: &PendingGroupInvite,
    ) -> Result<(), AppError> {
        let provider = self.provider.lock()?;

        // I unwrap here because it is a logic error on the kotlin side for this to fail
        let staged_join = pending_group_invite
            .staged_welcome
            .lock()
            .unwrap()
            .take()
            .unwrap();

        let sender_member = staged_join.welcome_sender()?.clone();

        let new_group = staged_join.into_group(&*provider)?;

        // Write the new group into the database
        let cred_bytes = sender_member.credential().serialized_content();
        let member_cred = ClientCredentialV0::from_slice(cred_bytes)?;

        let db = self.db.lock()?;

        db.add_user_with_group_id(member_cred.value.0, new_group.group_id().to_vec())?;

        if let Some(name) = db
            .get_name_for_uuid(self.user_credential.value.0)?
            .flatten()
        {
            self.queue_message_to_user(
                &provider,
                ClientMessageVariant::DisplayNameUpdate(name),
                (member_cred.value.0, new_group.group_id().clone()),
            )?;
        }
        if let Some(pfp) = db.get_pfp_for_uuid(self.user_credential.value.0)?.flatten() {
            self.queue_message_to_user(
                &provider,
                ClientMessageVariant::ProfilePictureUpdate(pfp),
                (member_cred.value.0, new_group.group_id().clone()),
            )?;
        }

        Ok(())
    }

    /// updates the display name for the local user, and sends that update to every known user
    pub fn queue_update_display_name(&self, new_name: String) -> Result<(), AppError> {
        {
            let db = self.db.lock()?;

            db.set_name_for_uuid(self.user_credential.value.0, &new_name)?;
        }

        let message = ClientMessageVariant::DisplayNameUpdate(new_name);

        let provider = self.provider.lock()?;
        self.queue_message_to_all_users(&provider, message)?;

        Ok(())
    }

    pub fn queue_update_pfp(&self, new_pfp: &[u8]) -> Result<(), AppError> {
        {
            let db = self.db.lock()?;

            db.set_pfp_for_uuid(self.user_credential.value.0, new_pfp)?;
        }

        // sadly, afaik, I need to re-allocate the pfp to turn it into the type we can serialize.
        // Cannot make the ClientMessageVariant have a lifetime since it is uniffi exported.
        // It's not soooo bad, just a onetime reallocation
        let message = ClientMessageVariant::ProfilePictureUpdate(new_pfp.to_vec());

        let provider = self.provider.lock()?;
        self.queue_message_to_all_users(&provider, message)?;

        Ok(())
    }

    /// First option indicates if the user exists, second option indicates whether the pfp exists
    pub fn get_pfp_for_user(
        &self,
        user: &ClientCredential,
    ) -> Result<Option<Option<Vec<u8>>>, AppError> {
        let db = self.db.lock()?;

        Ok(db.get_pfp_for_uuid(user.0)?)
    }

    /// First option indicates if the user exists, second option indicates whether the name exists
    pub fn get_display_name_for_user(
        &self,
        user: &ClientCredential,
    ) -> Result<Option<Option<String>>, AppError> {
        let db = self.db.lock()?;

        Ok(db.get_name_for_uuid(user.0)?)
    }

    pub fn get_key_package_bytes(&self) -> Result<Vec<u8>, AppError> {
        use openmls::key_packages::KeyPackageBuilder;
        let package_bundle = KeyPackageBuilder::new()
            .build(
                CIPHER_SUIT,
                &*self.provider.lock().unwrap(),
                &self.signature_key_pair,
                self.cred_with_key(),
            )
            .unwrap();

        let key_packge: &KeyPackage = package_bundle.key_package();

        Ok(serde_cbor::ser::to_vec(&key_packge)?)
    }
}

impl AppState {
    fn cred_with_key(&self) -> CredentialWithKey {
        CredentialWithKey {
            credential: self.user_credential.clone().into(),
            signature_key: self.signature_key_pair.public().into(),
        }
    }

    // These methods take in a provider so that I cant accidentally deadlock by locking the
    // provider mutex twice.

    fn get_group_by_id(
        &self,
        p: &BigSisterOpenMlsProvider,
        group_id: &[u8],
    ) -> Result<MlsGroup, anyhow::Error> {
        let group = MlsGroup::load(&p.storage, &group::GroupId::from_slice(group_id))?;

        let Some(group) = group else {
            Err(anyhow!("Group does not exist"))?
        };
        Ok(group)
    }

    fn create_client_message_for_target(
        &self,
        p: &BigSisterOpenMlsProvider,
        message: &ClientMessageVariant,
        target: &ClientCredential,
    ) -> Result<MlsMessage, AppError> {
        let versioned_message: Versioned<0, &ClientMessageVariant> = Versioned::new(message);
        let db = self.db.lock()?;

        let group_id_maybe = db.get_groupid_from_uuid(target.0)?;
        let Some(group_id) = group_id_maybe else {
            return Err(AppError::UserDoesNotExist(format!("target: {target:?}")));
        };

        let Some(group_id) = group_id else {
            return Err(AppError::GroupIdDoesNotExist(format!("target: {target:?}")));
        };

        self.create_message_for_group(p, &group_id, &versioned_message.to_vec()?)
    }

    fn create_message_for_group(
        &self,
        p: &BigSisterOpenMlsProvider,
        group_id: &GroupId,
        message_raw: &[u8],
    ) -> Result<MlsMessage, AppError> {
        let mut group = self.get_group_by_id(p, group_id.as_slice())?;

        let message_out = group.create_message(p, &self.signature_key_pair, message_raw)?;

        let bytes = message_out.tls_serialize_detached()?;

        Ok(MlsMessage { bytes })
    }

    fn create_group_welcome_from_raw_key_package(
        &self,
        key_package_bytes: Vec<u8>,
    ) -> Result<(MlsMessage, ClientCredentialV0), AppError> {
        let other_key_package: KeyPackage = serde_cbor::de::from_slice(&key_package_bytes)
            .map_err(|e| AppError::InvalidKeyPackage(e.to_string()))?;

        let credential_bytes = other_key_package
            .leaf_node()
            .credential()
            .serialized_content();

        let credential = ClientCredentialV0::from_slice(credential_bytes)
            .map_err(|e| AppError::InvalidKeyPackage(e.to_string()))?;

        let sql_connection = self.db.lock()?;

        if sql_connection.user_exists(credential.value.0)? {
            return Err(AppError::UserAlreadyExists(format!("{:?}", credential)));
        }

        let provider = self.provider.lock()?;

        let mut new_group = MlsGroup::new(
            &*provider,
            &self.signature_key_pair,
            &GROUP_CONFIG(),
            self.cred_with_key(),
        )?;

        let (_mls_message_out, welcome_out, _group_info) =
            new_group.add_members(&*provider, &self.signature_key_pair, &[other_key_package])?;

        new_group.merge_pending_commit(&*provider)?;

        sql_connection.add_user_with_group_id(credential.value.0, new_group.group_id().to_vec())?;

        Ok((
            MlsMessage {
                bytes: welcome_out.tls_serialize_detached()?,
            },
            credential,
        ))
    }

    /// This gets run if we receive a group welcome from the DS. This will happen if
    /// another use invites us to chat. Should popup confirmation dialog.
    /// If the user accepts the group join, the `PendingGroupInvite` should be accepted with
    /// `Self::accept_group_invite`. The `PendingGroupInvite` should only be used once.
    fn handle_group_welcome(
        &self,
        p: &BigSisterOpenMlsProvider,
        welcome: openmls::messages::Welcome,
    ) -> Result<PendingGroupInvite, AppError> {
        // create staged join to inspect the welcome
        let staged_welcome = openmls::group::StagedWelcome::new_from_welcome(
            p,
            GROUP_CONFIG().join_config(),
            welcome,
            None, // this can be none because the group config sets
                  // use_ratchet_tree_extension(true), meaning the tree is included directly in the
                  // welcome message
        )?;

        let safety_number = staged_welcome
            .welcome_sender()
            .expect("Should have a welcome sender")
            .encryption_key()
            .tls_serialize_detached()
            .unwrap();

        Ok(PendingGroupInvite {
            safety_number,
            source_id: String::from("Todo"),
            staged_welcome: Mutex::new(Some(staged_welcome)),
        })
    }

    fn handle_private_message(
        &self,
        p: &BigSisterOpenMlsProvider,
        processed_message: ProcessedMessage,
    ) -> Result<PendingProccessedMessageOutput, AppError> {
        use openmls::framing::ProcessedMessageContent;

        let credential =
            ClientCredentialV0::from_slice(processed_message.credential().serialized_content())?
                .value;

        match processed_message.into_content() {
            ProcessedMessageContent::ApplicationMessage(message) => {
                let client_message = ClientMessageV0::from_slice(&message.into_bytes())?;
                let out = self.handle_client_message(p, credential, client_message.value)?;
                if let Some(unhandled) = out {
                    Ok(PendingProccessedMessageOutput::UnhandledClientVariant(
                        unhandled,
                    ))
                } else {
                    Ok(PendingProccessedMessageOutput::NothingToDo)
                }
            }
            unhandled => {
                todo!("unhandled message content: {unhandled:?}")
            }
        }
    }

    fn handle_client_message(
        &self,
        _p: &BigSisterOpenMlsProvider,
        from: ClientCredential,
        client_message: ClientMessageVariant,
    ) -> Result<Option<ClientMessageVariant>, AppError> {
        match client_message {
            ClientMessageVariant::DisplayNameUpdate(new_name) => {
                let db = self.db.lock()?;
                db.set_name_for_uuid(from.0, &new_name)?;

                Ok(None)
            }
            ClientMessageVariant::ProfilePictureUpdate(new_pfp) => {
                let db = self.db.lock()?;
                db.set_pfp_for_uuid(from.0, &new_pfp)?;

                Ok(None)
            }
            unhandled => Ok(Some(unhandled)),
        }
    }

    fn queue_message_to_all_users(
        &self,
        p: &BigSisterOpenMlsProvider,
        message: ClientMessageVariant,
    ) -> Result<(), AppError> {
        let all_users = {
            let db = self.db.lock()?;
            db.get_all_known_users_uuid_and_group()?
        }
        .into_iter()
        // filter to only users we have a group with
        .filter_map(|(uuid, group_id)| group_id.map(|group_id| (uuid, group_id)))
        .collect();
        println!("got all users: {all_users:?}");

        self.queue_message_to_many_users(p, message, all_users)?;

        Ok(())
    }

    // The reason this doesn't just call `queue_message_to_user` is so that the `message`
    // only gets serialized once.
    fn queue_message_to_many_users(
        &self,
        p: &BigSisterOpenMlsProvider,
        message: ClientMessageVariant,
        users: Vec<(Uuid, GroupId)>,
    ) -> Result<(), AppError> {
        let versioned_message: ClientMessageV0 = Versioned::new(message);

        let message_bytes = versioned_message.to_vec()?;

        let db = self.db.lock()?;

        for (id, group_id) in users {
            let encrypted_message = self.create_message_for_group(p, &group_id, &message_bytes)?;

            db.push_message_queue(id, encrypted_message.bytes)?;
        }

        Ok(())
    }

    fn queue_message_to_user(
        &self,
        p: &BigSisterOpenMlsProvider,
        message: ClientMessageVariant,
        user: (Uuid, GroupId),
    ) -> Result<(), AppError> {
        let versioned_message: ClientMessageV0 = Versioned::new(message);

        let message_bytes = versioned_message.to_vec()?;

        let encrypted_message = self.create_message_for_group(p, &user.1, &message_bytes)?;
        {
            let db = self.db.lock()?;
            db.push_message_queue(user.0, encrypted_message.bytes)?;
        }

        Ok(())
    }
}

#[derive(uniffi::Object)]
pub struct TestingAppState {
    pub path: PathBuf,
    pub app_state: Arc<AppState>,
    pub key_provider: Arc<dyn KeyProvider>,
}

#[uniffi::export]
impl TestingAppState {
    #[uniffi::constructor]
    pub fn new() -> Self {
        let key_provider = Arc::new(TestingKeyProvider::new());

        let cred = key_provider.user_key_pair();

        let cred_deserialized: SignatureKeyPair =
            SignatureKeyPair::tls_deserialize_bytes(&cred).unwrap().0;

        let client_name: String = cred_deserialized.public()[0..=10]
            .iter()
            .map(|byte| format!("{byte:02X}"))
            .collect();

        let mut directory = std::env::temp_dir();
        directory.push(&client_name);

        std::fs::create_dir(&directory).unwrap();
        println!("Making client with directory: {directory:?}");

        let app_state = Arc::new(
            AppState::from_directory_path(
                directory.to_str().unwrap().to_string(),
                key_provider.clone(),
                &ClientCredential::generate_new(),
            )
            .unwrap(),
        );

        // TODO. It could also be nice to generate some fake data for the app state.
        // like some made up friends and things.
        // laterrr

        TestingAppState {
            path: directory,
            app_state,
            key_provider,
        }
    }

    pub fn get_path(&self) -> String {
        // this unwrap is fine cause this is just for testing
        self.path.to_str().unwrap().to_string()
    }

    pub fn get_app_state(&self) -> Arc<AppState> {
        self.app_state.clone()
    }
}

impl Default for TestingAppState {
    fn default() -> Self {
        Self::new()
    }
}

impl Drop for TestingAppState {
    fn drop(&mut self) {
        // sanity check we are about to remove only the correct place
        // This will cause errors later as we store more stuff, better safe than sorry!
        let mut count = 0;

        for entry in std::fs::read_dir(self.path.clone()).unwrap() {
            count += 1;

            let entry = entry.unwrap();
            let path = entry.path();
            assert!(path.is_file());

            assert_eq!(path.extension(), Some(std::ffi::OsStr::new("db")));
        }
        assert_eq!(count, 2);

        std::fs::remove_dir_all(self.path.clone()).unwrap()
    }
}

#[cfg(test)]
mod tests {
    use crate::client_messaging::LocationUpdateStruct;

    use super::*;

    fn make_group_between_two_clients(client1: &AppState, client2: &AppState) {
        let group_welcome = client1
            .create_group_welcome_from_raw_key_package(client2.get_key_package_bytes().unwrap())
            .unwrap();

        let out = client2.process_message_in(group_welcome.0).unwrap();
        let PendingProccessedMessageOutput::PendingGroupInvite(pending_invite) = out else {
            panic!("Must be pending group invite")
        };

        client2.accept_group_invite(&pending_invite).unwrap();
    }

    #[test]
    fn basic_location_update_test() {
        // client 1 adds client 2 to a group, and sends a simple message

        let client1 = &TestingAppState::new().app_state;
        let client2 = &TestingAppState::new().app_state;
        make_group_between_two_clients(client1, client2);

        let location_update = LocationUpdateStruct {
            lat: 12.0,
            long: 12.0,
            error: 0.0,
            time: std::time::SystemTime::now()
                .duration_since(std::time::UNIX_EPOCH)
                .unwrap()
                .as_secs(),
        };

        let message = client1
            .create_client_message_for_target(
                &client1.provider.lock().unwrap(), // lol
                &ClientMessageVariant::LocationUpdate(location_update),
                &client2.user_credential.value,
            )
            .unwrap();

        let processed = client2.process_message_in(message).unwrap();
        println!("{processed:?}");
        let PendingProccessedMessageOutput::UnhandledClientVariant(
            ClientMessageVariant::LocationUpdate(received_update),
        ) = processed
        else {
            panic!("Expected the processed message to be a location udpate");
        };

        assert_eq!(received_update, location_update);
    }

    #[test]
    fn basic_profile_details_update() {}
}
