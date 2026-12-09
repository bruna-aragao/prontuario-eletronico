.PHONY: api web dev desktop docker test help

help:
	@echo "Comandos disponiveis:"
	@echo "  make api      - Sobe apenas a API Spring Boot em modo dev (porta 8080)"
	@echo "  make web      - Sobe apenas o Frontend React + Vite (porta 5173)"
	@echo "  make dev      - Sobe API + Web juntos em um unico terminal"
	@echo "  make desktop  - Sobe o cliente Desktop Swing"
	@echo "  make docker   - Sobe Postgres + API + Web com Docker Compose"
	@echo "  make test     - Executa todos os testes (API + Desktop) e build Web"

api:
	./mvnw -pl api spring-boot:run -Dspring-boot.run.profiles=dev

web:
	cd web && (test -d node_modules || npm install) && npm run dev

dev:
	./iniciar.sh dev

desktop:
	./mvnw -pl desktop compile exec:java

docker:
	docker compose up --build -d

test:
	./mvnw test && cd web && npm run build
