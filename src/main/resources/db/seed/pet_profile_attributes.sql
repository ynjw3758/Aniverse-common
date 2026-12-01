-- 반려동물 등록 2단계(카테고리별 정보) 목데이터
-- 실행 대상 DB: pets_info
-- 같은 category_id + attribute_key 조합이 이미 있으면 추가하지 않는다.

WITH attribute_seed(category_code, attribute_key, label_ko, label_en, input_type, unit, is_required, sort_order, placeholder_ko, description_ko) AS (
    VALUES
        ('dog', 'activityLevel', '활동량', 'Activity level', 'select', NULL, false, 10, '선택해주세요', '평소 활동량을 선택해주세요.'),
        ('dog', 'walkingFrequency', '산책 빈도', 'Walking frequency', 'select', NULL, false, 20, '선택해주세요', '평균 산책 빈도를 선택해주세요.'),
        ('dog', 'livingType', '주 생활 공간', 'Primary living space', 'segmented', NULL, false, 30, NULL, '주로 생활하는 공간을 선택해주세요.'),

        ('cat', 'indoorOutdoor', '생활 형태', 'Living type', 'segmented', NULL, false, 10, NULL, '실내묘/외출묘 여부를 선택해주세요.'),
        ('cat', 'litterType', '주 사용 모래', 'Litter type', 'select', NULL, false, 20, '선택해주세요', '주로 사용하는 모래 종류를 선택해주세요.'),
        ('cat', 'scratchingPost', '스크래처 사용 여부', 'Scratching post use', 'segmented', NULL, false, 30, NULL, '스크래처 사용 여부를 선택해주세요.'),

        ('bird', 'cageSize', '케이지 크기', 'Cage size', 'text', NULL, false, 10, '예: 60 x 40 x 50 cm', '케이지 크기를 입력해주세요.'),
        ('bird', 'flightTime', '하루 비행/방목 시간', 'Daily flight time', 'number', '분', false, 20, '예: 60', '하루 평균 케이지 밖 활동 시간을 입력해주세요.'),
        ('bird', 'socialType', '사회성', 'Social preference', 'segmented', NULL, false, 30, NULL, '혼자 또는 함께 지내는 것을 선호하는지 선택해주세요.'),

        ('fish', 'aquariumSize', '수조 크기', 'Aquarium size', 'text', NULL, true, 10, '예: 30L, 2자 수조', '수조 용량 또는 크기를 입력해주세요.'),
        ('fish', 'waterType', '수질 타입', 'Water type', 'select', NULL, true, 20, '선택해주세요', '사육 수질을 선택해주세요.'),
        ('fish', 'waterTemperature', '수온', 'Water temperature', 'number', '℃', false, 30, '예: 25', '평균 수온을 입력해주세요.'),
        ('fish', 'cohabitationStatus', '합사 여부', 'Cohabitation status', 'segmented', NULL, false, 40, NULL, '현재 합사 상태를 선택해주세요.'),
        ('fish', 'filterUsage', '여과기 사용 여부', 'Filter use', 'segmented', NULL, false, 50, NULL, '여과기 사용 여부를 선택해주세요.'),

        ('rodent', 'cageSize', '케이지 크기', 'Cage size', 'text', NULL, false, 10, '예: 80 x 50 cm', '케이지 크기를 입력해주세요.'),
        ('rodent', 'wheelUsage', '쳇바퀴 사용 여부', 'Wheel use', 'segmented', NULL, false, 20, NULL, '쳇바퀴 사용 여부를 선택해주세요.'),
        ('rodent', 'cohabitationStatus', '합사 여부', 'Cohabitation status', 'segmented', NULL, false, 30, NULL, '현재 합사 상태를 선택해주세요.'),

        ('reptile', 'enclosureSize', '사육장 크기', 'Enclosure size', 'text', NULL, true, 10, '예: 90 x 45 x 45 cm', '사육장 크기를 입력해주세요.'),
        ('reptile', 'baskingTemperature', '핫스팟 온도', 'Basking temperature', 'number', '℃', false, 20, '예: 32', '핫스팟 평균 온도를 입력해주세요.'),
        ('reptile', 'uvbUsage', 'UVB 조명 사용 여부', 'UVB lighting use', 'segmented', NULL, false, 30, NULL, 'UVB 조명 사용 여부를 선택해주세요.'),

        ('amphibian', 'enclosureSize', '사육장 크기', 'Enclosure size', 'text', NULL, true, 10, '예: 45 x 45 x 60 cm', '사육장 크기를 입력해주세요.'),
        ('amphibian', 'humidity', '습도', 'Humidity', 'number', '%', false, 20, '예: 70', '평균 습도를 입력해주세요.'),
        ('amphibian', 'waterArea', '수역 구성 여부', 'Water area included', 'segmented', NULL, false, 30, NULL, '사육장 내 수역 유무를 선택해주세요.'),

        ('arthropod', 'enclosureSize', '사육장 크기', 'Enclosure size', 'text', NULL, true, 10, '예: 30 x 30 x 30 cm', '사육장 크기를 입력해주세요.'),
        ('arthropod', 'substrateType', '바닥재 종류', 'Substrate type', 'text', NULL, false, 20, '예: 코코피트', '주로 사용하는 바닥재를 입력해주세요.'),
        ('arthropod', 'feedingCycle', '급여 주기', 'Feeding cycle', 'text', NULL, false, 30, '예: 주 2회', '먹이 급여 주기를 입력해주세요.'),

        ('other', 'housingEnvironment', '사육 환경', 'Housing environment', 'text', NULL, false, 10, '예: 실내 케이지', '주 생활 환경을 입력해주세요.'),
        ('other', 'careNotes', '관리 참고사항', 'Care notes', 'textarea', NULL, false, 20, '특별히 관리가 필요한 내용을 입력해주세요.', '특별 관리 사항을 입력해주세요.')
), inserted_attributes AS (
    INSERT INTO pet_profile_attribute (
        category_id, attribute_key, label_ko, label_en, input_type, unit,
        is_required, sort_order, is_active, placeholder_ko, description_ko
    )
    SELECT c.category_id, s.attribute_key, s.label_ko, s.label_en, s.input_type, s.unit,
           s.is_required, s.sort_order, true, s.placeholder_ko, s.description_ko
    FROM attribute_seed s
    JOIN pet_category c ON c.code = s.category_code
    WHERE NOT EXISTS (
        SELECT 1
        FROM pet_profile_attribute a
        WHERE a.category_id = c.category_id
          AND a.attribute_key = s.attribute_key
    )
    RETURNING attribute_id
)
SELECT count(*) AS inserted_attribute_count FROM inserted_attributes;

