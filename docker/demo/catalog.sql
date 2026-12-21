SET NAMES utf8mb4;
START TRANSACTION;
INSERT INTO atelier_demo_version VALUES ('catalog-v1', NOW());
INSERT INTO member(id,nickname,email,phone,password,name,birth_date,profile_image_path,created_at,updated_at) VALUES
(-11001,'윤민지','minji@demo.invalid','demo-11001','!','윤민지','2000-01-01','/mock/mock-63.webp',now(),now()),
(-11002,'한지우','jiwoo@demo.invalid','demo-11002','!','한지우','2000-01-01','/mock/mock-62.webp',now(),now()),
(-11003,'김소은','soeun@demo.invalid','demo-11003','!','김소은','2000-01-01','/mock/mock-47.webp',now(),now()),
(-11004,'이현','hyun@demo.invalid','demo-11004','!','이현','2000-01-01','/mock/mock-56.webp',now(),now()),
(-11005,'정하루','guest@demo.invalid','demo-11005','!','정하루','2000-01-01',NULL,now(),now()),
(-11006,'SSAFY','ssafy@demo.invalid','demo-11006','!','SSAFY','2000-01-01',NULL,now(),now());

-- Non-login readers reproduce the catalog's likes and membership counts.
INSERT INTO member(id,nickname,email,phone,password,name,birth_date,created_at,updated_at)
WITH RECURSIVE readers(n) AS (SELECT 1 UNION ALL SELECT n+1 FROM readers WHERE n<128)
SELECT -12000-n,concat('독자',n),concat('reader',n,'@demo.invalid'),concat('demo-reader-',n),'!',concat('독자',n),'2000-01-01',now(),now() FROM readers;

