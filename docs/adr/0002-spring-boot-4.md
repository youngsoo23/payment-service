# ADR-0002: Spring Boot 4.0.x 사용

- 상태: 승인
- 배경: 초안은 3.x였으나 Spring Initializr(2026-12-02 확인)가 4.x만 제공한다.
- 결정: 4.0.10(안정 릴리스). 최신 4.2.0이 아닌 이유는 문서/라이브러리 호환(예: Resilience4j)을 보수적으로 보기 위함.
- 영향: S5에서 Resilience4j 도입 시 Boot 4 호환성을 먼저 확인한다.
