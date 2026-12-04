# Payment Service — 에이전트 공통 규칙 (원본)

Claude Code와 Codex가 공통으로 따르는 규칙. 규칙 변경은 이 파일에서만 한다 (CLAUDE.md는 이 파일을 import).

## 프로젝트
토스페이먼츠 연동 결제 서비스 학습 프로젝트. 선착순 한정 상품(재고 1,000, 10,000원) 시나리오로
정합성과 대용량 트래픽 처리를 단계적으로 학습한다. 로드맵: S0~S10 (docs/design/roadmap.md).

## 스택
Java 21, Spring Boot 4.0.x, Spring Data JPA, PostgreSQL 17, Flyway, Gradle, JUnit 5, Testcontainers.
모듈러 모놀리스: `order`, `inventory`, `payment`, `outbox`, `common`, `pg` 패키지. 모듈 간 다른 모듈의 테이블 직접 접근 금지.

## 명령어
- 전체 검증: `./scripts/check.sh` (빌드 + 테스트; Docker 필요)
- 로컬 인프라: `docker compose -f infra/docker-compose.yml up -d`
- 실행: `./gradlew bootRun`

## 테이블 규칙
- 모든 테이블은 `created_at`, `creator`, `updated_at`, `updator` 컬럼을 가진다. 엔티티는 `common.persistence.BaseEntity`를 상속한다.

## 작업 원칙
- 승인 없이 구현을 시작하지 않는다. 설계/계획 → 개발자 승인 → 구현.
- 아키텍처 변경, 기술 도입(Redis, Kafka 등), 의존성 추가, 스키마 변경은 이유와 대안을 먼저 제시하고 승인받는다.
- 커밋, push, PR 생성은 개발자 승인 후에만 한다.
- 요구사항과 무관한 변경, 과도한 추상화를 하지 않는다.
- 테스트(`./scripts/check.sh`)가 통과하지 않으면 완료 처리하지 않는다.
- 주요 기술 결정은 `docs/adr/`에 ADR로 기록한다.
- 구현한 코드는 왜/대안/트레이드오프/장애 시 동작을 설명한다.

## 보안
- 실결제 금지. 토스 테스트 키만 사용. 키는 환경변수(`.env`, git 제외)로만 주입한다.
- 부하 테스트는 자체 앱과 모의 PG(WireMock)만 대상. 실제 토스 API로 대량 요청 금지.

## 성능 문서 규칙
- 실제로 측정하지 않은 수치를 쓰지 않는다. 숫자는 `perf/results/`의 실측 파일에서만 인용하고, 없으면 "미측정"으로 표기한다.
- 개선 전후 비교는 동일 조건(리소스 제한, 시나리오, 데이터)에서만 한다. 실행마다 git SHA와 설정을 함께 기록한다.

## 결제 도메인 불변 규칙
- PG 호출 중에는 DB 트랜잭션을 열어두지 않는다.
- PG 타임아웃은 실패가 아니라 `UNKNOWN`이며, 재승인이 아니라 PG 조회로 확정한다.
- 재고 초과 판매 0건, 중복 결제 0건, 승인된 결제의 유실 0건.
