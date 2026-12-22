START TRANSACTION;
INSERT INTO atelier_demo_version VALUES ('contest-v4', NOW());
INSERT INTO contest_entry (contest_id, post_id, created_at)
SELECT c.id, p.id, NOW()
FROM contest c
JOIN general_post p ON p.id IN (-51006, -51010, -51001)
WHERE c.id = 'contest' AND p.deleted_at IS NULL
  AND NOT EXISTS (
      SELECT 1 FROM contest_entry e WHERE e.contest_id = c.id AND e.post_id = p.id
  );
COMMIT;
