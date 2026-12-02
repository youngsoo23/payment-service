# ADR-0003: 재고 모델 — available/reserved 컬럼, 선점 후 결제

- 상태: 승인 (2026-12-02)
- 배경: 선착순 시나리오에서 초과 판매 방지와 실패 시 복구가 핵심이다.
- 결정: `stock(total, available, reserved)` 컬럼 방식. 주문 시 재고를 선점(available→reserved)하고 결제 성공 시 확정, 실패/만료 시 복구한다. 선점 행은 `stock_reservation`에 `expires_at`과 함께 기록한다.
- 대안:
  - `stock_reservation` 행 합산 방식: 정합성은 좋으나 조회가 느리다.
  - 결제 성공 후 차감: 결제는 됐는데 재고가 없는 상황이 생긴다 (환불 필요).
- 장점: 단순하고 조회가 빠르다. 초과 판매 방지와 복구 시나리오가 명확하다.
- 단점/한계: S1은 read-modify-write라 동시 요청에서 초과 판매가 가능하다. 의도된 것이며 S3에서 재현, S4에서 조건부 UPDATE/락으로 개선하고 비교한다. `available`과 `reserved`의 합이 어긋날 수 있어 정합성 검증 SQL이 필요하다.
