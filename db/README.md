# Database

`schema.sql` creates a fresh ClearPath database.

```bash
mysql -u root -p < db/schema.sql
```

Run it once. It creates `clearpath`, the eight InnoDB tables, and the five starting offices.

The table diagram is [`docs/er-diagram.md`](../docs/er-diagram.md).

After the schema, load the demo users:

```bash
mysql -u root -p clearpath < db/seed.sql
```

The demo university IDs and passwords are in the project [README](../README.md). The SQL file stores only BCrypt hashes.
