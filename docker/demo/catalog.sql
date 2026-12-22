-- This file and seed/*.sql run in the same mysql connection.
SET NAMES utf8mb4;
SET SESSION sql_mode = 'STRICT_TRANS_TABLES,NO_BACKSLASH_ESCAPES,NO_ENGINE_SUBSTITUTION';
START TRANSACTION;
SET @seed_time = NOW();
INSERT INTO atelier_demo_version VALUES ('catalog-v2', @seed_time);

-- Preserve the session account and any edited v1 posts or user interactions.
INSERT INTO member(id,nickname,email,phone,password,name,birth_date,created_at,updated_at)
SELECT -11006,'SSAFY','ssafy@demo.invalid','demo-11006','!','SSAFY','2000-01-01',NOW(),NOW()
WHERE NOT EXISTS (SELECT 1 FROM member WHERE id=-11006 AND email='ssafy@demo.invalid');

UPDATE general_post p JOIN member m ON m.id=p.member_id
SET p.deleted_at=NOW()
WHERE EXISTS (SELECT 1 FROM atelier_demo_version WHERE version='catalog-v1')
  AND p.id BETWEEN -10034 AND -10001 AND p.member_id BETWEEN -11004 AND -11001
  AND m.email LIKE '%@demo.invalid' AND p.created_at=p.updated_at AND p.deleted_at IS NULL
  AND EXISTS (SELECT 1 FROM upload_file f WHERE f.target_type='GENERAL_POST_IMAGE'
              AND f.target_id=p.id AND f.stored_path LIKE 'catalog-1%')
  AND NOT EXISTS (SELECT 1 FROM comment c WHERE c.general_post_id=p.id AND c.member_id<>-11002)
  AND NOT EXISTS (SELECT 1 FROM general_post_like l WHERE l.general_post_id=p.id
                  AND l.member_id NOT BETWEEN -12128 AND -12001);
