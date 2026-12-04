# S1-2 PG 어댑터

## 만든 것
- `PgClient`(confirm/get/cancel)와 구현체 두 개: `TossPgClient`(`toss` 프로필), `MockPgClient`(기본)

## 결정: 이유, 대안, 트레이드오프

| 결정 | 이유 | 대안 | 트레이드오프 |
|---|---|---|---|
| 거절과 결과 불명을 예외 타입으로 분리 | 호출자가 실패 확정과 보류를 혼동하지 않는다 | 결과 객체(sealed type) 반환 | 예외를 잡지 않아도 컴파일된다. S1-3에서 둘 다 처리해야 한다 |
| 거절은 허용 목록만 (ADR-0006) | 승인된 결제를 잃지 않는다 | 4xx 전부 거절 | 일부 실제 거절이 보류 상태로 남는다 |
| 자동 재시도 없음 | 멱등키 없이 재시도하면 중복 처리 위험이 있다 | 재시도 + `Idempotency-Key` | 일시 오류도 그대로 드러난다 (S2, S5) |
| `RestClient` + JDK HttpClient (ADR-0005) | 타임아웃을 명시할 수 있고 추가 라이브러리가 없다 | Apache HttpClient | 커넥션 풀을 세밀하게 조정하기 어렵다 |
| connect 3s, read 10s | 측정 근거가 없는 초기값이다 | 더 짧게/길게 | 짧으면 결과 불명이 늘고, 길면 요청 스레드를 오래 잡는다 (S5에서 재검토) |
| 테스트 키가 아니면 기동 실패 | 실결제를 막는다 | 문서로만 안내 | 운영 키를 쓰려면 코드를 바꿔야 한다 |
| 기본 구현체는 Mock | 키 없이 로컬과 CI가 동작한다 | 프로필 필수 지정 | `toss` 프로필을 빠뜨리면 가짜 결제가 된다. 기동 로그로 경고한다 |

## 장애 시 동작
| 상황 | 결과 |
|---|---|
| PG 응답 지연이 read 타임아웃 초과 | `PgResultUnknownException`. PG에서는 처리됐을 수 있다 |
| 연결 실패, 5xx, 깨진 응답, 모르는 코드·상태 | `PgResultUnknownException` |
| 허용 목록의 거절 코드 | `PgRejectedException` |
| `toss` 프로필인데 키가 없거나 테스트 키가 아님 | 기동 실패 |

## Mock 시나리오 (승인 호출의 paymentKey 접두사)
| 접두사 | 동작 |
|---|---|
| `mock-reject-` | 거절 |
| `mock-timeout-` | 결과 불명, PG에 미반영 |
| `mock-timeout-approved-` | 결과 불명, 조회하면 `DONE` |
| 그 외 | 성공 |

## 알려진 한계
- Mock은 메모리에만 저장한다. 취소 호출의 타임아웃 시나리오는 없다.
- 실제 토스 API 호출은 아직 확인하지 않았다 (base URL 포함). 테스트는 로컬 가짜 서버를 대상으로 한다.
- 테스트 환경의 에러 재현 헤더는 문서에서 확인하지 못했다.

## 로컬에서 `toss` 프로필 실행
```bash
export TOSS_SECRET_KEY=...   # 테스트 시크릿 키. 커밋 금지
SPRING_PROFILES_ACTIVE=toss ./gradlew bootRun
```
