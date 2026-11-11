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
    i.e MLS messages should be sent over TLS to the pawswap server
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


### 1.1 Account Management

#### **1.1.1** 
> Users can create accounts, choosing names and profile pictures

User account creation is handled client-side via the MLS Protocol. Profile Pictures are stored locally, and transmitted to other users (again via MLS).
Users also submit their usernames and Key Packages to the server. These packages are then stored in a database, along with their preference for being discovered by searching:

```
+=============+==========+===================+
| Key Package | Username | Visible in Search |
+=============+==========+===================+
| 4354y89thr  | Maddie   | false             |
+-------------+----------+-------------------+
| hju76t5grf  | Dawn     | true              |
+-------------+----------+-------------------+
| nhbtgrghyb  | Lycanea  | true              |
+-------------+----------+-------------------+
```

Usernames and visibility can be updated at any time with a request to the server.

#### **1.1.2** 
> Users can connect with other accounts, choosing for each account how much information that account is able to see.

User discovery is facilitated by requests to the accounts database. Beyond this, it is handled entirely between clients.  
Users send connection requests via MLS to the user with whom they want to connect. Authentication, authorisation of requests, and management of transmitted data is handled between clients. [[#**2.1.2**"|See More]]

## 2.0 Clients

### **2.1** Account Management

#### **2.1.2** 
> Users can connect with other accounts, choosing for each how much information that account is able to see

Users can make connection requests by:
- Scanning a QR Code with their Key Package / entering the Key Package manually 
- Searching for their username within the server's database
Either way, once the request is sent, and then accepted, the requestee will be given a series of characters comprising a 'verification code'. In order to confirm the connection, the requester must then type in this sequence, confirming they have matched with the correction person.

#### **2.1.3** 
> If a user loses access to their account for whatever reason, they can request account deletion so that duplicate redundant accounts don't confuse others. 

During the onboarding process, users have the option to select "Lost access to your account?" when invited to sign into their old account. Once they do, they can search all indexable accounts for their account, and select it.
