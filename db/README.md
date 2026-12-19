# Database

`schema.sql` creates a fresh ClearPath database.

```bash
mysql -u root -p < db/schema.sql
```

Run it once. It creates `clearpath`, the eight InnoDB tables, and the five starting offices.

The table diagram is [`docs/er-diagram.md`](../docs/er-diagram.md).
