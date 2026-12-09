use crate::client_messaging::ClientCredential;

#[derive(uniffi::Error, thiserror::Error, Debug)]
pub enum AppError {
    #[error("Was given invalid key_package. Details: {0}")]
    InvalidKeyPackage(String),

    #[error("Was given invalid client credentials. Details: {0}")]
    InvalidClientCredential(String),

    #[error("Tried to add new user, but user already exists with credential: {0}")]
    UserAlreadyExists(String),

    #[error("Requested user to operate on does not exist: {0}")]
    UserDoesNotExist(String),

    #[error("Provided group_id does not exist: {0}")]
    GroupIdDoesNotExist(String),

    #[error("There was an error serializing or deserializing a versioned struct: {0}")]
    ErrorSerdeVersionedStruct(String),

    #[error("Internal Server error to {endpoint}. \n Response: {response}")]
    InternalServerError { endpoint: String, response: String },

    #[error("Got 401 Unauthorised when connecting to server: {0}")]
    UnauthorisedServerError(String),

    #[error("Reqwest error: {0}")]
    ReqwestError(String),

    #[error("Error parsing url: {0}")]
    UrlParseError(String),

    #[error("Generic serde error: {0}")]
    SerdeError(String),

    #[error("Error interacting with sqlite db: Details: {0}")]
    SqliteError(String),

    #[error("Internal openMLS error: {0}")]
    OpenMlsError(String),

    #[error("UUID error: {0}")]
    UUIDError(String),

    #[error("Error locking sqlite connection mutex: {0}")]
    SqliteConnectionMutexLockError(String),

    #[error("Error locking openMLS provider mutex: {0}")]
    OpenMlsProviderMutexLockError(String),

    #[error("Generic error: {0}")]
    GenericError(String),
}

macro_rules! impl_from_T_for_enum {
    ($enum:ty, $var:path, $type:ty) => {
        impl From<$type> for $enum {
            fn from(value: $type) -> Self {
                $var(value.to_string())
            }
        }
    };
}

impl_from_T_for_enum!(AppError, AppError::GenericError, anyhow::Error);
impl_from_T_for_enum!(AppError, AppError::SqliteError, rusqlite::Error);
impl_from_T_for_enum!(AppError, AppError::SerdeError, serde_cbor::Error);

impl_from_T_for_enum!(
    AppError,
    AppError::OpenMlsError,
    openmls::prelude::CryptoError
);
impl_from_T_for_enum!(AppError, AppError::OpenMlsError, openmls::prelude::Error);
impl_from_T_for_enum!(
    AppError,
    AppError::OpenMlsError,
    openmls::group::CreateMessageError
);
impl_from_T_for_enum!(
    AppError,
    AppError::OpenMlsError,
    openmls::group::NewGroupError<rusqlite::Error>
);
impl_from_T_for_enum!(
    AppError,
    AppError::OpenMlsError,
    openmls::group::AddMembersError<rusqlite::Error>
);
impl_from_T_for_enum!(
    AppError,
    AppError::OpenMlsError,
    openmls::group::MergePendingCommitError<rusqlite::Error>
);
impl_from_T_for_enum!(
    AppError,
    AppError::OpenMlsError,
    openmls::group::WelcomeError<rusqlite::Error>
);
impl_from_T_for_enum!(
    AppError,
    AppError::OpenMlsError,
    openmls::group::ProcessMessageError<rusqlite::Error>
);
impl_from_T_for_enum!(
    AppError,
    AppError::OpenMlsError,
    openmls::error::LibraryError
);

impl_from_T_for_enum!(AppError, AppError::UUIDError, uuid::Error);

impl_from_T_for_enum!(AppError, AppError::UserAlreadyExists, ClientCredential);

impl_from_T_for_enum!(
    AppError,
    AppError::ErrorSerdeVersionedStruct,
    crate::client_messaging::VersionedStructError
);

impl_from_T_for_enum!(AppError, AppError::ReqwestError, reqwest::Error);
impl_from_T_for_enum!(AppError, AppError::UrlParseError, url::ParseError);

// the PoisonError taking a `T` would be annoying, but i think it's
// actually fine because it makes the error more specific
impl_from_T_for_enum!(
    AppError,
    AppError::SqliteConnectionMutexLockError,
    std::sync::PoisonError<std::sync::MutexGuard<'_, crate::storage::AppStorage>>
);

impl_from_T_for_enum!(
    AppError,
    AppError::SqliteConnectionMutexLockError,
    std::sync::PoisonError<
        std::sync::MutexGuard<'_, crate::openmls_control::BigSisterOpenMlsProvider>,
    >
);
