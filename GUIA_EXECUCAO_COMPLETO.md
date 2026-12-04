# Guia Completo de Execução e Solução de Problemas — Prontuário Eletrônico

Este guia explica passo a passo como rodar o sistema em modo rápido (`dev`) ou persistente com **Docker + PostgreSQL**, quais portas utiliza e como resolver situações comuns.

---

## 1. Pré-requisitos

* **Java JDK 17 ou superior** instalado (`java -version`).
* **Docker Desktop** *(opcional: necessário apenas quando quiser persistência em PostgreSQL 16; no perfil `dev` o sistema roda direto em memória sem Docker)*.
* **Maven Wrapper:** já vem pronto na pasta do projeto (`./mvnw` no Mac/Linux e `mvnw.cmd` no Windows).

---

## 2. Modo Rápido (Para Apresentação e Testes Locais)

1. **Terminal 1 — Iniciar a API (Servidor):**
   ```bash
   cd /Users/artur/Downloads/prontuario-eletronico
   ./mvnw -pl api spring-boot:run -Dspring-boot.run.profiles=dev
   ```
   Aguarde aparecer `Started ProntuarioApplication` na porta `8080`.

2. **Terminal 2 — Iniciar o Cliente Desktop:**
   ```bash
   cd /Users/artur/Downloads/prontuario-eletronico
   ./mvnw -pl desktop compile exec:java
   ```

> ⚠️ **Importante após atualizações:** Sempre que o código da API for atualizado, **feche o terminal antigo da API (`Ctrl + C`) e inicie novamente**. Se uma instância antiga continuar rodando na porta `8080`, novas rotas (como `PUT /me`) retornarão erro `405`.

---

## 3. Modo Persistente (Docker + PostgreSQL 16)

1. **Subir o banco de dados PostgreSQL:**
   ```bash
   cd /Users/artur/Downloads/prontuario-eletronico
   cp .env.example .env    # edite DB_PASSWORD e CRYPTO_KEY no .env
   docker compose up -d
   ```
   Verifique se o container ficou saudável (`healthy`) com `docker compose ps`.
   > 💡 **Se a porta `5432` já estiver ocupada** por outro container no seu computador, defina `DB_PORT=5434` no `.env` (ou rode `DB_PORT=5434 docker compose up -d` e passe `DB_PORT=5434` ao iniciar a API).

2. **Gerar a Chave AES-256 (`CRYPTO_KEY`) uma única vez:**
   ```bash
   openssl rand -base64 32
   ```

3. **Ligar a API conectada ao PostgreSQL:**
   - **Mac / Linux / Git Bash:**
     ```bash
     export CRYPTO_KEY="SUA_CHAVE_GERADA"
     ./mvnw -pl api spring-boot:run
     ```
   - **Windows PowerShell:**
     ```powershell
     $env:CRYPTO_KEY="SUA_CHAVE_GERADA"
     .\mvnw.cmd -pl api spring-boot:run
     ```

4. **Ligar o Desktop em outro terminal:**
   ```bash
   ./mvnw -pl desktop compile exec:java
   ```

---

## 4. Contas de Acesso e Autocadastro

- **Senha padrão das contas iniciais:** `senha123`
- **`bruna` (Recepção):** cadastra pacientes, importa CSV de pacientes, cria acesso e gerencia agenda.
- **`arthur` (Médico):** prontuário completo com notas decifradas, alergias/comorbidades, exames com PDF/PNG/JPG, receitas, sinais vitais + PA + peso/altura/IMC, importação de leituras CSV e painel de alertas.
- **`felipe` (Paciente):** vê seu histórico completo (exames, atendimentos e receitas sem notas médicas), sinais vitais, agenda e edita seu perfil.
- **Autocadastro:** na tela inicial do Desktop, selecione **Sou Paciente** e clique em **"Primeiro acesso? Criar conta de paciente"**. Contas de colaboradores são criadas apenas pela TI.

---

## 5. Executar Todos os Testes Automatizados

```bash
cd /Users/artur/Downloads/prontuario-eletronico
./mvnw test
```
