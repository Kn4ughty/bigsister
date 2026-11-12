# DESIGN
## 0.0 HOW TO READ
First digit of an index number is the part of Big Sister being designed.
Second digit is the index of the requirement header being referenced. If the digit is 0, then the content isn't referencing a requirement header, but needs to be addressed.
Third digit is the specific requirement point being addressed.


## 1.0 Server

### 1.0.1 Communication Protocol
The Message Layer Security Protocol [RFC-9420](https://datatracker.ietf.org/doc/rfc9420/)
(hereon referred to as __MLS__) was chosen as the primary means of communication 
between devices for the following reasons:

- Location updates can be modeled as messages between users
    - If we later want "circles" support, that can be implemented as a MLS group chat
- Provides encrypted means for users to message each other
    - i.e location updates cannot be sniffed by a third party, even a hacked pawswap server, and are only decryptable by people the user explicitly allows.
    - MLS assumes a trusted "Authentication Service" [RFC-9420#3](https://www.rfc-editor.org/rfc/rfc9420.html#name-protocol-overview)
        - In the case of user discovery facilitated by the server (to be determined), 
        users would be required to verify
        - In the case of initial user sharing, that would be done via a QR code shown on screen or a sharelink, again sent over an existing secure channel
    - The delivery service (the primary role of the server we would make) is untrusted (this is good!)
    - MLS messages should be operated over a secure channel [RFC-9420#3.2-12](https://www.rfc-editor.org/rfc/rfc9420.html#section-3.2-12). 
    i.e MLS messages should be sent over TLS to the server
- Well tested and audited cryptography
- Also solves user authentication, as users can be authenticated by their MLS keys

The specific MLS implementation chosen is [openMLS](https://openmls.tech/).
OpenMLS is written in rust and does not provide its own kotlin bindings, so we will have to write our own
using [uniffi-rs](https://github.com/mozilla/uniffi-rs) (uniffi seems like the most mature and supported option)

Upon first loading the app, and after the user selects their server instance,
a HTTPS connection is sent to the server to get its MLS Key Package.
All subsequent communication regarding user information, like username is sent through this channel

Requests to the server are handled as messages within the MLS protocol.
Upon first loading the app, an HTTPS request is sent to the server to get its Key Package; all subsequent communication is handled through this channel.

#### 1.0.1.1 Message Caching Considerations
It is possible that given the number of messages that will be sent to a user will be so voluminous as to overwhelm both the server and a client upon coming back online and being bombarded with cached messages. 
Should this be the case, one possible solution is as follows:

Whenever a user ("Maddie") intends to sent a message to another user ("Dawn"), Maddie firsts ask the server whether Dawn has any unreceived messages from her. 
If this is the case, Maddie rolls back her forward-encryption state to before the message was sent, then sends a new message with the contents of the previous message and the new message. The server, upon receiving this message, removes the last cached message Maddie sent to Dawn and replaces it with the new message.
Otherwise, the message is cached and queued to be sent to Dawn as normal.

### 1.1 Account Management

#### **1.1.1** 
> Users can create accounts, choosing names and profile pictures

User information such as username and profile picture UUID are stored in the 
Key Package. 
Profile pictures will be uploaded to the server / CDN (tbd), and a UUID identifier returned.
There should be size and resolution limits on picture uploads.
Profile pictures are considered public and should be communicated to users as such.

If a user credential is updated with a new name or pfp UUID, 
then an update message must be sent to all chats as per [RFC-9420#5.3.1-4.4](https://www.rfc-editor.org/rfc/rfc9420.html#section-5.3.1-4.4).

## 2.0 Clients

### **2.1** Account Management

#### **2.1.2** 
> Users can connect with other accounts, choosing for each how much information that account is able to see

Users can make connection requests by:
- Scanning a QR Code with their Key Package
- Receiving a URI link that contains the encoded Key Package
- By making a "Discovery Request". See [[####**2.1.3**]]

Either way, once the request is sent, and then accepted, the requestee will be given a series of characters comprising a 'verification code'. In order to confirm the connection, the requester must then type in this sequence, confirming they have matched with the correction person.

#### **2.1.3**
> Users can make a "Discovery Request" to other users, asking for all the users they know about

The requestee can send a message to another users, asking for their known users.
The requested can then choose to accept or deny this request, or enable auto accepting of discovery requests.
The requested will return a list of Key Packages.

