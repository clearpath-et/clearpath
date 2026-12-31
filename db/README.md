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

If the database already has the earlier tables, run `schema.sql` again. `CREATE TABLE IF NOT EXISTS` adds `password_reset_tokens` and leaves the other tables as they are. That table stores `token_hash`, never the raw reset token. The same file also replaces `chk_offices_type` so an admin can add a campus office such as Finance.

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

Every decision writes one row to `audit_log` with who acted (`actor_id`), what happened (`action`), what it touched (`entity_type` and `entity_id`), and when (`created_at`).

| Decision | Action | Entity |
| --- | --- | --- |
| Approve a step | `STEP_APPROVED` | `clearance_step` |
| Reject a step | `STEP_REJECTED` | `clearance_step` |
| Ask for a re-check | `RECHECK_REQUESTED` | `clearance_step` |
| Final approval | `REQUEST_FINALIZED` | `clearance_request` |

The decision and its audit row share one transaction. If either one fails, neither is saved. `AuditLogDao` refuses to write outside an open transaction. The same transaction also inserts one unread `notifications` row for the student.

See who decided what after testing:

```bash
psql "$CLEARPATH_DB_URL" -f db/audit-check.sql
```

`AuditLogPostgresTest` checks these rules on a real Postgres when `CLEARPATH_TEST_DB_URL` is set. CI runs it on every pull request.
