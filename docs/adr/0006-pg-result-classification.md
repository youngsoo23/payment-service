# ADR-0006: PG 결과 분류 — 확정 거절은 허용 목록, 나머지는 결과 불명

- 상태: 승인 (2026-12-04)
- 배경: PG 호출 실패에는 "처리되지 않음"과 "처리 여부를 모름"이 섞여 있다. 토스 문서는 어떤 에러 코드가 어느 쪽인지 명시하지 않는다.
- 결정: 4xx이면서 허용 목록에 있는 코드만 `PgRejectedException`으로 본다. 타임아웃, 연결 오류, 5xx, 목록에 없는 코드, 해석할 수 없는 응답은 `PgResultUnknownException`이다. 자동 재시도는 하지 않는다.
- 허용 목록: `REJECT_CARD_PAYMENT`, `REJECT_CARD_COMPANY`, `REJECT_ACCOUNT_PAYMENT`, `INVALID_REJECT_CARD`, `NOT_FOUND_PAYMENT_SESSION`, `NOT_FOUND_PAYMENT`, `NOT_CANCELABLE_PAYMENT`, `NOT_CANCELABLE_AMOUNT`, `EXCEED_CANCEL_LIMIT`, `UNAUTHORIZED_KEY`
- 대안: 4xx를 모두 거절로 보기. 단순하지만 `PROVIDER_ERROR`, `ALREADY_PROCESSED_PAYMENT`(400)를 실패로 확정해 승인된 결제를 잃을 수 있다.
- 장점: 모르는 응답이 생겨도 승인된 결제를 실패로 확정하지 않는다.
- 한계: 목록에 없는 실제 거절은 결과 불명으로 남아 재고 선점이 유지된다(S6에서 조회로 확정). 연결 자체가 실패한 경우도 결과 불명으로 본다.