INSERT INTO general_post(id,member_id,title,content,view_count,created_at,updated_at)
VALUES (-10001,-11001,'안개가 걷히기 전','해가 오르기 직전, 차가운 공기와 따뜻한 빛이 겹치는 순간을 담았습니다.',604,DATE_SUB('2026-12-04 09:00:00', INTERVAL 0 HOUR),DATE_SUB('2026-12-04 09:00:00', INTERVAL 0 HOUR));
INSERT INTO general_post_like(general_post_id,member_id,created_at,updated_at)
SELECT -10001,id,now(),now() FROM member WHERE id BETWEEN -12128 AND -12001;
INSERT INTO upload_file(member_id,target_type,target_id,original_name,stored_path,content_type,file_size,sort_order,created_at,updated_at)
VALUES (-11001,'GENERAL_POST_IMAGE',-10001,'mock-63.webp','catalog-10001-0.webp','image/webp',197136,0,now(),now());
INSERT INTO upload_file(member_id,target_type,target_id,original_name,stored_path,content_type,file_size,sort_order,created_at,updated_at)
VALUES (-11001,'GENERAL_POST_IMAGE',-10001,'mock-41.webp','catalog-10001-1.webp','image/webp',320466,1,now(),now());
INSERT INTO general_post(id,member_id,title,content,view_count,created_at,updated_at)
VALUES (-10002,-11002,'아무도 없는 오후','오후의 빛이 오래 머무는 방입니다. 사물 사이의 여백을 따라가 보세요.',438,DATE_SUB('2026-12-04 09:00:00', INTERVAL 1 HOUR),DATE_SUB('2026-12-04 09:00:00', INTERVAL 1 HOUR));
INSERT INTO general_post_like(general_post_id,member_id,created_at,updated_at)
SELECT -10002,id,now(),now() FROM member WHERE id BETWEEN -12094 AND -12001;
INSERT INTO upload_file(member_id,target_type,target_id,original_name,stored_path,content_type,file_size,sort_order,created_at,updated_at)
VALUES (-11002,'GENERAL_POST_IMAGE',-10002,'mock-62.webp','catalog-10002-0.webp','image/webp',245316,0,now(),now());
INSERT INTO upload_file(member_id,target_type,target_id,original_name,stored_path,content_type,file_size,sort_order,created_at,updated_at)
VALUES (-11002,'GENERAL_POST_IMAGE',-10002,'mock-24.webp','catalog-10002-1.webp','image/webp',318546,1,now(),now());
INSERT INTO general_post(id,member_id,title,content,view_count,created_at,updated_at)
VALUES (-10005,-11001,'들에서 보낸 하루','바람이 부는 들판에서 보낸 시간을 사진으로 남겼습니다.',381,DATE_SUB('2026-12-04 09:00:00', INTERVAL 4 HOUR),DATE_SUB('2026-12-04 09:00:00', INTERVAL 4 HOUR));
INSERT INTO general_post_like(general_post_id,member_id,created_at,updated_at)
SELECT -10005,id,now(),now() FROM member WHERE id BETWEEN -12073 AND -12001;
INSERT INTO upload_file(member_id,target_type,target_id,original_name,stored_path,content_type,file_size,sort_order,created_at,updated_at)
VALUES (-11001,'GENERAL_POST_IMAGE',-10005,'mock-61.webp','catalog-10005-0.webp','image/webp',274950,0,now(),now());
INSERT INTO upload_file(member_id,target_type,target_id,original_name,stored_path,content_type,file_size,sort_order,created_at,updated_at)
VALUES (-11001,'GENERAL_POST_IMAGE',-10005,'mock-57.webp','catalog-10005-1.webp','image/webp',200644,1,now(),now());
INSERT INTO general_post(id,member_id,title,content,view_count,created_at,updated_at)
VALUES (-10006,-11002,'해 질 무렵의 산책','하루가 저물 무렵, 빛이 물러나는 풍경을 담았습니다.',402,DATE_SUB('2026-12-04 09:00:00', INTERVAL 5 HOUR),DATE_SUB('2026-12-04 09:00:00', INTERVAL 5 HOUR));
INSERT INTO general_post_like(general_post_id,member_id,created_at,updated_at)
SELECT -10006,id,now(),now() FROM member WHERE id BETWEEN -12086 AND -12001;
INSERT INTO upload_file(member_id,target_type,target_id,original_name,stored_path,content_type,file_size,sort_order,created_at,updated_at)
VALUES (-11002,'GENERAL_POST_IMAGE',-10006,'mock-23.webp','catalog-10006-0.webp','image/webp',279442,0,now(),now());
INSERT INTO upload_file(member_id,target_type,target_id,original_name,stored_path,content_type,file_size,sort_order,created_at,updated_at)
VALUES (-11002,'GENERAL_POST_IMAGE',-10006,'mock-42.webp','catalog-10006-1.webp','image/webp',335130,1,now(),now());
INSERT INTO upload_file(member_id,target_type,target_id,original_name,stored_path,content_type,file_size,sort_order,created_at,updated_at)
VALUES (-11002,'GENERAL_POST_IMAGE',-10006,'mock-50.webp','catalog-10006-2.webp','image/webp',343888,2,now(),now());
INSERT INTO general_post(id,member_id,title,content,view_count,created_at,updated_at)
VALUES (-10007,-11003,'능선의 선','산을 오르며 발견한 능선의 선과 바위의 결입니다.',314,DATE_SUB('2026-12-04 09:00:00', INTERVAL 6 HOUR),DATE_SUB('2026-12-04 09:00:00', INTERVAL 6 HOUR));
INSERT INTO general_post_like(general_post_id,member_id,created_at,updated_at)
SELECT -10007,id,now(),now() FROM member WHERE id BETWEEN -12059 AND -12001;
INSERT INTO upload_file(member_id,target_type,target_id,original_name,stored_path,content_type,file_size,sort_order,created_at,updated_at)
VALUES (-11003,'GENERAL_POST_IMAGE',-10007,'mock-53.webp','catalog-10007-0.webp','image/webp',270566,0,now(),now());
INSERT INTO general_post(id,member_id,title,content,view_count,created_at,updated_at)
VALUES (-10008,-11004,'숲이 숨 쉬는 시간','나뭇잎 사이로 비치는 오후의 빛을 기록했습니다.',286,DATE_SUB('2026-12-04 09:00:00', INTERVAL 7 HOUR),DATE_SUB('2026-12-04 09:00:00', INTERVAL 7 HOUR));
INSERT INTO general_post_like(general_post_id,member_id,created_at,updated_at)
SELECT -10008,id,now(),now() FROM member WHERE id BETWEEN -12054 AND -12001;
INSERT INTO upload_file(member_id,target_type,target_id,original_name,stored_path,content_type,file_size,sort_order,created_at,updated_at)
VALUES (-11004,'GENERAL_POST_IMAGE',-10008,'mock-56.webp','catalog-10008-0.webp','image/webp',383484,0,now(),now());
INSERT INTO upload_file(member_id,target_type,target_id,original_name,stored_path,content_type,file_size,sort_order,created_at,updated_at)
VALUES (-11004,'GENERAL_POST_IMAGE',-10008,'mock-60.webp','catalog-10008-1.webp','image/webp',152460,1,now(),now());
INSERT INTO general_post(id,member_id,title,content,view_count,created_at,updated_at)
VALUES (-10009,-11001,'파도가 남긴 흰 선','일렁이는 물결 끝에서 잠깐 모습을 드러낸 흰 선입니다.',231,DATE_SUB('2026-12-04 09:00:00', INTERVAL 8 HOUR),DATE_SUB('2026-12-04 09:00:00', INTERVAL 8 HOUR));
INSERT INTO general_post_like(general_post_id,member_id,created_at,updated_at)
SELECT -10009,id,now(),now() FROM member WHERE id BETWEEN -12043 AND -12001;
INSERT INTO upload_file(member_id,target_type,target_id,original_name,stored_path,content_type,file_size,sort_order,created_at,updated_at)
VALUES (-11001,'GENERAL_POST_IMAGE',-10009,'mock-46.webp','catalog-10009-0.webp','image/webp',227280,0,now(),now());
INSERT INTO general_post(id,member_id,title,content,view_count,created_at,updated_at)
VALUES (-10010,-11003,'바람의 결','바람이 모래 위에 남긴 곡선을 따라가 보았습니다.',198,DATE_SUB('2026-12-04 09:00:00', INTERVAL 9 HOUR),DATE_SUB('2026-12-04 09:00:00', INTERVAL 9 HOUR));
INSERT INTO general_post_like(general_post_id,member_id,created_at,updated_at)
SELECT -10010,id,now(),now() FROM member WHERE id BETWEEN -12037 AND -12001;
INSERT INTO upload_file(member_id,target_type,target_id,original_name,stored_path,content_type,file_size,sort_order,created_at,updated_at)
VALUES (-11003,'GENERAL_POST_IMAGE',-10010,'mock-38.webp','catalog-10010-0.webp','image/webp',350832,0,now(),now());
INSERT INTO upload_file(member_id,target_type,target_id,original_name,stored_path,content_type,file_size,sort_order,created_at,updated_at)
VALUES (-11003,'GENERAL_POST_IMAGE',-10010,'mock-49.webp','catalog-10010-1.webp','image/webp',200942,1,now(),now());
INSERT INTO general_post(id,member_id,title,content,view_count,created_at,updated_at)
VALUES (-10013,-11002,'바닷가에서 고른 세 가지 색','모래와 파도 사이에서 계속 달라지는 푸른색을 사진으로 남겼어요. 다음에는 이 색을 섞어 작은 풍경화를 그려보고 싶습니다.',162,DATE_SUB('2026-12-04 09:00:00', INTERVAL 12 HOUR),DATE_SUB('2026-12-04 09:00:00', INTERVAL 12 HOUR));
INSERT INTO general_post_like(general_post_id,member_id,created_at,updated_at)
SELECT -10013,id,now(),now() FROM member WHERE id BETWEEN -12031 AND -12001;
INSERT INTO upload_file(member_id,target_type,target_id,original_name,stored_path,content_type,file_size,sort_order,created_at,updated_at)
VALUES (-11002,'GENERAL_POST_IMAGE',-10013,'mock-40.webp','catalog-10013-0.webp','image/webp',262112,0,now(),now());
INSERT INTO upload_file(member_id,target_type,target_id,original_name,stored_path,content_type,file_size,sort_order,created_at,updated_at)
VALUES (-11002,'GENERAL_POST_IMAGE',-10013,'mock-46.webp','catalog-10013-1.webp','image/webp',227280,1,now(),now());
INSERT INTO upload_file(member_id,target_type,target_id,original_name,stored_path,content_type,file_size,sort_order,created_at,updated_at)
VALUES (-11002,'GENERAL_POST_IMAGE',-10013,'mock-52.webp','catalog-10013-2.webp','image/webp',300252,2,now(),now());
INSERT INTO general_post(id,member_id,title,content,view_count,created_at,updated_at)
VALUES (-10014,-11001,'창가에 놓인 물건들','오후가 되면 방 안에서 가장 먼저 빛을 받는 자리를 살펴봤어요. 같은 구도에서 빛만 달라지는 순간이 좋아요.',201,DATE_SUB('2026-12-04 09:00:00', INTERVAL 13 HOUR),DATE_SUB('2026-12-04 09:00:00', INTERVAL 13 HOUR));
INSERT INTO general_post_like(general_post_id,member_id,created_at,updated_at)
SELECT -10014,id,now(),now() FROM member WHERE id BETWEEN -12042 AND -12001;
INSERT INTO upload_file(member_id,target_type,target_id,original_name,stored_path,content_type,file_size,sort_order,created_at,updated_at)
VALUES (-11001,'GENERAL_POST_IMAGE',-10014,'mock-45.webp','catalog-10014-0.webp','image/webp',449772,0,now(),now());
INSERT INTO upload_file(member_id,target_type,target_id,original_name,stored_path,content_type,file_size,sort_order,created_at,updated_at)
VALUES (-11001,'GENERAL_POST_IMAGE',-10014,'mock-39.webp','catalog-10014-1.webp','image/webp',605386,1,now(),now());
INSERT INTO upload_file(member_id,target_type,target_id,original_name,stored_path,content_type,file_size,sort_order,created_at,updated_at)
VALUES (-11001,'GENERAL_POST_IMAGE',-10014,'mock-55.webp','catalog-10014-2.webp','image/webp',336862,2,now(),now());
INSERT INTO general_post(id,member_id,title,content,view_count,created_at,updated_at)
VALUES (-10016,-11004,'비가 그친 뒤의 산책','비에 젖은 나무가 평소보다 짙어 보여 평소 지나치던 길에서 잠깐 멈췄어요.',174,DATE_SUB('2026-12-04 09:00:00', INTERVAL 15 HOUR),DATE_SUB('2026-12-04 09:00:00', INTERVAL 15 HOUR));
INSERT INTO general_post_like(general_post_id,member_id,created_at,updated_at)
SELECT -10016,id,now(),now() FROM member WHERE id BETWEEN -12035 AND -12001;
INSERT INTO upload_file(member_id,target_type,target_id,original_name,stored_path,content_type,file_size,sort_order,created_at,updated_at)
VALUES (-11004,'GENERAL_POST_IMAGE',-10016,'mock-36.webp','catalog-10016-0.webp','image/webp',530380,0,now(),now());
INSERT INTO upload_file(member_id,target_type,target_id,original_name,stored_path,content_type,file_size,sort_order,created_at,updated_at)
VALUES (-11004,'GENERAL_POST_IMAGE',-10016,'mock-48.webp','catalog-10016-1.webp','image/webp',311096,1,now(),now());
INSERT INTO upload_file(member_id,target_type,target_id,original_name,stored_path,content_type,file_size,sort_order,created_at,updated_at)
VALUES (-11004,'GENERAL_POST_IMAGE',-10016,'mock-59.webp','catalog-10016-2.webp','image/webp',294292,2,now(),now());
INSERT INTO general_post(id,member_id,title,content,view_count,created_at,updated_at)
VALUES (-10018,-11003,'물 위에 비친 하늘 연습','수면을 보며 밝은 부분과 어두운 부분을 어디까지 단순하게 나눌 수 있는지 기록했습니다.',129,DATE_SUB('2026-12-04 09:00:00', INTERVAL 17 HOUR),DATE_SUB('2026-12-04 09:00:00', INTERVAL 17 HOUR));
INSERT INTO general_post_like(general_post_id,member_id,created_at,updated_at)
SELECT -10018,id,now(),now() FROM member WHERE id BETWEEN -12023 AND -12001;
INSERT INTO upload_file(member_id,target_type,target_id,original_name,stored_path,content_type,file_size,sort_order,created_at,updated_at)
VALUES (-11003,'GENERAL_POST_IMAGE',-10018,'mock-37.webp','catalog-10018-0.webp','image/webp',281926,0,now(),now());
INSERT INTO upload_file(member_id,target_type,target_id,original_name,stored_path,content_type,file_size,sort_order,created_at,updated_at)
VALUES (-11003,'GENERAL_POST_IMAGE',-10018,'mock-43.webp','catalog-10018-1.webp','image/webp',218368,1,now(),now());
INSERT INTO upload_file(member_id,target_type,target_id,original_name,stored_path,content_type,file_size,sort_order,created_at,updated_at)
VALUES (-11003,'GENERAL_POST_IMAGE',-10018,'mock-54.webp','catalog-10018-2.webp','image/webp',347110,2,now(),now());
INSERT INTO general_post(id,member_id,title,content,view_count,created_at,updated_at)
VALUES (-10019,-11001,'오늘 작업대 위의 풍경','그림을 시작하기 전에 책상에 놓인 물건들을 찍어봤어요. 작업할 때 자주 쓰는 색이 한눈에 보이네요.',110,DATE_SUB('2026-12-04 09:00:00', INTERVAL 18 HOUR),DATE_SUB('2026-12-04 09:00:00', INTERVAL 18 HOUR));
INSERT INTO general_post_like(general_post_id,member_id,created_at,updated_at)
SELECT -10019,id,now(),now() FROM member WHERE id BETWEEN -12018 AND -12001;
INSERT INTO upload_file(member_id,target_type,target_id,original_name,stored_path,content_type,file_size,sort_order,created_at,updated_at)
VALUES (-11001,'GENERAL_POST_IMAGE',-10019,'mock-62.webp','catalog-10019-0.webp','image/webp',245316,0,now(),now());
INSERT INTO upload_file(member_id,target_type,target_id,original_name,stored_path,content_type,file_size,sort_order,created_at,updated_at)
VALUES (-11001,'GENERAL_POST_IMAGE',-10019,'mock-45.webp','catalog-10019-1.webp','image/webp',449772,1,now(),now());
INSERT INTO upload_file(member_id,target_type,target_id,original_name,stored_path,content_type,file_size,sort_order,created_at,updated_at)
VALUES (-11001,'GENERAL_POST_IMAGE',-10019,'mock-55.webp','catalog-10019-2.webp','image/webp',336862,2,now(),now());
INSERT INTO general_post(id,member_id,title,content,view_count,created_at,updated_at)
VALUES (-10021,-11002,'정원에서 찾은 초록','그늘에 있는 잎과 볕을 받은 잎을 번갈아 보며 색을 기록했어요. 사진마다 다른 초록이 어떤 안료와 닮았는지도 궁금합니다.',151,DATE_SUB('2026-12-04 09:00:00', INTERVAL 20 HOUR),DATE_SUB('2026-12-04 09:00:00', INTERVAL 20 HOUR));
INSERT INTO general_post_like(general_post_id,member_id,created_at,updated_at)
SELECT -10021,id,now(),now() FROM member WHERE id BETWEEN -12029 AND -12001;
INSERT INTO upload_file(member_id,target_type,target_id,original_name,stored_path,content_type,file_size,sort_order,created_at,updated_at)
VALUES (-11002,'GENERAL_POST_IMAGE',-10021,'mock-51.webp','catalog-10021-0.webp','image/webp',450032,0,now(),now());
INSERT INTO upload_file(member_id,target_type,target_id,original_name,stored_path,content_type,file_size,sort_order,created_at,updated_at)
VALUES (-11002,'GENERAL_POST_IMAGE',-10021,'mock-58.webp','catalog-10021-1.webp','image/webp',480468,1,now(),now());
INSERT INTO upload_file(member_id,target_type,target_id,original_name,stored_path,content_type,file_size,sort_order,created_at,updated_at)
VALUES (-11002,'GENERAL_POST_IMAGE',-10021,'mock-39.webp','catalog-10021-2.webp','image/webp',605386,2,now(),now());
INSERT INTO general_post(id,member_id,title,content,view_count,created_at,updated_at)
VALUES (-10022,-11002,'창을 열면 바다가','커튼 사이로 들어오는 빛과 멀리 보이는 바다를 그렸어요.',142,DATE_SUB('2026-12-04 09:00:00', INTERVAL 21 HOUR),DATE_SUB('2026-12-04 09:00:00', INTERVAL 21 HOUR));
INSERT INTO general_post_like(general_post_id,member_id,created_at,updated_at)
SELECT -10022,id,now(),now() FROM member WHERE id BETWEEN -12028 AND -12001;
INSERT INTO upload_file(member_id,target_type,target_id,original_name,stored_path,content_type,file_size,sort_order,created_at,updated_at)
VALUES (-11002,'GENERAL_POST_IMAGE',-10022,'mock-24.webp','catalog-10022-0.webp','image/webp',318546,0,now(),now());
INSERT INTO upload_file(member_id,target_type,target_id,original_name,stored_path,content_type,file_size,sort_order,created_at,updated_at)
VALUES (-11002,'GENERAL_POST_IMAGE',-10022,'mock-52.webp','catalog-10022-1.webp','image/webp',300252,1,now(),now());
INSERT INTO general_post(id,member_id,title,content,view_count,created_at,updated_at)
VALUES (-10024,-11003,'물가 너머의 안개','물과 산 사이의 경계가 흐려지는 아침을 담았습니다.',116,DATE_SUB('2026-12-04 09:00:00', INTERVAL 23 HOUR),DATE_SUB('2026-12-04 09:00:00', INTERVAL 23 HOUR));
INSERT INTO general_post_like(general_post_id,member_id,created_at,updated_at)
SELECT -10024,id,now(),now() FROM member WHERE id BETWEEN -12021 AND -12001;
INSERT INTO upload_file(member_id,target_type,target_id,original_name,stored_path,content_type,file_size,sort_order,created_at,updated_at)
VALUES (-11003,'GENERAL_POST_IMAGE',-10024,'mock-41.webp','catalog-10024-0.webp','image/webp',320466,0,now(),now());
INSERT INTO upload_file(member_id,target_type,target_id,original_name,stored_path,content_type,file_size,sort_order,created_at,updated_at)
VALUES (-11003,'GENERAL_POST_IMAGE',-10024,'mock-47.webp','catalog-10024-1.webp','image/webp',282902,1,now(),now());
INSERT INTO general_post(id,member_id,title,content,view_count,created_at,updated_at)
VALUES (-10025,-11004,'볕을 마주한 얼굴','얼굴의 윤곽보다 뺨에 번지는 빛을 먼저 그려봤어요.',123,DATE_SUB('2026-12-04 09:00:00', INTERVAL 24 HOUR),DATE_SUB('2026-12-04 09:00:00', INTERVAL 24 HOUR));
INSERT INTO general_post_like(general_post_id,member_id,created_at,updated_at)
SELECT -10025,id,now(),now() FROM member WHERE id BETWEEN -12026 AND -12001;
INSERT INTO upload_file(member_id,target_type,target_id,original_name,stored_path,content_type,file_size,sort_order,created_at,updated_at)
VALUES (-11004,'GENERAL_POST_IMAGE',-10025,'mock-42.webp','catalog-10025-0.webp','image/webp',335130,0,now(),now());
INSERT INTO upload_file(member_id,target_type,target_id,original_name,stored_path,content_type,file_size,sort_order,created_at,updated_at)
VALUES (-11004,'GENERAL_POST_IMAGE',-10025,'mock-50.webp','catalog-10025-1.webp','image/webp',343888,1,now(),now());
INSERT INTO general_post(id,member_id,title,content,view_count,created_at,updated_at)
VALUES (-10026,-11003,'파랑과 산호빛','차가운 파랑 옆에 따뜻한 주홍을 얹어 두 색이 서로 어떻게 보이는지 살펴봤어요.',83,DATE_SUB('2026-12-04 09:00:00', INTERVAL 25 HOUR),DATE_SUB('2026-12-04 09:00:00', INTERVAL 25 HOUR));
INSERT INTO general_post_like(general_post_id,member_id,created_at,updated_at)
SELECT -10026,id,now(),now() FROM member WHERE id BETWEEN -12014 AND -12001;
INSERT INTO upload_file(member_id,target_type,target_id,original_name,stored_path,content_type,file_size,sort_order,created_at,updated_at)
VALUES (-11003,'GENERAL_POST_IMAGE',-10026,'mock-43.webp','catalog-10026-0.webp','image/webp',218368,0,now(),now());
INSERT INTO upload_file(member_id,target_type,target_id,original_name,stored_path,content_type,file_size,sort_order,created_at,updated_at)
VALUES (-11003,'GENERAL_POST_IMAGE',-10026,'mock-37.webp','catalog-10026-1.webp','image/webp',281926,1,now(),now());
INSERT INTO upload_file(member_id,target_type,target_id,original_name,stored_path,content_type,file_size,sort_order,created_at,updated_at)
VALUES (-11003,'GENERAL_POST_IMAGE',-10026,'mock-54.webp','catalog-10026-2.webp','image/webp',347110,2,now(),now());
INSERT INTO general_post(id,member_id,title,content,view_count,created_at,updated_at)
VALUES (-10028,-11001,'겹쳐 바른 황토색','마른 물감 위로 새 색을 덧칠하며 남은 가장자리의 질감을 기록했어요.',77,DATE_SUB('2026-12-04 09:00:00', INTERVAL 27 HOUR),DATE_SUB('2026-12-04 09:00:00', INTERVAL 27 HOUR));
INSERT INTO general_post_like(general_post_id,member_id,created_at,updated_at)
SELECT -10028,id,now(),now() FROM member WHERE id BETWEEN -12016 AND -12001;
INSERT INTO upload_file(member_id,target_type,target_id,original_name,stored_path,content_type,file_size,sort_order,created_at,updated_at)
VALUES (-11001,'GENERAL_POST_IMAGE',-10028,'mock-49.webp','catalog-10028-0.webp','image/webp',200942,0,now(),now());
INSERT INTO upload_file(member_id,target_type,target_id,original_name,stored_path,content_type,file_size,sort_order,created_at,updated_at)
VALUES (-11001,'GENERAL_POST_IMAGE',-10028,'mock-38.webp','catalog-10028-1.webp','image/webp',350832,1,now(),now());
INSERT INTO general_post(id,member_id,title,content,view_count,created_at,updated_at)
VALUES (-10029,-11002,'흰 천과 옆얼굴','밝은 천과 머리카락의 어두운 부분을 함께 관찰한 인물 습작이에요.',93,DATE_SUB('2026-12-04 09:00:00', INTERVAL 28 HOUR),DATE_SUB('2026-12-04 09:00:00', INTERVAL 28 HOUR));
INSERT INTO general_post_like(general_post_id,member_id,created_at,updated_at)
SELECT -10029,id,now(),now() FROM member WHERE id BETWEEN -12019 AND -12001;
INSERT INTO upload_file(member_id,target_type,target_id,original_name,stored_path,content_type,file_size,sort_order,created_at,updated_at)
VALUES (-11002,'GENERAL_POST_IMAGE',-10029,'mock-50.webp','catalog-10029-0.webp','image/webp',343888,0,now(),now());
INSERT INTO general_post(id,member_id,title,content,view_count,created_at,updated_at)
VALUES (-10031,-11001,'연필로 그린 사과','사과 표면과 천의 주름을 연필의 압력만 바꿔 표현해 봤어요.',91,DATE_SUB('2026-12-04 09:00:00', INTERVAL 30 HOUR),DATE_SUB('2026-12-04 09:00:00', INTERVAL 30 HOUR));
INSERT INTO general_post_like(general_post_id,member_id,created_at,updated_at)
SELECT -10031,id,now(),now() FROM member WHERE id BETWEEN -12017 AND -12001;
INSERT INTO upload_file(member_id,target_type,target_id,original_name,stored_path,content_type,file_size,sort_order,created_at,updated_at)
VALUES (-11001,'GENERAL_POST_IMAGE',-10031,'mock-55.webp','catalog-10031-0.webp','image/webp',336862,0,now(),now());
INSERT INTO general_post(id,member_id,title,content,view_count,created_at,updated_at)
VALUES (-10032,-11002,'꽃 사이를 걷는 사람','들꽃 사이의 인물이 배경과 자연스럽게 이어지도록 밝은 색을 여러 번 덧칠했어요.',139,DATE_SUB('2026-12-04 09:00:00', INTERVAL 31 HOUR),DATE_SUB('2026-12-04 09:00:00', INTERVAL 31 HOUR));
INSERT INTO general_post_like(general_post_id,member_id,created_at,updated_at)
SELECT -10032,id,now(),now() FROM member WHERE id BETWEEN -12025 AND -12001;
INSERT INTO upload_file(member_id,target_type,target_id,original_name,stored_path,content_type,file_size,sort_order,created_at,updated_at)
VALUES (-11002,'GENERAL_POST_IMAGE',-10032,'mock-57.webp','catalog-10032-0.webp','image/webp',200644,0,now(),now());
INSERT INTO upload_file(member_id,target_type,target_id,original_name,stored_path,content_type,file_size,sort_order,created_at,updated_at)
VALUES (-11002,'GENERAL_POST_IMAGE',-10032,'mock-60.webp','catalog-10032-1.webp','image/webp',152460,1,now(),now());
INSERT INTO general_post(id,member_id,title,content,view_count,created_at,updated_at)
VALUES (-10034,-11004,'불이 켜진 가게 앞','가게의 불빛이 빈 길에 번지는 저녁 풍경을 그렸어요.',104,DATE_SUB('2026-12-04 09:00:00', INTERVAL 33 HOUR),DATE_SUB('2026-12-04 09:00:00', INTERVAL 33 HOUR));
INSERT INTO general_post_like(general_post_id,member_id,created_at,updated_at)
SELECT -10034,id,now(),now() FROM member WHERE id BETWEEN -12020 AND -12001;
INSERT INTO upload_file(member_id,target_type,target_id,original_name,stored_path,content_type,file_size,sort_order,created_at,updated_at)
VALUES (-11004,'GENERAL_POST_IMAGE',-10034,'mock-59.webp','catalog-10034-0.webp','image/webp',294292,0,now(),now());
INSERT INTO upload_file(member_id,target_type,target_id,original_name,stored_path,content_type,file_size,sort_order,created_at,updated_at)
VALUES (-11004,'GENERAL_POST_IMAGE',-10034,'mock-36.webp','catalog-10034-1.webp','image/webp',530380,1,now(),now());
INSERT INTO upload_file(member_id,target_type,target_id,original_name,stored_path,content_type,file_size,sort_order,created_at,updated_at)
VALUES (-11004,'GENERAL_POST_IMAGE',-10034,'mock-48.webp','catalog-10034-2.webp','image/webp',311096,2,now(),now());

