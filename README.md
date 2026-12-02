# payment-service

토스페이먼츠 연동 결제 서비스 학습 프로젝트 (정합성 + 대용량 트래픽 처리).

## 시작하기
```bash
cp .env.example .env                              # 필요 시 값 수정 (git 제외)
docker compose -f infra/docker-compose.yml up -d  # PostgreSQL
./gradlew bootRun
./scripts/check.sh                                # 빌드 + 테스트 (Docker 필요)
```

규칙은 [AGENTS.md](AGENTS.md), 로드맵은 [docs/design/roadmap.md](docs/design/roadmap.md), 결정 기록은 [docs/adr](docs/adr).
