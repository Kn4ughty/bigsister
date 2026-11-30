

# Dev setup
1. Install postgresql
2. Create a db for bigsister with `createdb bigsister`
3. Run these commands to setup a role and permissions for the bigsister user. You can optionally include a password
```bash
psql bigsister
```

```sql
CREATE USER bigsister;
GRANT CONNECT ON DATABASE bigsister TO bigsister;

GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA public TO bigsister;
GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA public TO bigsister;
ALTER DEFAULT PRIVILEGES IN SCHEMA public
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO bigsister;
ALTER DEFAULT PRIVILEGES IN SCHEMA public
GRANT USAGE, SELECT ON SEQUENCES TO bigsister;
GRANT CREATE ON SCHEMA public TO bigsister;
```
4. Install [SQLx CLI](https://crates.io/crates/sqlx-cli)
5. Create a file called `.env` in this directory with contents like:
```env
# Postgres
DATABASE_URL=postgres://bigsister@localhost:5432/bigsister
```
6. Run sqlx command: `sqlx migrate run`



# Testing
Make sure the db is running. Don't worry about migrations, they should automatically be run on startup.

```
cargo test
```

## Code coverage
```
cargo install cargo-llvm-cov
# Generate report as html and open in browser
cargo llvm-cov --open
```
