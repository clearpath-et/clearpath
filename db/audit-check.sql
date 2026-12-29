-- Who decided what, and when.
--   psql "$CLEARPATH_DB_URL" -f db/audit-check.sql

SELECT a.id,
       a.created_at,
       u.full_name AS actor,
       u.role AS actor_role,
       a.action,
       a.entity_type,
       a.entity_id,
       a.detail
FROM audit_log a
LEFT JOIN users u ON u.id = a.actor_id
ORDER BY a.id DESC
LIMIT 20;

-- How many decisions of each kind have been recorded.
SELECT action, COUNT(*) AS total
FROM audit_log
GROUP BY action
ORDER BY action;
