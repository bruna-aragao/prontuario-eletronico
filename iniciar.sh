#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")"

MODO="${1:-help}"

case "$MODO" in
  api)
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
    exec docker compose up --build -d
    ;;
  test)
    ./mvnw test
    cd web && npm run build
    ;;
  *)
    echo "Uso: ./iniciar.sh {api|web|dev|desktop|docker|test}"
    echo "  api     -> Inicia a API Spring Boot em modo dev (porta 8080)"
    echo "  web     -> Inicia o Frontend Web React em modo dev (porta 5173)"
    echo "  dev     -> Inicia API + Frontend Web juntos em um unico terminal"
    echo "  desktop -> Inicia o cliente Desktop Java Swing"
    echo "  docker  -> Sobe a stack completa (Postgres + API + Web) via Docker"
    echo "  test    -> Executa os testes Maven e o build de producao Web"
    exit 0
    ;;
esac
