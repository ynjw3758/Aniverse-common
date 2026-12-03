# 병원·건강 일정 API 명세

기준: 2026-12-03 현재 Common 서비스 코드. `/Pets-social/Common`은 Common 직접 호출 시 공통 접두사다.

현재 병원과 운영 정책은 목데이터이며 실제 병원 예약 시스템, 병원 승인, 알림과 연동되지 않는다. `PENDING` 저장은 병원에 실제 접수되거나 확정됐다는 뜻이 아니다.

## 공통 호출과 인증

프론트는 `POST /Pets-social/gateway/api-proxy`에 SID 쿠키와 다음 중계 JSON을 보낸다. 아래 `endpoint`는 공통 접두사를 제외한 경로다. GET에서 `body`는 게이트웨이가 쿼리 파라미터로 변환하기 위한 중계 JSON 필드이며 Common GET의 요청 본문이 아니다.

```json
{ "service": "common", "endpoint": "api/hospitals", "method": "GET", "body": { "keyword": "행복", "page": 0, "size": 20 } }
```

게이트웨이는 SID 인증 후 내부 요청에 `X-User-Id` UUID를 넣는다. 예약 신청·변경·내 예약 포함 가능 시간 조회·건강 일정 생성은 이 헤더가 필수다. 병원 검색 컨트롤러는 헤더를 직접 받지 않는다. `X-User-Id`는 외부 클라이언트가 임의로 지정하지 못하도록 Common 직접 접근을 제한하고 게이트웨이에서 검증·주입해야 한다.

Common 성공 응답은 `{ "code": 200, "msg": "success", "data": ... }` 형태이며 생성은 HTTP 201이다. 현재 게이트웨이는 성공 응답을 HTTP 200과 `{code:200,msg:"요청 완료",data:...}` 형태로 감싼다. 오류 본문은 게이트웨이 전달 형태에 따라 달라질 수 있다.

## 1. 병원 검색

`GET /api/hospitals?keyword={keyword}&page=0&size=20`

`keyword`는 필수(공백 제거 후 1~100자), `page` 기본 0, `size` 기본 20·최대 100. 병원명·주소 부분 일치, 영문 대소문자·공백 무시, 자음만으로 이루어진 초성 검색을 지원한다. 결과는 `items`, `page`, `size`, `hasNext`를 반환한다.

```json
{
  "code": 200, "msg": "success",
  "data": {
    "items": [{
      "hospitalId": 1, "name": "행복 동물병원", "address": "서울특별시 강남구 역삼동 테헤란로 100",
      "city": "서울특별시", "district": "강남구", "neighborhood": "역삼동", "phone": "02-000-0001",
      "isMock": true,
      "businessHours": {"openTime":"10:00", "closeTime":"19:00", "breakStart":"12:00", "breakEnd":"13:00", "lastBookingTime":"18:00", "timeZone":"Asia/Seoul", "isMock":true}
    }],
    "page": 0, "size": 20, "hasNext": false
  }
}
```

운영 정책이 없으면 `businessHours`는 `null`이다. 검색된다고 실제 예약 가능한 병원이라는 의미는 아니다. 병원 대표 이미지, 지도 서비스 연동은 미구현이다.

## 2. 예약 가능 시간과 내 예약 조회

`GET /api/hospitals/{hospitalId}/available-times?date=YYYY-MM-DD`

게이트웨이 요청:

```json
{"service":"common","endpoint":"api/hospitals/1/available-times","method":"GET","body":{"date":"2026-12-15"}}
```

```json
{
  "code": 200, "msg": "success",
  "data": {
    "hospitalId": 1, "date": "2026-12-15",
    "availableTimes": ["10:00", "11:00", "11:30", "13:00"],
    "hasMyReservation": true,
    "myReservations": [{"reservationId":7,"petId":"550e8400-e29b-41d4-a716-446655440000","time":"10:30","status":"PENDING","isConfirmed":false,"canModify":true,"version":0}]
  }
}
```

위 시간은 일부 예시다. 점심과 운영 종료·마지막 예약 시작 이후 시간, 이미 지난 시간, 모든 사용자의 활성 `PENDING`·`CONFIRMED` 예약 시간은 서버가 제외한다. 같은 시간대의 수용 인원은 현재 1명이다. `myReservations`는 선택한 병원·날짜의 로그인 사용자 예약만 포함하며, 해당 계정의 다른 반려동물도 포함한다. 취소·거절·소프트 삭제된 예약은 제외한다. 다른 사용자의 신원은 반환하지 않는다. 예약이 없으면 `hasMyReservation: false`, `myReservations: []`다.

목병원 정책은 한국 시간 10:00~19:00, 휴게 12:00~13:00, 30분 간격, 마지막 예약 시작 18:00이다. 요일별 휴무·임시 휴무·병원의 전화 예약 등 외부 예약은 아직 반영되지 않는다. 정책 없는 병원은 409 `E0106`이다.

## 3. 병원 예약 신청

`POST /api/me/pets/{petId}/hospital-reservations`

