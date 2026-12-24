-- ClearPath demo seed. Run after db/schema.sql:
--   mysql -u root -p clearpath < db/seed.sql
--
-- Password hashes only. The plain demo passwords are in the README.

USE clearpath;

INSERT INTO departments (name, code) VALUES
  ('Computer Science', 'CS'),
  ('Information Systems', 'IS'),
  ('Software Engineering', 'SE')
ON DUPLICATE KEY UPDATE name = VALUES(name);

INSERT INTO offices (name, type) VALUES
  ('Library', 'LIBRARY'),
  ('Dormitory', 'DORMITORY'),
  ('Cafeteria', 'CAFETERIA'),
  ('Department', 'DEPARTMENT'),
  ('Registrar', 'REGISTRAR')
ON DUPLICATE KEY UPDATE type = VALUES(type);

INSERT INTO users (
  university_id, email, full_name, phone, password_hash, role, department_id, office_id, active
) VALUES
  ('ADM/0001', 'admin@clearpath.local', 'Hanna Bekele', '+251 911000001',
   '$2a$10$Vsr1/yUxvZ/0aP3trRajHOiu1w2K.NusQhyTM9IAqFHoBGOZGnKIi', 'ADMIN', NULL, NULL, 1),
  ('LIB/0001', 'library@clearpath.local', 'Yonas Alemu', '+251 911000002',
   '$2a$10$5iorYWbm6nnb0vBMnIraZuiftwNRsYMMcx0TMmYpiYPrlfWlKSsJy', 'OFFICE_STAFF', NULL,
   (SELECT id FROM offices WHERE name = 'Library'), 1),
  ('DRM/0001', 'dormitory@clearpath.local', 'Marta Desta', '+251 911000003',
   '$2a$10$EH6nh8rkwu52XZ2abZiQd.3K7f0Sx00nbmmHr0s7xoHxSyriPZqoq', 'OFFICE_STAFF', NULL,
   (SELECT id FROM offices WHERE name = 'Dormitory'), 1),
  ('CAF/0001', 'cafeteria@clearpath.local', 'Kaleb Tadesse', '+251 911000004',
   '$2a$10$h9S6JPTFvDpGDbjM5VUKBuq8EYmy6fHnZzLVC3We60ApmtLVgI3eO', 'OFFICE_STAFF', NULL,
   (SELECT id FROM offices WHERE name = 'Cafeteria'), 1),
  ('DEP/0001', 'department@clearpath.local', 'Rahel Girma', '+251 911000005',
   '$2a$10$dm3IW7ZaC7BX6ULtmJikP.LM56eCf.SSQIQlmcDN5MApKMRVp4q7K', 'DEPARTMENT_HEAD',
   (SELECT id FROM departments WHERE code = 'CS'),
   (SELECT id FROM offices WHERE name = 'Department'), 1),
  ('REG/0001', 'registrar@clearpath.local', 'Samuel Abebe', '+251 911000006',
   '$2a$10$ygxPXok96MhteJlpatIgguxH9WD2nYDN6Y2YV4QeVVUfCCkRu7c9a', 'REGISTRAR', NULL,
   (SELECT id FROM offices WHERE name = 'Registrar'), 1),
  ('UGR/1001/16', 'selam@clearpath.local', 'Selam Tesfaye', '+251 911000101',
   '$2a$10$s5beuvOQFo55Ab2XNzWzJODI7YKSTl7cLp3JvN.5WnMuftAfr/U7O', 'STUDENT',
   (SELECT id FROM departments WHERE code = 'CS'), NULL, 1),
  ('UGR/1002/16', 'student2@clearpath.local', 'Abel Kebede', '+251 911000102',
   '$2a$10$LoyIhWoVWdzBwJJg2e/u1uvxmiH913VeFbFLC6GrXodfdBGmifl0G', 'STUDENT',
   (SELECT id FROM departments WHERE code = 'CS'), NULL, 1),
  ('UGR/1003/16', 'student3@clearpath.local', 'Meron Hailu', '+251 911000103',
   '$2a$10$LoyIhWoVWdzBwJJg2e/u1uvxmiH913VeFbFLC6GrXodfdBGmifl0G', 'STUDENT',
   (SELECT id FROM departments WHERE code = 'CS'), NULL, 1),
  ('UGR/1004/16', 'student4@clearpath.local', 'Nahom Assefa', '+251 911000104',
   '$2a$10$LoyIhWoVWdzBwJJg2e/u1uvxmiH913VeFbFLC6GrXodfdBGmifl0G', 'STUDENT',
   (SELECT id FROM departments WHERE code = 'IS'), NULL, 1),
  ('UGR/1005/16', 'student5@clearpath.local', 'Liya Mohammed', '+251 911000105',
   '$2a$10$LoyIhWoVWdzBwJJg2e/u1uvxmiH913VeFbFLC6GrXodfdBGmifl0G', 'STUDENT',
   (SELECT id FROM departments WHERE code = 'IS'), NULL, 1),
  ('UGR/1006/16', 'student6@clearpath.local', 'Dawit Solomon', '+251 911000106',
   '$2a$10$LoyIhWoVWdzBwJJg2e/u1uvxmiH913VeFbFLC6GrXodfdBGmifl0G', 'STUDENT',
   (SELECT id FROM departments WHERE code = 'IS'), NULL, 1),
  ('UGR/1007/16', 'student7@clearpath.local', 'Hiwot Mekonnen', '+251 911000107',
   '$2a$10$LoyIhWoVWdzBwJJg2e/u1uvxmiH913VeFbFLC6GrXodfdBGmifl0G', 'STUDENT',
   (SELECT id FROM departments WHERE code = 'SE'), NULL, 1),
  ('UGR/1008/16', 'student8@clearpath.local', 'Biruk Getachew', '+251 911000108',
   '$2a$10$LoyIhWoVWdzBwJJg2e/u1uvxmiH913VeFbFLC6GrXodfdBGmifl0G', 'STUDENT',
   (SELECT id FROM departments WHERE code = 'SE'), NULL, 1),
  ('UGR/1009/16', 'student9@clearpath.local', 'Ruth Worku', '+251 911000109',
   '$2a$10$LoyIhWoVWdzBwJJg2e/u1uvxmiH913VeFbFLC6GrXodfdBGmifl0G', 'STUDENT',
   (SELECT id FROM departments WHERE code = 'SE'), NULL, 1),
  ('UGR/1010/16', 'student10@clearpath.local', 'Eyob Fikadu', '+251 911000110',
   '$2a$10$LoyIhWoVWdzBwJJg2e/u1uvxmiH913VeFbFLC6GrXodfdBGmifl0G', 'STUDENT',
   (SELECT id FROM departments WHERE code = 'CS'), NULL, 1);

INSERT INTO clearance_requests (student_id, type, academic_year, status, submitted_at)
SELECT u.id, 'semester-end', '2026', 'IN_PROGRESS', NOW()
FROM users u
WHERE u.university_id = 'UGR/1001/16'
  AND NOT EXISTS (
    SELECT 1
    FROM clearance_requests r
    WHERE r.student_id = u.id
      AND r.academic_year = '2026'
      AND r.status NOT IN ('COMPLETED', 'CANCELLED')
  );

INSERT INTO clearance_steps (request_id, office_id, status)
SELECT r.id, o.id, 'PENDING'
FROM clearance_requests r
JOIN users u ON u.id = r.student_id
CROSS JOIN offices o
LEFT JOIN clearance_steps s
  ON s.request_id = r.id AND s.office_id = o.id
WHERE u.university_id = 'UGR/1001/16'
  AND r.academic_year = '2026'
  AND r.type = 'semester-end'
  AND r.status = 'IN_PROGRESS'
  AND o.type IN ('LIBRARY', 'DORMITORY', 'CAFETERIA', 'DEPARTMENT')
  AND s.id IS NULL;
