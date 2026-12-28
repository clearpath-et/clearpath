# Database

ClearPath stores its tables in Neon Postgres. `schema.sql` creates them on the Neon database named in `CLEARPATH_DB_URL`.

Apply the schema once:

```bash
psql "$CLEARPATH_DB_URL" -f db/schema.sql
```

If `psql` is not installed, Docker can run it:

```bash
docker run --rm -i -e DATABASE_URL="$CLEARPATH_DB_URL" postgres:16 \
  sh -c 'psql "$DATABASE_URL" -v ON_ERROR_STOP=1' < db/schema.sql
```

The Neon SQL editor can run the same file. Do not paste the connection string into git.

The table diagram is [`docs/er-diagram.md`](../docs/er-diagram.md).

After the schema, load the demo users:

```bash
psql "$CLEARPATH_DB_URL" -f db/seed.sql
```

The demo university IDs and passwords are in the project [README](../README.md). The SQL file stores only BCrypt hashes.

## Report counts

`report-check.sql` holds plain SQL counts for `GET /api/admin/reports/summary`. Run it and compare each result with the API response:

```bash
psql "$CLEARPATH_DB_URL" -f db/report-check.sql
```

## Audit log

Every decision writes one row to `audit_log` inside the same database transaction as the status change, so a rolled-back decision also rolls back its audit row. Standard actions are `STEP_APPROVED`, `STEP_REJECTED`, `RECHECK_REQUESTED` (on `clearance_step`), and `REQUEST_FINALIZED` (on `clearance_request`).

Check the latest rows after testing:

```sql
SELECT id, actor_id, action, entity_type, entity_id, detail, created_at
FROM audit_log
ORDER BY id DESC
LIMIT 20;
```
