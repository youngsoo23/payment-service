# ADR-0001: DB로 PostgreSQL 선택

- 상태: 승인
- 배경: 재고 차감, 락, 격리 수준 학습이 핵심이고 동료와 같은 DB로 결과를 비교해야 한다.
- 결정: PostgreSQL 17.
- 대안: MySQL(InnoDB). 국내 실무에서 더 흔하고 gap lock 학습 가치가 있다.
- 장점: `SKIP LOCKED`, 부분 인덱스, 명확한 MVCC/격리 수준 동작.
- 단점: MySQL 실무 경험과 차이. 필요하면 S4에서 MySQL 비교 실험을 추가할 수 있다.
