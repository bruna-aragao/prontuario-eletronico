.PHONY: api web dev desktop docker stop test help

help:
	@echo "Comandos disponiveis:"
	@echo "  make api      - Sobe apenas a API Spring Boot em modo dev (porta 8080)"
	@echo "  make web      - Sobe apenas o Frontend React + Vite (porta 5173)"
	@echo "  make dev      - Sobe API + Web juntos em um unico terminal"
	@echo "  make desktop  - Sobe o cliente Desktop Swing"
	@echo "  make docker   - Sobe Postgres 16 + API + Web com Docker Compose"
	@echo "  make stop     - Para os containers Docker do projeto"
	@echo "  make test     - Executa todos os testes (API + Desktop) e build Web"

api:
	./iniciar.sh api

web:
	./iniciar.sh web

dev:
	./iniciar.sh dev

desktop:
	./iniciar.sh desktop

docker:
	./iniciar.sh docker

stop:
	./iniciar.sh stop

test:
	./iniciar.sh test
