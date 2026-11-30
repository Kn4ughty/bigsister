# API

All messages must contain the headers `User` and `Passkey`, containing the UUID and passkey generated on startup. Failure to include these will result in `HTTP 500 Bad Request`

`/create` - Creates a new user with the username and token provided by the user.
Returns
- `200`: if the account is successfully created.
- `400`: if the account already exists.
- `500`: if the server fails to perform the operation.

`/send` - Distributes all the attached messages to their recipients. Request bodies are, roughly (the CBOR equivalent of):
```json
[
    {
        recipient: <uuid>,
        message: <message blob>
    },
    {
        recipient: <uuid>,
        message: <message blob>
    },
    ...
]
```
Returns
- `200`: if some or all messages are sent successfully. NOTE: if a request contains one or more nonexistant recipients, those recipients will be returned as a CBOR-formatted list of strings.
- `401`: if the account details provided are invalid.
- `500`: if the server fails, either to add the user, or because its response didn't serialise correctly.

`/poll` - Returns all messages currently stored for the user.
Returns
- `200`: if the messages are successfully returned. In this case, the body will contain a CBOR-formatted list of messages.
- `401`: if the account details provided are invalid.
- `500`: if the server fails, either because the database query failed, the messages weren't successfully retrieved, or the response didn't serialise correctly.

`/delete` - Deletes the user's entry, and all messages sent to them.
Returns
- `200`: if the account is successfully deleted.
- `401`: if the account details provided are invalid.
- `500`: if the server fails either to delete the user's record or to delete the messages sent to them.
