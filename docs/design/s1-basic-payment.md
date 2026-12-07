# S1 기본 결제 설계

- 상태: **승인** (2026-12-02)
- 관련 ADR: [0003 재고 모델](../adr/0003-stock-model.md), [0004 PG 타임아웃 처리](../adr/0004-pg-timeout-handling-s1.md), [0005 PG 클라이언트와 의존성](../adr/0005-pg-client-and-dependencies.md), [0006 PG 결과 분류](../adr/0006-pg-result-classification.md), [0007 주문당 결제 1건](../adr/0007-one-payment-per-order.md)
- 원칙: S1은 정상 흐름이 동작하는 **단순한 버전**이다. 락과 캐시는 넣지 않는다. 의도적으로 순진하게 만들어 S3에서 병목과 정합성 문제를 실측으로 드러낸다.

## 1. 범위

| 포함 | 제외 (이후 단계) |
|---|---|
| 상품/재고 조회, 주문 생성(재고 선점), 결제 승인, 결제 조회, 전체/부분 취소 | 멱등키, 동시성 제어 (S2, S4) |
| 토스 테스트 키 연동, Mock PG 구현체 | Webhook, IN_PROGRESS 건 복구 (S6) |
| 최소 상태 전이 검증, 결제 이력 기록 | Outbox, Redis, Resilience4j |
| 재고 선점 만료 시각 컬럼 | 선점 TTL 만료 잡 (S2), 대사 |

## 2. 토스 연동 방식

```
브라우저(토스 SDK) → 결제창 → 성공 리다이렉트(paymentKey, orderId, amount)
→ 우리 서버가 POST /v1/payments/confirm 호출 → 승인 완료
```

