-- Optional local data. Select the target schema before running.
SET NAMES utf8mb4;
INSERT INTO studio (id,name,region,description,image,meeting) VALUES
('saturday','토요일의 작업실','온라인','주말마다 만나 서로의 작업을 보고, 한 달에 한 번 작은 전시를 엽니다.','/mock/mock-62.webp','매주 토요일 오후 2시 · 온라인'),
('urban','동네 스케치 클럽','서울','익숙한 골목을 걸으며 오늘 눈에 들어온 풍경을 그립니다.','/mock/mock-48.webp','매월 둘째 일요일 오전 11시 · 서울')
ON DUPLICATE KEY UPDATE id=id;

SET @today = DATE(UTC_TIMESTAMP() + INTERVAL 9 HOUR);
SET @month_start = DATE_FORMAT(@today,'%Y-%m-01');
SET @week_start = DATE_SUB(@today, INTERVAL WEEKDAY(@today) DAY);
INSERT INTO contest (id,label,title,description,cover,starts_at,ends_at) VALUES
('contest','월간 미술대회','이달의 빛','일상의 풍경에 남은 빛을 작품으로 남겨주세요.','/mock/mock-60.webp',@month_start,@month_start + INTERVAL 1 MONTH),
('monthly','이달의 공통 주제','계절의 색','계절을 떠올릴 때 가장 먼저 생각나는 색으로 그려보세요.','/mock/mock-44.webp',@month_start,@month_start + INTERVAL 1 MONTH),
('weekly','이번 주의 그림 주제','내가 머무는 자리','익숙한 자리를 새로운 시선으로 그려보세요.','/mock/mock-55.webp',@week_start,@week_start + INTERVAL 7 DAY)
ON DUPLICATE KEY UPDATE id=id;

INSERT INTO exhibition (id,kind,title,description,cover,starts_on,ends_on) VALUES
('light','월간 미술대회 선정작','빛이 머문 자리','일상의 풍경에 남은 빛을 각자의 시선으로 포착한 작품을 소개합니다.','/mock/mock-63.webp',@month_start,LAST_DAY(@today))
ON DUPLICATE KEY UPDATE id=id;
