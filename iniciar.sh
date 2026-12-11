#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")"

MODO="${1:-help}"

verificar_porta_8080() {
  if command -v lsof >/dev/null 2>&1 && lsof -i :8080 -sTCP:LISTEN >/dev/null 2>&1; then
    echo "ERRO: A porta 8080 ja esta em uso (provavelmente pelos containers Docker em http://localhost:3000)."
    echo "Execute './iniciar.sh stop' antes de rodar em modo local, ou acesse direto http://localhost:3000."
    exit 1
  fi
}

case "$MODO" in
  api)
    verificar_porta_8080
    exec ./mvnw -pl api spring-boot:run -Dspring-boot.run.profiles=dev
    ;;
  web)
    cd web
    if [ ! -d node_modules ]; then
      npm install
    fi
    exec npm run dev
    ;;
  dev)
    verificar_porta_8080
    echo "Iniciando API (8080) e Web (5173)... Pressione Ctrl+C para encerrar ambos."
    ./mvnw -pl api spring-boot:run -Dspring-boot.run.profiles=dev &
    API_PID=$!
    trap 'echo "Encerrando servicos..."; kill "$API_PID" 2>/dev/null || true' EXIT INT TERM
    cd web
    if [ ! -d node_modules ]; then
      npm install
    fi
    npm run dev
    ;;
  desktop)
    exec ./mvnw -pl desktop compile exec:java
    ;;
  docker)
    if [ ! -f .env ]; then
      echo "Criando .env a partir de .env.example com chaves geradas automaticamente..."
      cp .env.example .env
      if command -v openssl >/dev/null 2>&1; then
        CHAVE_CRYPTO=$(openssl rand -base64 32)
        CHAVE_JWT=$(openssl rand -base64 32)
        python3 -c '
import pathlib, sys
p = pathlib.Path(".env")
txt = p.read_text()
txt = txt.replace("CRYPTO_KEY=gere-com-openssl-rand-base64-32", f"CRYPTO_KEY={sys.argv[1]}")
txt = txt.replace("JWT_SECRET=gere-com-openssl-rand-base64-32", f"JWT_SECRET={sys.argv[2]}")
p.write_text(txt)
' "$CHAVE_CRYPTO" "$CHAVE_JWT"
      fi
    fi
    exec docker compose up --build -d
    ;;
  stop)
    exec docker compose down
    ;;
  test)
    ./mvnw test
    cd web && npm run build
    ;;
  *)
    echo "Uso: ./iniciar.sh {api|web|dev|desktop|docker|stop|test}"
    echo "  api     -> Inicia a API Spring Boot em modo dev (porta 8080)"
    echo "  web     -> Inicia o Frontend Web React em modo dev (porta 5173)"
    echo "  dev     -> Inicia API + Frontend Web juntos em um unico terminal"
    echo "  desktop -> Inicia o cliente Desktop Java Swing"
    echo "  docker  -> Sobe a stack completa (Postgres 16 + API + Web) via Docker"
    echo "  stop    -> Para e remove os containers Docker do projeto"
    echo "  test    -> Executa os testes Maven e o build de producao Web"
    exit 0
    ;;
esac
