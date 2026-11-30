-- Add up migration script here
DROP TABLE IF EXISTS users;
DROP TABLE IF EXISTS messages;
CREATE TABLE users (
	uuid varchar(36) NOT NULL,
	passkey varchar NOT NULL,
	PRIMARY KEY (uuid)
);

CREATE TABLE messages (
	recipient varchar NOT NULL,
	message bytea NOT NULL,
	message_receive_time timestamp NOT NULL DEFAULT NOW(),
	FOREIGN KEY (recipient) REFERENCES users(uuid) ON DELETE CASCADE
);
