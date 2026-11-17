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

### 1.1 Account Management
#### **1.1.1** 
> Users can create accounts, choosing names and profile pictures

Clients can "take dibs" on a UUID by registering it with a secret password.


## 2.0 Clients

### **2.1** Account Management

#### **2.1.1** 
> Users can create accounts, choosing names and profile pictures

Users will be identified by a UUID, generated on device (collision chance is nill).

The client will automatically generate a secure password, then register this UUID and password pair to the DS. (This is effectively just automated account creation).
Then requests for new messages from a specific UUID must be accompanied with this password, thereby preventing message stealing.

The client will store their UUID as the credential in their KeyPackage

Names and profile pictures of users will be sent as an MLS message after the chat is initialised, and *not* as part of the KeyPackage.
This way names and profile pictures stay private and are not visible to any third parties unless authorised.

#### **2.1.2** 
> Users can connect with other accounts, choosing for each how much information that account is able to see

A button is present that opens an "Add new users" overlay.
Once open, users can choose to make connection requests by:
- Scanning a QR Code with their DS instance, KeyPackage and their Display Name (for user confirmation)
- Receiving a URI link that contains the same as above
- By making a "Introduction Request". See [[#**2.1.2.1** Introduction Requests]]

Each of these options will open a page with the requisite elements to perform its function.

Either way, once the request is sent, and then accepted, the requestee will be given a series of characters comprising a 'verification code'.
In order to confirm the connection, the requester **must** then type in this sequence, confirming they have matched with the correction person.

##### **2.1.2.1** Introduction Requests
Users can send a request to other users with whom they are connected for a list of that user's connections.
If accepted, this list will only return users who have chosen to be visible to introduction requests.
The requested users can then choose to accept or deny this request, or choose to automatically accept all introduction requests.
The returned list will contain Connections' Key Packages, usernames and profile pictures.

### **2.2** Location Sharing

#### **2.2.1**
> Users can passively share their location, as well as on/offline status and data such as battery life and mobile data connection strength (so as to explain if they fall off the radar) with a list of approved other users.

Updates are sent as serialized data (format TBD) via MLS to connected users at a period known to all parties. If this period is exceeded by some multiple of itself (TBD), the user is presumed to be offline by all would-be recipients.

For each connected user, the user can choose to share as many of location, battery level, and connection strength as they prefer. 
This is then sent in an individual chat.

When the status update is due, a service wakes, and sends a message to each chat with the relevant information.

##### **2.2.1.1** 
> They can choose the frequency with which their information updates, from roughly every 10 seconds to every few minutes.

A repeated alarm (android scheduled task) is set, triggered at an interval selected by the user during initial setup and configurable in settings.

##### **2.2.1.2**
> Users can choose to temporarily share their location much faster (for instance once a second) for purposes such as finding one another in a crowd.

On the main page of the client app, there is a large button to share location rapidly. Once selected, the user is presented with an intermediary challenge which warns the user about the potential battery impact & forces them to confirm their intent, and asks them to choose for how long they want to share their location at this increased rate. 
Once they confirm, they are prompted to select which of their connections they want to share with at this increased rate. 
Then the status update is then sent in existing chats every second until the selected period expires.
They also have the opportunity to cancel this operation early by pressing the same button (which will be visually altered to convey 'stop').

### **2.3** User Interface

#### **2.3.1**
> Users can view a map containing the location of all other accounts of which they have permission to view the location.

The primary page of the application is an OpenStreetMap map (either locally stored or streamed at the user's discretion). Overlaid upon this map is a dot for each person for whom the user can track their location. Dots consist of a user's profile picture within a circle with a white border. Users who are presumed to be offline are displayed in grayscale, whilst all others are full colour.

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
4. Username and profile pic setup, pfp setup should be skippable
5. An invitation to enter a server URL
6. An invitation to add a user (with a skip button)
7. A scrolling explanation of
    - The central map
    - How to track/view users
    - How to add users
    - How to configure settings
8. A "You're all set up!" page

A value will be stored in a Datastore to prevent the banner from displaying more than once.

#### Settings
An icon button is present in the top right corner. When clicked, it opens a page with all requisite settings, including:
- Transmission period
- Visibility in introduction requests
- Styling (themes, etc.)
- Notifications (TBD)
- Username and profile picture
