use std::path::Path;
use std::path::PathBuf;
use std::sync::Arc;

use openmls_sqlite_storage::Connection;
use openmls_sqlite_storage::SqliteStorageProvider;
use rusqlite::OptionalExtension;
use serde::Serialize;
use uuid::Uuid;

use crate::KeyProvider;
use crate::client_messaging::UserProfile;
use crate::networking::SendRequest;

#[derive(Default)]
pub struct CborCodec;

impl openmls_sqlite_storage::Codec for CborCodec {
    type Error = serde_cbor::Error;

    fn to_vec<T: Serialize>(value: &T) -> Result<Vec<u8>, Self::Error> {
        serde_cbor::to_vec(value)
    }

    fn from_slice<T: serde::de::DeserializeOwned>(slice: &[u8]) -> Result<T, Self::Error> {
        serde_cbor::from_slice(slice)
    }
}

pub type OpenMLSStorage = SqliteStorageProvider<CborCodec, Connection>;

pub fn openmls_storage(path: PathBuf) -> Result<OpenMLSStorage, anyhow::Error> {
    let conn = Connection::open(path)?;

    let mut storage = SqliteStorageProvider::new(conn);
    storage.run_migrations()?;

    Ok(storage)
}

#[derive(Debug)]
pub struct AppStorage(rusqlite::Connection);

mod embedded {
    use refinery::embed_migrations;
    embed_migrations!("./migrations/");
}

impl AppStorage {
    pub fn new_in_dir(
        path: impl AsRef<Path>,
        key_provider: Arc<dyn KeyProvider>,
    ) -> Result<Self, rusqlite::Error> {
        let mut connection =
            rusqlite::Connection::open::<&Path>(&path.as_ref().join(crate::RUST_STORAGE_FILENAME))
                .unwrap();

        let key_hex: String = key_provider
            .db_key()
            .iter()
            .map(|b| format!("{b:02x}"))
            .collect();

        // https://github.com/sqlcipher/sqlcipher#encrypting-a-database
        connection.execute_batch(&format!("PRAGMA key = \"x'{key_hex}'\""))?;

        connection
            .pragma_update(None, "foreign_keys", "ON")
            .unwrap();
        connection
            .pragma_update(None, "synchronous", "NORMAL")
            .unwrap();
        connection
            .busy_timeout(std::time::Duration::from_millis(500))
            .unwrap();
        let report = embedded::migrations::runner().run(&mut connection).unwrap();

        println!("Migration report: {:#?}", report);

        Ok(AppStorage(connection))
    }

    pub fn user_exists(&self, uuid: Uuid) -> Result<bool, rusqlite::Error> {
        self.get_groupid_from_uuid(uuid).map(|e| e.is_some())
    }

    /// Returns the updated count
    pub fn add_user_with_group_id(
        &self,
        uuid: Uuid,
        group_id: Vec<u8>,
    ) -> Result<(), rusqlite::Error> {
        self.0
            .execute(
                "INSERT INTO users (uuid, group_id) VALUES (?1, ?2)",
                (uuid, group_id),
            )
            .map(|count| assert_eq!(count, 1))
    }

    /// Note. This function is expensive since it will load all the user PFPs, which can be quite big
    pub fn get_all_known_users_full(&self) -> Result<Vec<UserProfile>, rusqlite::Error> {
        let mut stmt = self
            .0
            .prepare_cached("SELECT uuid, group_id, display_name, profile_picture FROM users")?;
        let vec = stmt
            .query_map([], |row| {
                Ok(UserProfile {
                    uuid: row.get::<usize, Uuid>(0)?,
                    group_id: row.get(1)?,
                    display_name: row.get(2)?,
                    pfp: row.get(3)?,
                })
            })?
            .filter_map(|r| r.ok())
            .collect();
        Ok(vec)
    }

    pub fn get_all_known_users_uuid_and_group(
        &self,
    ) -> Result<Vec<(Uuid, Option<openmls::group::GroupId>)>, rusqlite::Error> {
        println!("get all knownusergruidagngroup");
        let mut stmt = self.0.prepare_cached("SELECT uuid, group_id FROM users")?;
        println!("cache prepared");
        let vec = stmt
            .query_map([], |row| {
                Ok((
                    row.get(0)?,
                    row.get::<usize, Option<Vec<u8>>>(1)?
                        .map(|vec| openmls::group::GroupId::from_slice(&vec)),
                ))
            })?
            .filter_map(|r| r.ok())
            .collect();
        Ok(vec)
    }

