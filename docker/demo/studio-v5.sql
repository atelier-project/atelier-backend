SET NAMES utf8mb4;
START TRANSACTION;

INSERT INTO studio (id, name, region, description, image, meeting) VALUES
('saturday', '강동구 스케치 클럽', '서울 강동구', '강동의 골목과 공원을 함께 걸으며 눈에 들어온 장면을 그립니다. 연필이나 펜으로 시작해 색을 얹고, 모임 끝에 각자의 스케치북을 펼쳐 감상을 나눕니다.', '/studio-covers/gangdong.webp', '매주 토요일 오후 2시 · 강동구 산책로'),
('mapo-cafe', '마포 카페 드로잉', '서울 마포구', '카페에 앉아 커피잔, 디저트, 창밖 풍경을 엽서 크기로 그립니다. 연필 선 위에 수채 물감을 가볍게 얹고 완성한 그림을 테이블에 모아 봅니다.', '/studio-covers/mapo-cafe.webp', '매월 첫째·셋째 일요일 오후 2시 · 마포 카페'),
('seongsu', '성수 드로잉 크루', '서울 성동구', '성수의 간판, 소품, 거리를 소재로 짧은 일러스트를 그립니다. 매번 한 가지 주제로 시작해 각자의 색과 구도로 완성하고 작업 과정을 공유합니다.', '/studio-covers/seongsu.webp', '매주 토요일 오전 11시 · 성수동'),
('jongno', '종로 골목 스케치', '서울 종로구', '종로의 계단과 오래된 골목을 걸으며 건물과 거리 풍경을 기록합니다. 마음에 드는 장소에서 각자 그린 뒤 다시 모여 그림과 관찰한 이야기를 나눕니다.', '/studio-covers/jongno.webp', '매월 둘째 토요일 오전 10시 · 종로 골목'),
('songpa', '송파 일상 스케치', '서울 송파구', '컵, 책, 창가처럼 지나치기 쉬운 일상을 한 장씩 기록합니다. 짧은 관찰 스케치로 시작해 평소 쓰는 펜과 색연필로 완성합니다.', '/studio-covers/songpa.webp', '매주 일요일 오전 11시 · 송파구'),
('urban', '홍대 어반 스케치', '서울 마포구', '홍대의 골목, 가게, 거리 풍경을 펜과 수채로 그립니다. 같은 동네에서 각자 고른 장면을 그려 한 페이지에 모아 봅니다.', '/studio-covers/hongdae.webp', '매월 둘째 일요일 오전 11시 · 홍대 거리'),
('gangnam-ipad', '강남 아이패드 드로잉', '서울 강남구', '아이패드로 거리 사진이나 현장 풍경을 그립니다. 스케치, 채색, 레이어 정리 순서로 작업하고 각자 사용한 브러시와 표현법을 나눕니다.', '/studio-covers/gangnam-ipad.webp', '매월 첫째·셋째 토요일 오후 3시 · 강남구'),
('sinchon-croquis', '신촌 인물 크로키', '서울 서대문구', '짧은 시간 안에 인물의 자세와 움직임을 잡는 크로키 모임입니다. 빠른 제스처 드로잉부터 조금 긴 포즈까지 순서대로 연습합니다.', '/studio-covers/sinchon-croquis.webp', '매주 토요일 오후 4시 · 신촌 작업실'),
('euljiro-night', '을지로 야간 스케치', '서울 중구', '해가 진 뒤 을지로의 조명과 간판, 골목을 그립니다. 어두운 면부터 정리하고 창과 조명에 색을 얹어 저녁 거리의 분위기를 담습니다.', '/studio-covers/euljiro-night.webp', '매월 마지막 토요일 오후 7시 · 을지로')
AS seed
ON DUPLICATE KEY UPDATE
    name = seed.name,
    region = seed.region,
    description = seed.description,
    image = seed.image,
    meeting = seed.meeting;

INSERT INTO studio_detail_cover (studio_id, image)
VALUES ('saturday', '/studio-covers/gangdong-detail.webp')
AS seed
ON DUPLICATE KEY UPDATE image = seed.image;

INSERT INTO atelier_demo_version (version, installed_at)
VALUES ('studio-v5', NOW())
ON DUPLICATE KEY UPDATE version = 'studio-v5';

COMMIT;
