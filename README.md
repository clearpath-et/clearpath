# ClearPath

Student clearance for the demo. The website, the API, and the database live in this repo.

## Database

The tables are created by [`db/schema.sql`](db/schema.sql). Run it once on a fresh MySQL 8 database:

```bash
mysql -u root -p < db/schema.sql
```

That creates the `clearpath` database, the eight tables, and the five starting offices: Library, Dormitory, Cafeteria, Department, and Registrar.

The diagram those tables follow is [`docs/er-diagram.md`](docs/er-diagram.md).
