# S1-1 재고와 주문

## 만든 것
- `GET /api/products/{id}`, `POST /api/orders`
- 주문 생성 흐름: 상품 가격 조회 → 주문 저장(CREATED) → 재고 선점(available→reserved) + 선점 행 기록

## 결정: 이유, 대안, 트레이드오프

| 결정 | 이유 | 대안 | 트레이드오프 |
|---|---|---|---|
| 주문 저장과 재고 선점을 한 트랜잭션으로 | 재고 부족이면 주문도 남지 않는다 | 모듈별 트랜잭션 + 보상 | 단순하지만 모듈이 트랜잭션을 공유한다. 서비스를 분리하면 보상 트랜잭션이 필요하다 |
| 다른 모듈은 `InventoryApi`만 사용 | 내부 구조를 바꿔도 `order`가 영향받지 않는다 | repository 직접 접근 | 조회 record와 인터페이스가 늘어난다. ArchUnit으로 강제한다 |
| 모듈 경계를 넘는 FK 없음 | DB에서 모듈이 결합되지 않는다 | FK 추가 | 참조 무결성은 애플리케이션 책임이다 |
| JPA 엔티티를 도메인 객체로 사용 | 매핑 계층이 필요 없다 | 도메인 모델 분리 | 도메인이 JPA에 의존한다 |
| 감사 컬럼은 `BaseEntity` + JPA Auditing | 모든 테이블에 같은 방식으로 자동 기록한다 | DB 트리거, 서비스에서 직접 설정 | 네이티브·벌크 UPDATE(S4의 조건부 UPDATE 등)는 `updated_at`, `updator`를 직접 갱신해야 한다. 인증이 없어 작성자는 `SYSTEM`이다 |
| 락 없는 read-modify-write | S3에서 문제를 실측하고 S4에서 비교한다 (ADR-0003) | 조건부 UPDATE, 비관적/낙관적 락 | 초과 판매가 발생한다 |
| `total`은 최초 수량으로 고정 | 선점 행과 대조해 정합성을 검증할 수 있다 | 확정 시 `total` 차감 | 판매 수량은 선점 행에서 계산해야 한다 |

## 장애 시 동작
| 상황 | 결과 |
|---|---|
| 재고 부족 | 409 `OUT_OF_STOCK`, 주문까지 롤백 |
| 커밋 전 앱 종료 또는 DB 연결 끊김 | 트랜잭션이 롤백되어 주문과 선점이 남지 않는다 |
| 커밋 후 응답 유실 | 주문과 선점은 남는다. 클라이언트가 재시도하면 주문이 하나 더 생긴다 |

## 알려진 한계
- **초과 판매**: 동시 요청이 같은 재고 값을 읽고 서로의 갱신을 덮어쓴다. `OversellReproductionTest`(`@Disabled`)를 임시로 활성화해 성공 주문 수가 재고를 넘는 것을 확인했다. 정량 측정은 S3에서 한다.
- `stock`의 CHECK 제약(`>= 0`)은 이 갱신 유실을 막지 못한다. 덮어쓴 값도 0 이상이다.
- 만료된 선점은 해제되지 않는다 (만료 잡은 S2).
- 중복 주문을 막지 않는다 (멱등키는 S2).

## 정합성 검증 SQL
S1-1에는 확정(CONFIRMED)과 해제 흐름이 없다. 아래 식은 이후 단계에서도 그대로 쓸 수 있도록 해제된 선점을 제외한다.

```sql
SELECT s.product_id, s.total, s.available, s.reserved,
       coalesce(sum(r.quantity) FILTER (WHERE r.status = 'RESERVED'), 0)  AS reserved_rows,
       coalesce(sum(r.quantity) FILTER (WHERE r.status = 'CONFIRMED'), 0) AS confirmed_rows
FROM stock s
LEFT JOIN orders o ON o.product_id = s.product_id
LEFT JOIN stock_reservation r ON r.order_id = o.id
GROUP BY s.product_id
HAVING s.reserved <> coalesce(sum(r.quantity) FILTER (WHERE r.status = 'RESERVED'), 0)
    OR s.total <> s.available + s.reserved
                  + coalesce(sum(r.quantity) FILTER (WHERE r.status = 'CONFIRMED'), 0);
```
결과가 0행이면 정합하다. 여러 모듈의 테이블을 조인하므로 운영 점검용이며 애플리케이션 코드에서는 쓰지 않는다.

## 확인
- `./scripts/check.sh`
- 로컬 PostgreSQL + `bootRun`에서 상품 조회 → 주문 → 잔여 재고 감소, 재고 초과 주문 409 확인
