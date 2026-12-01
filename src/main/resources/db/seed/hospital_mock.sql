-- Fictional data for search development only; no availability or booking claims.
BEGIN;
INSERT INTO hospitals (name, address, city, district, neighborhood, phone, is_mock)
SELECT v.name, v.address, v.city, v.district, v.neighborhood, v.phone, true
FROM (VALUES
    ('[테스트] 행복 동물병원', '서울특별시 강남구 역삼동 테헤란로 100', '서울특별시', '강남구', '역삼동', '02-000-0001'),
    ('[테스트] 서울 반려동물병원', '서울특별시 강남구 삼성동 영동대로 200', '서울특별시', '강남구', '삼성동', '02-000-0002'),
    ('[테스트] Happy Animal Clinic', '서울특별시 마포구 서교동 양화로 100', '서울특별시', '마포구', '서교동', '02-000-0003'),
    ('[테스트] 푸른 동물병원', '부산광역시 해운대구 우동 해운대로 100', '부산광역시', '해운대구', '우동', '051-000-0004'),
    ('[테스트] 우리 동물의료센터', '경기도 성남시 분당구 정자동 불정로 100', '경기도', '성남시 분당구', '정자동', '031-000-0005')
) AS v(name, address, city, district, neighborhood, phone)
WHERE NOT EXISTS (SELECT 1 FROM hospitals h WHERE h.is_mock AND h.name = v.name AND h.address = v.address);
COMMIT;
