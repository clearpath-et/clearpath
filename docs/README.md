# Docs

The table diagram is in [er-diagram.md](er-diagram.md). Open that file first.

The colors, fonts, and page sketches are in [design.md](design.md) and [sketches.md](sketches.md).

The shared buttons, cards, badges, and messages are on the site at `/ui`.

The admin report cards and bottleneck chart are at `/admin/reports`.

The demo path from a new request to a certificate is in [clearance-path.md](clearance-path.md).

Demo users are loaded by [db/seed.sql](../db/seed.sql). The university IDs and passwords are in the project [README](../README.md). Backup and restore steps are in [db/README.md](../db/README.md).

The other files are the same tables, split so each part is easy to review:

- [er-accounts.md](er-accounts.md) — departments, offices, users
- [er-clearance.md](er-clearance.md) — a request and its office steps
- [er-records.md](er-records.md) — notifications, certificates, audit log
