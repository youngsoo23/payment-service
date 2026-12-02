# ADR-0005: PG 클라이언트(RestClient)와 S1 의존성

- 상태: 승인 (2026-12-02)
- 결정: PG 호출은 Spring `RestClient`를 사용하고 connect/read 타임아웃을 명시한다. 의존성으로 RestClient 지원 스타터(Boot 4 구성에 맞게 확인)와 ArchUnit(`testImplementation`)을 추가한다.
- 대안: WebClient(리액티브 스택 불필요), OpenFeign(의존성 추가 대비 이득 적음).
- 장점: 추가 의존성이 거의 없고 동기 모델이 Virtual Threads(S5)와 잘 맞는다.
- 단점: 재시도/서킷브레이커는 직접 붙여야 한다 (S5에서 Resilience4j 검토).
