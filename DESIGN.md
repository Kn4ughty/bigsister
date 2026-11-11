# DESIGN
## 0.0 HOW TO READ
First digit of an index number is the part of Big Sister being designed.
Second digit is the index of the requirement header being referenced. If the digit is 0, then the content isn't referencing a requirement header, but needs to be addressed.
Third digit is the specific requirement point being addressed.
## 1.0 Server

### 1.0.1 Requests
Requests are handled as messages within the MLS protocol. Upon first loading the app, an HTTPS request is sent to the server to get its Key Package; all subsequent communication is handled through this channel.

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
