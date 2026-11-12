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

A button is present in the bottom left corner (floating just above the bottom panel) that opens an "Add new users" overlay.
Once open, users can choose to make connection requests by:
- Scanning a QR Code with their Key Package and host server URL/IP 
- Receiving a URI link that contains the encoded Key Package and host server URL/IP
- By making a "Introduction Request". See [[#**2.1.2.1** Introduction Requests]]

Each of these options will open a page with the requisite elements to perform its function.

Either way, once the request is sent, and then accepted, the requestee will be given a series of characters comprising a 'verification code'. In order to confirm the connection, the requester must then type in this sequence, confirming they have matched with the correction person.

##### **2.1.2.1** Introduction Requests
Users can send a request to other users with whom they are connected for a list of that user's connections.
If accepted, this list will only return users who have chosen to be visible to introduction requests.
The requested users can then choose to accept or deny this request, or choose to automatically accept all introduction requests.
The returned list will contain Connections' Key Packages, usernames and profile pictures.

### **2.2** Location Sharing

#### **2.2.1**
> Users can passively share their location, as well as on/offline status and data such as battery life and mobile data connection strength (so as to explain if they fall off the radar) with a list of approved other users.

Updates are sent as plaintext JSON via MLS to connected users at a period known to all parties. If this period is exceeded by some multiple of itself (TBD), the user is presumed to be offline by all would-be recipients.
For each connected user, the user can choose to share as many of location, battery level, and connection strength as they prefer. For each datum, a group is created containing the members who are allowed to receive that datum, and it will be encrypted and sent to the groupchat.
When the update period expires and a new update is due, a service wakes, and sends a message in each of these group chats with the relevant information.

##### **2.2.1.1** 
> They can choose the frequency with which their information updates, from roughly every 10 seconds to every few minutes.

A repeated alarm is set, triggered at an interval selected by the user during initial setup and configurable in settings.

##### **2.2.1.2**
> Users can choose to temporarily share their location much faster (for instance once a second) for purposes such as finding one another in a crowd.

On the main page of the client app, there is a large button to share location rapidly. Once selected, the user is presented with an intermediary challenge which warns the user about the potential battery impact & forces them to confirm their intent, and asks them to choose for how long they want to share their location at this increased rate. 
Once they confirm, they are prompted to select which of their connections they want to share with at this increased rate. A new groupchat is created with these users. Until the selected period expires, the user sends their location data to that group chat every second. They also have the opportunity to cancel this operation early by pressing the same button (which will be visually altered to convey 'stop').

### **2.3** User Interface

#### **2.3.1**
> Users can view a map containing the location of all other accounts of which they have permission to view the location.

The primary page of the application is an OpenMaps map (either locally stored or streamed at the user's discretion). Overlaid upon this map is a dot for each person for whom the user can track their location. Dots consist of a user's profile picture within a circle with a white border. Users who are presumed to be offline are displayed in grayscale, whilst all others are full colour.

##### **2.3.1.1**
> They can select any individual user on that map to track that user's location live, as well as view a trace of past location pings.


At the bottom of the screen is a handle for a panel that can be dragged up to reveal a list of all the connected users. Any of these users can be selected to open a User Panel, which comprises:
- A header line, displaying the user's profile picture and name, as well as battery life and connection strength if applicable
- A row of buttons with options for removing or managing permissions, as well as requesting introductions
Any dot can be selected; doing so will focus that dot, and reveal a polyline trace showing the last hour's worth of location history. Selecting a dot will also change the handle at the bottom of the screen to open that user's User Panel. 

#### **2.3.2**
> When opening the app, users are greeted with a startup screen that has them grant necessary permissions + shows them core features of the app.

The startup screen is a series of pages in the form we're all familiar with.
It should display:
1. A "Welcome" page
2. A request for location permissions
3. A request for power management exemptions
4. An invitation to enter a server URL
5. An invitation to add a user (with a skip button)
6. A scrolling explanation of
    - The central map
    - How to track/view users
    - How to add users
    - How to configure settings
7. A "You're all set up!" page

A value will be stored in a Datastore to prevent the banner from displaying more than once.

#### Settings
An icon button is present in the top right corner. When clicked, it opens a page with all requisite settings, including:
- Transmission period
- Visibility in introduction requests
- Styling (themes, etc.)
- Notifications (TBD)
