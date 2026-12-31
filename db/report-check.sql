-- Direct SQL counts to compare with GET /api/admin/reports/summary.
--   psql "$CLEARPATH_DB_URL" -f db/report-check.sql

-- total: every request that has been submitted, including cancelled ones.
SELECT COUNT(*) AS total
FROM clearance_requests
WHERE status <> 'DRAFT';

-- pending: active requests with no rejected office step.
SELECT COUNT(*) AS pending
FROM clearance_requests r
WHERE r.status IN ('SUBMITTED', 'IN_PROGRESS', 'READY_FOR_REGISTRAR')
  AND r.id NOT IN (SELECT request_id FROM clearance_steps WHERE status = 'REJECTED');

-- rejected: active requests with at least one rejected office step.
SELECT COUNT(DISTINCT r.id) AS rejected
FROM clearance_requests r
JOIN clearance_steps s ON s.request_id = r.id
WHERE s.status = 'REJECTED'
  AND r.status IN ('SUBMITTED', 'IN_PROGRESS', 'READY_FOR_REGISTRAR');

-- completed: finished requests.
SELECT COUNT(*) AS completed
FROM clearance_requests
WHERE status = 'COMPLETED';

-- offices: requests still waiting at each office.
SELECT o.id,
       o.name,
       CASE
         WHEN o.type = 'REGISTRAR' THEN (
           SELECT COUNT(*)
           FROM clearance_requests r
           WHERE r.status = 'READY_FOR_REGISTRAR'
         )
         ELSE (
           SELECT COUNT(*)
           FROM clearance_steps s
           JOIN clearance_requests r ON r.id = s.request_id
           WHERE s.office_id = o.id
             AND s.status = 'PENDING'
             AND r.status IN ('SUBMITTED', 'IN_PROGRESS', 'READY_FOR_REGISTRAR')
         )
       END AS pending
FROM offices o
ORDER BY CASE o.type
  WHEN 'LIBRARY' THEN 1
  WHEN 'DORMITORY' THEN 2
  WHEN 'CAFETERIA' THEN 3
  WHEN 'DEPARTMENT' THEN 4
  WHEN 'REGISTRAR' THEN 100
  ELSE 50
END, o.id;
