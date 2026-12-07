# S1-3 결제 승인 / 조회

## 만든 것
- `POST /api/payments/confirm`, `GET /api/payments/{paymentKey}`
- `payment`, `payment_history` 테이블 (V4)
- 승인 성공 시 주문 `PAID`·재고 확정, 거절 시 주문 `FAILED`·재고 복구

## 결정: 이유, 대안, 트레이드오프

| 결정 | 이유 | 대안 | 트레이드오프 |
|---|---|---|---|
| TX1 → PG → TX2 분리 | PG 응답을 기다리는 동안 DB 커넥션을 잡지 않는다 | 하나의 트랜잭션 | 중간에 실패하면 `IN_PROGRESS`가 남는다 |
| `TransactionTemplate` 사용 | 같은 클래스 내 `@Transactional` 호출은 적용되지 않는다 | 트랜잭션용 빈 분리 | 트랜잭션 코드가 서비스에 드러난다 |
| 주문당 결제 1건 (ADR-0007) | 동시 요청의 중복 결제를 막는다 | 멱등키, 행 락 | 같은 주문의 재시도가 불가능하다 |
| 결과 불명은 202 `IN_PROGRESS` | 클라이언트가 실패로 오해해 다시 결제하지 않게 한다 | 5xx | 클라이언트가 조회로 확인해야 한다 |
| PG 응답의 상태·금액·orderId 확인 | 요청과 다른 응답을 성공으로 확정하지 않는다 | 2xx면 성공 | 해당 건은 수동 확인이 필요하다 |
| 재고 확정/복구는 order가 호출 | 선점을 시작한 모듈이 상품과 수량을 안다 | payment가 inventory 직접 호출 | 주문 전이와 재고 처리가 묶인다 |

## 장애 시 동작
| 상황 | 결과 |
|---|---|
| PG 거절 | 결제·주문 `FAILED`, 재고 복구, 422 |
| PG 타임아웃, 5xx, 모르는 응답 | `IN_PROGRESS`, 선점 유지, 202 |
| PG 승인 후 TX2 실패 또는 앱 종료 | PG는 승인, DB는 `IN_PROGRESS`. 이력도 없다 |
| 거절 후 TX2 실패 | `IN_PROGRESS`, 선점 유지 |
| 같은 주문 또는 paymentKey 재요청 | 409, PG 호출 없음 |

## 알려진 한계
- `IN_PROGRESS` 건은 복구되지 않는다 (S6).
- 선점 만료 시각을 검사하지 않는다 (S2).
- 재고 갱신은 락이 없다. 동시 승인/거절에서도 갱신이 유실될 수 있다 (S4).
- 거절 코드에는 `UNAUTHORIZED_KEY`, `NOT_FOUND_PAYMENT_SESSION`이 포함된다. 키 설정이 잘못되거나 잘못된 paymentKey가 오면 주문이 `FAILED`로 확정된다.
- 실제 토스 API 승인은 아직 확인하지 않았다.
