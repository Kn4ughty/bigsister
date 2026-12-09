# Testing

to run the rust tests, make sure the server is running:
`cd ../server && cargo run`
and then you can run
`BIGSISTER_ADDRESS=http://127.0.0.1:8000 cargo test`

If you want to inspect the database, you'll need to use [sqlitebrowser](https://sqlitebrowser.org/), since it supports sqlcipher (which we use for encryption at rest).
Then for the password, change to binary password mode, and type in `0x04` :3