    pub fn get_groupid_from_uuid(
        &self,
        uuid: Uuid,
    ) -> Result<Option<Option<openmls::group::GroupId>>, rusqlite::Error> {
        self.0
            .query_one(
                "SELECT group_id FROM users WHERE (uuid = ?1)",
                [uuid],
                |row| {
                    Ok(row
                        .get::<usize, Option<Vec<u8>>>(0)?
                        .map(|b| openmls::group::GroupId::from_slice(&b)))
                },
            )
            .optional()
    }

    /// First option indicates if the user exists, second option indicates whether the name exists
    pub fn get_name_for_uuid(&self, uuid: Uuid) -> Result<Option<Option<String>>, rusqlite::Error> {
        self.0
            .query_one(
                "SELECT display_name FROM users WHERE (uuid = ?1)",
                [uuid],
                |row| row.get::<usize, Option<String>>(0),
            )
            .optional()
    }

    pub fn get_pfp_for_uuid(&self, uuid: Uuid) -> Result<Option<Option<Vec<u8>>>, rusqlite::Error> {
        self.0
            .query_one(
                "SELECT profile_picture FROM users WHERE (uuid = ?1)",
                [uuid],
                |row| row.get::<usize, Option<Vec<u8>>>(0),
            )
            .optional()
    }

    // I tried using `REPLACE OR INSERT` here, but that replaces the entire row in one go, voiding
    // existing data. if someone else thinks of a better way lmk!
    pub fn set_name_for_uuid(&self, uuid: Uuid, new_name: &str) -> Result<(), rusqlite::Error> {
        self.0
            .execute(
                "INSERT INTO users (uuid, display_name) VALUES (?1, ?2)\
                        ON CONFLICT(uuid) DO UPDATE SET display_name=?2 WHERE (uuid = ?1)",
                (uuid, new_name),
            )
            .map(|count| assert_eq!(count, 1))
    }

    pub fn set_pfp_for_uuid(&self, uuid: Uuid, new_pfp: &[u8]) -> Result<(), rusqlite::Error> {
        self.0
            .execute(
                "INSERT INTO users (uuid, profile_picture) VALUES (?1, ?2)\
                        ON CONFLICT(uuid) DO UPDATE SET profile_picture=?2 WHERE (uuid = ?1)",
                (uuid, new_pfp),
            )
            .map(|count| assert_eq!(count, 1))
    }

    pub fn pop_message_queue(
        &self,
    ) -> Result<Vec<crate::networking::SendRequest>, rusqlite::Error> {
        // TODO. Don't return more than 1mib of data at a time
        let transaction = rusqlite::Transaction::new_unchecked(
            &self.0,
            rusqlite::TransactionBehavior::Immediate,
        )?;

        let vec = {
            let mut stmt = transaction.prepare_cached(
                "SELECT destination, message FROM message_queue ORDER BY time_created ASC",
            )?;

            stmt.query_map([], |row| {
                Ok(SendRequest {
                    // TODO. fix this when maddie changes sendrequest to use Uuid
                    recipient: row.get::<usize, Uuid>(0)?.to_string(),
                    message_blob: row.get(1)?,
                })
            })?
            .filter_map(|r| r.ok())
            .collect()
        };

        transaction.execute("DELETE FROM message_queue", [])?;

        transaction.commit()?;

        Ok(vec)
    }

    pub fn push_message_queue(
        &self,
        destination: Uuid,
        message: Vec<u8>,
    ) -> Result<(), rusqlite::Error> {
        self.0
            .execute(
                "INSERT INTO message_queue (destination, time_created, message)\
            VALUES (?1, ?2, ?3)",
                (
                    destination,
                    std::time::SystemTime::now()
                        .duration_since(std::time::SystemTime::UNIX_EPOCH)
                        .unwrap()
                        .as_secs(),
                    message,
                ),
            )
            .map(|count| assert_eq!(count, 1))
    }

    pub fn is_account_creation_confirmed(&self) -> Result<bool, rusqlite::Error> {
        self.0.query_one(
            "SELECT account_creation_confirmed FROM misc_memory",
            [],
            |row| row.get(0),
        )
    }

    pub fn set_account_creation_confirmed(&self, new: bool) -> Result<(), rusqlite::Error> {
        // no WHERE clause needed as only single row
        self.0
            .execute(
                "UPDATE misc_memory SET account_creation_confirmed = ?1",
                [new as u8],
            )
            .map(|count| assert_eq!(count, 1))
    }
}
