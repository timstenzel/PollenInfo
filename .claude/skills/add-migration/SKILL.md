---
name: add-migration
description: Steps for changing the server's PostgreSQL schema with a new Flyway migration. Use when adding or changing a table, column, index or constraint in :server.
---

# Add a database migration

1. **Never edit an applied migration.** `V1__init.sql` and every later file are frozen. Create the
   next `server/src/main/resources/db/migration/V<n>__<what>.sql` (check the highest number there).
2. Write it for the owner role (Flyway runs as `polleninfo_owner`); the app role
   `polleninfo_app` only gets `SELECT/INSERT/UPDATE/DELETE`, through the default privileges in
   `deploy/postgres/init/01-roles.sh` — no `GRANT` in the migration.
3. Mirror the change in the Exposed table object (`alarm/store/Tables.kt` or
   `account/store/AccountTables.kt`) — mirror only, the SQL is the source of truth. Instants are
   `timestampWithTimeZone` written at UTC; enum arrays hold enum names.
4. Add a case to `MigrationTest` (`unmigratedDatabase()`) if the migration transforms existing
   data; store tests use `cleanDatabase()`.
5. A local dev database out of step: reset it with
   `docker compose -f deploy/compose.dev.yaml down -v` then `up -d`.
6. Run `./gradlew :server:test` (needs Docker) and keep `server/CLAUDE.md`'s table list in step.