```json
{
  "service":"common", "endpoint":"api/me/pets/550e8400-e29b-41d4-a716-446655440000/hospital-reservations", "method":"POST",
  "body":{"hospitalId":1,"purpose":"VACCINATION","requestedAt":"2026-12-15T14:30:00+09:00","memo":"예방접종 상담 부탁드립니다."}
}
```

`hospitalId`는 병원 숫자 ID, `requestedAt`은 UTC 오프셋이 포함된 미래 시각, `memo`는 선택·최대 1000자다. `purpose`는 `VACCINATION`(예방접종), `CHECKUP`(건강검진), `CONSULTATION`(진료·상담), `MEDICATION_CONSULTATION`(처방·투약 상담) 중 하나다.

```json
{
  "code":201,"msg":"reservation request saved",
  "data":{"reservationId":7,"petId":"550e8400-e29b-41d4-a716-446655440000","hospitalId":1,"purpose":"VACCINATION","requestedAt":"2026-12-15T14:30:00+09:00","confirmedAt":null,"memo":"예방접종 상담 부탁드립니다.","status":"PENDING","isConfirmed":false,"canModify":true,"version":0,"isMock":true,"createdAt":"2026-12-03T10:00:00+09:00"}
}
```

예약자 UUID는 본문이 아니라 인증 헤더에서 가져와 `requested_by`에 저장한다. 소유권과 시간 가능 여부를 확인하며 중복 점유 시 409 `E0107`. 시간대 오프셋 문자열은 직렬화 시 달라져도 같은 시각일 수 있다.

## 4. 신청 대기 예약 변경

`PATCH /api/me/pets/{petId}/hospital-reservations/{reservationId}`

```json
{
  "service":"common", "endpoint":"api/me/pets/550e8400-e29b-41d4-a716-446655440000/hospital-reservations/7", "method":"PATCH",
  "body":{"version":0,"requestedAt":"2026-12-15T15:00:00+09:00","memo":"변경된 메모"}
}
```

`version`은 조회 또는 직전 성공 응답에서 받은 숫자, `requestedAt`은 필수 미래 시각이다. `memo`는 선택이며 생략하거나 `null`이면 기존 메모가 지워진다. 병원·목적은 변경하지 않는다. 성공 시 `reservationId`, 증가한 `version`, `status`, `updatedAt`, `requestedAt`, `memo`, `isConfirmed`, `canModify`를 반환한다.

예약 행 잠금 후 소유자·`PENDING` 상태·버전을 다시 확인한다. 이미 승인되었거나 버전이 오래된 경우 409 `E0109`, 변경 시간이 점유되었거나 허용되지 않으면 409 `E0107`, 없는 예약이나 본인 소유가 아니면 404 `E0108`이다. 조회의 `canModify`는 조회 시점의 상태이므로 성공을 보장하지 않는다. 추후 병원 승인 API도 동일한 행을 잠그거나 조건부 갱신하고 버전을 증가시켜야 한다. 승인 API는 현재 미구현이다.

## 5. 개인 건강 일정 추가

`POST /api/me/pets/{petId}/health/schedules`

시간이 정해진 경우:

```json
{"scheduleType":"VACCINATION","allDay":false,"scheduledAt":"2026-12-15T14:30:00+09:00","title":"예방접종","memo":"메모","details":{}}
```

시간을 정하지 않은 날짜 전용 일정:

```json
{"scheduleType":"OTHER","allDay":true,"scheduledDate":"2026-12-15","title":"건강 기록","memo":null,"details":{}}
```

`scheduleType`은 `VACCINATION`, `MEDICATION`, `HOSPITAL_VISIT`, `CHECKUP`, `OTHER`. `allDay:true`는 `scheduledDate`만, `false`는 오프셋이 포함된 `scheduledAt`만 사용한다. 이 API는 개인 일정을 저장하며 병원 예약을 접수하지 않는다. 응답에는 `scheduleId`, `scheduleType`, `scheduledAt`, `scheduledDate`, `allDay`, `title`, `memo`, `details`, `status`, `createdAt`, `updatedAt`이 포함된다.

## 공통 오류와 미구현 기능

- 400 `E0101`: UUID 형식 오류; `E0102`: 요청값 오류. JSON 파싱 오류는 기존 `E0011`을 사용할 수 있다.
- 404 `E0104`: 반려동물 없음 또는 소유하지 않음; `E0105`: 병원 없음; `E0108`: 예약 없음 또는 소유하지 않음.
- 409 `E0106`: 병원 예약 정책 없음; `E0107`: 시간 충돌 또는 예약 불가; `E0109`: 변경된 상태·버전.
- 예약 상세 조회·목록·취소, 병원 담당자 승인·거절, 외부 병원 시스템 연동, 알림 및 병원 관리자 설정 API는 미구현이다.
- 예약 목록은 해당 병원·날짜별 `available-times`에 포함된 본인 예약 요약만 존재한다.
- 운영·예약 가능 정보는 목데이터와 Aniverse DB 내 예약만 반영하며 실제 병원 상황을 보장하지 않는다.
