# DESIGN

## Server


### Account Management

#### **1.1** "Users can create accounts, choosing names and profile pictures"
Accounts can be initialised through a single request to the server, containing public key and username. The private / public key pair will, obviously, be generated on the client's device. [[#Clients|See More]]
From here, signed requests can be sent to update / add usernames and profile pictures, as well as all other activity.
Accounts shall be stored in a Postgres database, with a public key used to verify interactions, as well as a username. If a profile picture is assigned, it will be stored statically as an image named with the user's public key. 
#### **1.2** "Users can connect with other accounts, choosing for each account how much information that account is able to see."
Users send connection requests to the server containing the public key of the user with whom they want to connect. This connection is passed on to the user via an empty ping to the notification websocket, and then a stored connection request table that the user can poll at their own volition (though typically in response to the notification) 
Users' connections to other users will be stored in a separate intermediary table containing the public keys of both users. Management of information sharing will be handled by the client, which will transmit as much information via the server as it is configured to. [[#Clients|See More]]

```
Accounts ex.                         Connections ex.                                                
+------------+----------+            +-------------+-------------+
| Public Key | Username |            | Connectee 1 | Connectee 2 |
+------------+----------+            +-------------+-------------+
| 4354y89thr | Maddie   |            | 4354y89thr  | hju76t5grf  | %% Maddie is connected with Dawn %%
+------------+----------+            +-------------+-------------+
| hju76t5grf | Dawn     |            | hju76t5grf  | nhbtgrghyb  | %% Dawn is connected with Lycanea %%
+------------+----------+            +-------------+-------------+
| nhbtgrghyb | Lycanea  |            | nhbtgrghyb  | 4354y89thr  | %% Lycanea is connected with Maddie %%
+------------+----------+            +-------------+-------------+
                                     NOTE: Although these comments are
                                           written as "<1> connects
                                           with <2>", order Does Not
                                           Matter %%


Connection Requests ex.
+------------+------------+
| Requestor  | Requestee  |
+------------+------------+
| 4354y89thr | hju76t5grf | %% Maddie requests to connect with Dawn %%
+------------+------------+
| hju76t5grf | nhbtgrghyb | %% Dawn requests to connect with Lycanea %%
+------------+------------+
| nhbtgrghyb | 4354y89thr | %% Lycanea requests to connect with Maddie %%
+------------+------------+
```

## Clients
Users can make connection requests by:
- Scanning a QR Code with their public key / entering the key manually
- Searching for their username within the app
Either way, once the request is sent, and then accepted, the requestee will be given a series of characters comprising a 'verification code'. In order to confirm the connection, the requester must then type in this sequence, confirming they have matched with the correction person.