INSERT INTO comment(general_post_id,member_id,content,created_at,updated_at)
VALUES (-10001,-11002,'부드러운 색이 새벽 공기를 떠올리게 해요.',now(),now());
INSERT INTO studio_member SELECT 'saturday',id,now() FROM member WHERE id BETWEEN -12017 AND -12001 OR id=-11001;
INSERT INTO studio_member SELECT 'urban',id,now() FROM member WHERE id BETWEEN -12012 AND -12001;
INSERT INTO studio_message(studio_id,member_id,content,created_at) VALUES ('saturday',-11001,'이번 토요일엔 겨울 풍경 작업을 함께 보고 싶어요!',now());
INSERT INTO studio_work VALUES ('saturday',-10005,1),('urban',-10001,1),('urban',-10002,2);
INSERT INTO exhibition_work VALUES ('light',-10001,1),('light',-10002,2),('light',-10005,3);
INSERT INTO contest_entry VALUES ('contest',-10001,now()),('contest',-10002,now()),('contest',-10007,now()),('contest',-10008,now()),('weekly',-10002,now()),('monthly',-10005,now());
INSERT INTO notice(member_id,title,content,pin_order,created_at,updated_at) VALUES
(-11001,'12월 온라인 전시가 열렸습니다','이달의 전시에서 월간 미술대회 선정작과 토요일의 작업실 공동 전시를 관람할 수 있습니다.',1,'2026-12-03','2026-12-03'),
(-11001,'12월 미술대회 참여 안내','홈의 월간 미술대회에서 대회 안내 및 참여를 선택한 뒤 커뮤니티에 등록한 작품으로 참여할 수 있습니다.',NULL,'2026-12-01','2026-12-01');
INSERT INTO faq(member_id,title,content,created_at,updated_at) VALUES
(-11001,'어떻게 작품을 올리나요?','로그인한 뒤 작품 등록에서 제목과 작품 사진을 추가하세요. 작품 이야기는 선택 사항입니다.',now(),now()),
(-11001,'작업실 채팅은 어디에 있나요?','작업실에 가입한 뒤 해당 작업실의 채팅 탭에서 메시지를 보낼 수 있습니다.',now(),now()),
(-11001,'구매 요청과 입찰은 어디에서 보나요?','마이페이지의 거래 내역에서 확인할 수 있습니다.',now(),now());
COMMIT;