WITH option_seed(category_code, attribute_key, option_value, option_label_ko, option_label_en, sort_order) AS (
    VALUES
        ('dog', 'activityLevel', 'LOW', '낮음', 'Low', 10),
        ('dog', 'activityLevel', 'MEDIUM', '보통', 'Medium', 20),
        ('dog', 'activityLevel', 'HIGH', '높음', 'High', 30),
        ('dog', 'walkingFrequency', 'ONE_OR_LESS_PER_DAY', '하루 1회 이하', 'Once or less per day', 10),
        ('dog', 'walkingFrequency', 'TWICE_PER_DAY', '하루 2회', 'Twice per day', 20),
        ('dog', 'walkingFrequency', 'THREE_OR_MORE_PER_DAY', '하루 3회 이상', 'Three or more per day', 30),
        ('dog', 'livingType', 'INDOOR', '실내', 'Indoor', 10),
        ('dog', 'livingType', 'OUTDOOR', '실외', 'Outdoor', 20),
        ('dog', 'livingType', 'BOTH', '실내·실외', 'Both', 30),

        ('cat', 'indoorOutdoor', 'INDOOR', '실내묘', 'Indoor cat', 10),
        ('cat', 'indoorOutdoor', 'OUTDOOR', '외출묘', 'Outdoor cat', 20),
        ('cat', 'indoorOutdoor', 'BOTH', '혼합', 'Both', 30),
        ('cat', 'litterType', 'BENTONITE', '벤토나이트', 'Bentonite', 10),
        ('cat', 'litterType', 'TOFU', '두부 모래', 'Tofu litter', 20),
        ('cat', 'litterType', 'WOOD', '우드 펠릿', 'Wood pellets', 30),
        ('cat', 'scratchingPost', 'USED', '사용', 'Used', 10),
        ('cat', 'scratchingPost', 'NOT_USED', '미사용', 'Not used', 20),

        ('bird', 'socialType', 'SINGLE', '혼자 생활', 'Lives alone', 10),
        ('bird', 'socialType', 'PAIR_OR_GROUP', '짝/무리 생활', 'Pair or group', 20),

        ('fish', 'waterType', 'FRESHWATER', '민물', 'Freshwater', 10),
        ('fish', 'waterType', 'SALTWATER', '해수', 'Saltwater', 20),
        ('fish', 'waterType', 'BRACKISH', '기수', 'Brackish water', 30),
        ('fish', 'cohabitationStatus', 'SINGLE', '단독', 'Single', 10),
        ('fish', 'cohabitationStatus', 'COMMUNITY', '합사', 'Community', 20),
        ('fish', 'cohabitationStatus', 'PLANNED', '예정', 'Planned', 30),
        ('fish', 'filterUsage', 'USED', '사용', 'Used', 10),
        ('fish', 'filterUsage', 'NOT_USED', '미사용', 'Not used', 20),

        ('rodent', 'wheelUsage', 'USED', '사용', 'Used', 10),
        ('rodent', 'wheelUsage', 'NOT_USED', '미사용', 'Not used', 20),
        ('rodent', 'cohabitationStatus', 'SINGLE', '단독', 'Single', 10),
        ('rodent', 'cohabitationStatus', 'COMMUNITY', '합사', 'Community', 20),

        ('reptile', 'uvbUsage', 'USED', '사용', 'Used', 10),
        ('reptile', 'uvbUsage', 'NOT_USED', '미사용', 'Not used', 20),

        ('amphibian', 'waterArea', 'INCLUDED', '있음', 'Included', 10),
        ('amphibian', 'waterArea', 'NOT_INCLUDED', '없음', 'Not included', 20)
)
INSERT INTO pet_profile_attribute_option (
    attribute_id, option_value, option_label_ko, option_label_en, sort_order, is_active
)
SELECT a.attribute_id, s.option_value, s.option_label_ko, s.option_label_en, s.sort_order, true
FROM option_seed s
JOIN pet_category c ON c.code = s.category_code
JOIN pet_profile_attribute a
  ON a.category_id = c.category_id
 AND a.attribute_key = s.attribute_key
WHERE NOT EXISTS (
    SELECT 1
    FROM pet_profile_attribute_option o
    WHERE o.attribute_id = a.attribute_id
      AND o.option_value = s.option_value
);
