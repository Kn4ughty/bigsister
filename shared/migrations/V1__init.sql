CREATE TABLE users (
	uuid BLOB NOT NULL PRIMARY KEY, -- contains a Uuid. Validated at test time
	group_id BLOB,
	display_name TEXT,
	profile_picture BLOB
) STRICT;

create TABLE message_queue (
    destination BLOB NOT NULL, -- Uuid
    time_created INTEGER NOT NULL,
    message BLOB NOT NULL,
    FOREIGN KEY(destination) REFERENCES users(uuid)
) STRICT;

-- this name isnt very good
create TABLE misc_memory (
    id INTEGER PRIMARY KEY CHECK (id = 0),
    -- 1 means true, 0 means false
    account_creation_confirmed INTEGER NOT NULL
) STRICT;

INSERT INTO misc_memory (id, account_creation_confirmed) VALUES (0, 0);