- 서버가 호출하는 API: `confirm`(승인), `GET /v1/payments/{paymentKey}`(조회), `POST /v1/payments/{paymentKey}/cancel`(취소). 인증은 Basic(`시크릿키:`).
- 요청의 `amount`는 반드시 DB 주문 금액과 비교한다. 클라이언트 금액을 신뢰하지 않는다.
- 프론트엔드는 범위 밖. `paymentKey`는 토스 문서의 테스트 도구로 발급해 수동 스모크 1회에 사용한다. 수동 테스트용 HTML은 만들지 않는다.
- `PgClient`(confirm/get/cancel) 구현체는 `TossPgClient`, `MockPgClient`이며 프로필로 전환한다. CI는 Mock만 사용한다.
- 명세 확인(2026-12-04, https://docs.tosspayments.com/reference): 위 세 경로와 Basic 인증이 문서와 일치한다. 승인은 인증 후 10분 안에 호출해야 하며, orderId는 6~64자(영숫자 `- _ =`), paymentKey와 cancelReason은 최대 200자다.
- 문서에서 확인하지 못한 것: base URL(`https://api.tosspayments.com`으로 가정, 실제 호출로 미확인), 권장 read 타임아웃, 결과 불명 에러 코드 구분.
- PG 결과 분류는 [ADR-0006](../adr/0006-pg-result-classification.md)을 따른다.

## 3. 도메인 모델

금액은 `long`(KRW 정수).

```
Order:   CREATED → PAID → (CANCELED | PARTIAL_CANCELED)
                  ↘ FAILED / EXPIRED
Payment: READY → IN_PROGRESS → DONE → (PARTIAL_CANCELED | CANCELED)
                           ↘ FAILED
```
- 전이는 도메인 객체 메서드 안에서만 허용하고, 허용되지 않은 전이는 예외로 막는다.
- `UNKNOWN` 상태는 S2에서 추가, 복구는 S6.

모든 테이블은 감사 컬럼 `created_at`, `creator`, `updated_at`, `updator`를 가진다.

| 테이블 | 주요 컬럼 |
|---|---|
| `product` | id, name, price |
| `stock` | product_id(PK), total, available, reserved |
| `orders` | id, order_no(unique, PG orderId), product_id, quantity, amount, status, created_at |
| `stock_reservation` | id, order_id, quantity, status(RESERVED/CONFIRMED/RELEASED), expires_at |
| `payment` | id, order_id(unique), payment_key(unique), amount, canceled_amount, status, method, approved_at |
| `payment_history` | id, payment_id, type(CONFIRM/CANCEL), amount, from_status, to_status, pg_response(jsonb), created_at |

재고는 `stock.available`을 읽고 수정하는 방식(read-modify-write)이다. 초과 판매 가능성은 알려진 한계이며 S3에서 재현하고 S4에서 개선한다 (ADR-0003).

## 4. API

| Method | Path | 설명 |
|---|---|---|
| GET | `/api/products/{id}` | 상품과 잔여 재고 |
| POST | `/api/orders` | 주문 생성 + 재고 선점. `{productId, quantity}` → `{orderNo, amount}` |
| POST | `/api/payments/confirm` | 승인. `{paymentKey, orderNo, amount}` |
| GET | `/api/payments/{paymentKey}` | 결제 조회 (우리 DB 기준) |
| POST | `/api/payments/{paymentKey}/cancel` | 취소. `{cancelReason, cancelAmount?}` (생략 시 전체 취소) |

에러는 `{code, message}`로 통일(`@RestControllerAdvice`). 인증/사용자 개념은 범위 밖.

## 5. 승인 흐름

```
1. [TX1] 주문 조회, 금액 검증, Payment IN_PROGRESS 저장 → 커밋
2. PG confirm 호출 (TX 밖)
3. [TX2] 성공: Payment DONE, Order PAID, 재고 CONFIRMED, 이력 기록
        실패(PG 거절): Payment FAILED, Order FAILED, 재고 복구, 이력 기록
        결과 불명: IN_PROGRESS 유지 + 로그, 202 응답 (ADR-0004)
```
PG 호출 중에 DB 커넥션을 쥐지 않기 위해 TX를 둘로 나눈다. 이후 S5 커넥션 풀 개선 비교의 전제가 된다.

**알려진 한계 (S1)**: 타임아웃으로 IN_PROGRESS에 남은 건과 만료되지 않는 재고 선점은 복구되지 않는다. 동시 요청 시 재고 초과 판매가 가능하다.

## 6. 패키지 구조

```
com.study.payment
├── order/      api, application, domain, infra
├── inventory/
├── payment/
├── pg/         PgClient, toss/TossPgClient, mock/MockPgClient, dto
└── common/     error, config
```
모듈 간 호출은 application 계층 인터페이스로만 한다. 경계는 ArchUnit 테스트로 강제한다.

## 7. 테스트 계획

| 종류 | 대상 |
|---|---|
| 단위 | 상태 전이, 부분 취소 금액 검증(취소 합계 ≤ 승인 금액), 금액 불일치 거부 |
| 통합 (Testcontainers) | 주문 → 승인 → 조회 → 취소 전체 흐름, 이력 기록, 재고 확정/복구 |
| PG 연동 | `MockPgClient`로 성공/거절/타임아웃. 토스 테스트 키 호출은 수동 스모크 1회 |
| 구조 | ArchUnit 모듈 경계 |
| 동시성 | `@Disabled` 테스트로 초과 판매 재현 코드만 준비 (S3, S4에서 활성화) |

## 8. 작업 단위 (PR)

| PR | 내용 |
|---|---|
| S1-1 | inventory/order: 스키마, 상품 조회, 주문 생성, 재고 선점, ArchUnit |
| S1-2 | pg adapter: PgClient, Mock/Toss 구현체, 타임아웃 설정, 토스 명세 확인 |
| S1-3 | payment confirm/조회: 승인 흐름, 상태 머신, 이력 |
| S1-4 | cancel: 전체/부분 취소, 금액 검증, 재고 반영 |

각 PR은 `./scripts/check.sh` 통과 후, 개발자 승인을 받아 커밋/PR한다.

## 9. 완료 기준

- 주문 → 승인 → 조회 → 전체/부분 취소가 Mock PG 통합 테스트로 통과한다.
- 토스 테스트 환경 수동 스모크 1회 성공을 `docs/learning/`에 기록한다.
- 알려진 한계가 문서화되어 있다.
- `docs/learning/s1-*.md`에 설계 이유, 대안, 트레이드오프, 장애 시 동작을 정리한다.
