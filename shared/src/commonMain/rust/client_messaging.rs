use std::fmt::Debug;

use serde::{Deserialize, Serialize};

#[derive(Debug, thiserror::Error)]
pub enum VersionedStructError {
    #[error("Version in serialized data did not match type. Expected {}, found {}", .expected, .actual)]
    WrongVersion { expected: u8, actual: u8 },
    #[error("Error de/serializing the type in the data {0:?}")]
    SerdeCborError(serde_cbor::Error),
}

impl PartialEq for VersionedStructError {
    fn eq(&self, other: &Self) -> bool {
        match self {
            Self::WrongVersion {
                expected: self_expected,
                actual: self_actual,
            } => {
                let Self::WrongVersion {
                    expected: other_expected,
                    actual: other_actual,
                } = other
                else {
                    return false;
                };
                self_expected == other_expected && self_actual == other_actual
            }
            // close enough
            Self::SerdeCborError(_) => true,
        }
    }
}

#[derive(Debug, Clone)]
pub struct Versioned<const VERSION: u8, T>
where
    T: Debug + Clone,
{
    pub value: T,
}

impl<const VERSION: u8, T: Debug + Clone> Versioned<VERSION, T> {
    pub fn new(value: T) -> Self {
        Versioned { value }
    }
}

impl<const VERSION_ARG: u8, T: Debug + Clone + for<'de> Deserialize<'de>>
    Versioned<VERSION_ARG, T>
{
    pub fn from_slice(raw: &[u8]) -> Result<Versioned<VERSION_ARG, T>, VersionedStructError> {
        if raw[0] != VERSION_ARG {
            return Err(VersionedStructError::WrongVersion {
                expected: VERSION_ARG,
                actual: raw[0],
            });
        }

        let out: T =
            serde_cbor::from_slice(&raw[1..]).map_err(VersionedStructError::SerdeCborError)?;
        Ok(Versioned { value: out })
    }
}

impl<const VERSION: u8, T: Debug + Clone + Serialize> Versioned<VERSION, T> {
    pub fn to_vec(&self) -> Result<Vec<u8>, VersionedStructError> {
        let mut out = vec![VERSION];

        serde_cbor::ser::to_writer(&mut out, &self.value)
            .map_err(VersionedStructError::SerdeCborError)?;

        assert_eq!(out[0], VERSION);

        Ok(out)
    }
}

pub type ClientMessageV0 = Versioned<0, ClientMessageVariant>;

/// The message contained inside an encrypted MLS message
#[derive(uniffi::Enum, Debug, Clone, PartialEq, Deserialize, Serialize)]
pub enum ClientMessageVariant {
    LocationUpdate(LocationUpdateStruct),
    DisplayNameUpdate(String),
    ProfilePictureUpdate(Vec<u8>),
    #[serde(other)]
    Unknown,
}

#[derive(uniffi::Record, Debug, Copy, Clone, PartialEq, Deserialize, Serialize)]
pub struct LocationUpdateStruct {
    pub lat: f64,
    pub long: f64,
    /// how much \pm error from the given lat long.
    /// Units of this are left to kotlin side to work out
    pub error: f64,
    /// UTC unixtime in seconds since the epoch
    pub time: u64,
}

#[derive(uniffi::Record, Debug, Clone, PartialEq, Eq)]
pub struct UserProfile {
    pub uuid: uuid::Uuid,
    /// This probably wont be needed on the kotlin side
    pub group_id: Option<Vec<u8>>,
    pub display_name: Option<String>,
    pub pfp: Option<Vec<u8>>,
}

pub type ClientCredentialV0 = Versioned<0, ClientCredential>;

impl From<ClientCredentialV0> for openmls::credentials::Credential {
    fn from(value: ClientCredentialV0) -> Self {
        openmls::credentials::Credential::new(
            openmls::credentials::CredentialType::Basic,
            value.to_vec().expect("Can serialize Self"),
        )
    }
}

#[derive(uniffi::Object, Debug, Clone, Copy, PartialEq, Eq)]
pub struct ClientCredential(pub uuid::Uuid);

#[uniffi::export]
impl ClientCredential {
    #[uniffi::constructor]
    pub fn generate_new() -> Self {
        Self(uuid::Uuid::new_v4())
    }

    pub fn into_string(&self) -> String {
        self.0.to_string()
    }
}

impl std::fmt::Display for ClientCredential {
    fn fmt(&self, f: &mut std::fmt::Formatter<'_>) -> std::fmt::Result {
        write!(f, "{}", self.0)
    }
}

impl ClientCredential {
    pub fn from_uuid(uuid: uuid::Uuid) -> Self {
        Self(uuid)
    }

    pub fn as_bytes(&self) -> &[u8; 16] {
        self.0.as_bytes()
    }
}

impl From<uuid::Uuid> for ClientCredential {
    fn from(value: uuid::Uuid) -> Self {
        ClientCredential(value)
    }
}

impl Serialize for ClientCredential {
    fn serialize<S>(&self, serializer: S) -> Result<S::Ok, S::Error>
    where
        S: serde::Serializer,
    {
        // cannot serialize as a u128 because it is not allowed
        serializer.serialize_bytes(self.0.as_bytes())
    }
}

struct UUIDSliceVisitor;

impl<'de> serde::de::Visitor<'de> for UUIDSliceVisitor {
    type Value = [u8; 16];

    fn expecting(&self, formatter: &mut std::fmt::Formatter) -> std::fmt::Result {
        formatter.write_str("A list of u8 numbers")
    }

    fn visit_bytes<E>(self, v: &[u8]) -> Result<Self::Value, E>
    where
        E: serde::de::Error,
    {
        if v.len() != 16 {
            return Err(serde::de::Error::custom(format!(
                "Bytes was length {:?} instead of 16. v: {:?}",
                v.len(),
                v
            )));
        }
        // Unwrap here is okay since length is asserted to be 16 above
        Ok(v.try_into().unwrap())
    }
}

impl<'de> Deserialize<'de> for ClientCredential {
    fn deserialize<D>(deserializer: D) -> Result<Self, D::Error>
    where
        D: serde::Deserializer<'de>,
    {
        Ok(uuid::Uuid::from_bytes(deserializer.deserialize_bytes(UUIDSliceVisitor)?).into())
    }
}

#[cfg(test)]
mod tests {

    use super::*;

    #[derive(Debug, Clone, PartialEq, Serialize, Deserialize)]
    struct TestStruct {
        text: String,
        number: u64,
        float: f32,
    }

    const TEST_STRUCT: fn() -> TestStruct = || TestStruct {
        text: String::from("blah blag blah"),
        number: 1892376,
        float: 36.483,
    };

    #[test]
    fn versioned_basic_functionality() {
        type VTestStruct = Versioned<0, TestStruct>;

        let start = VTestStruct::new(TEST_STRUCT());

        let vec = start.to_vec().unwrap();
        let end = VTestStruct::from_slice(&vec).unwrap();
        assert_eq!(start.value, end.value);
    }

    #[test]
    fn versioned_detects_wrong_version() {
        let start: Versioned<5, TestStruct> = Versioned::new(TEST_STRUCT());

        // cannot deserialize future version
        let vec = start.to_vec().unwrap();
        let end_result: Result<Versioned<0, TestStruct>, VersionedStructError> =
            Versioned::from_slice(&vec);
        let end_err = end_result.expect_err("Should be error");

        assert_eq!(
            end_err,
            VersionedStructError::WrongVersion {
                expected: 0,
                actual: 5
            }
        )
    }
}
