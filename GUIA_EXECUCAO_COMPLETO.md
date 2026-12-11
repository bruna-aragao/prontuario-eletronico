# Guia Completo de Execução e Funcionalidades — +saúde Prontuário Eletrônico (Web + API + Desktop)

Este guia descreve como executar a versão **Web (React + TypeScript)**, a **API (Spring Boot)** e o cliente **Desktop (Swing)**, tanto em modo rápido de desenvolvimento (`dev`) quanto em stack completa com **Docker Compose + PostgreSQL 16**.

---

## 1. Pré-requisitos

* **Java JDK 17 ou superior** (`java -version`).
* **Node.js 20+ e npm** (`node -v`) — necessário apenas para rodar ou compilar a versão Web fora do Docker.
* **Docker Desktop** *(opcional para desenvolvimento local em memória; obrigatório para stack containerizada `db + api + web` com PostgreSQL 16)*.
* **Maven Wrapper** incluído no repositório (`./mvnw` no macOS/Linux e `mvnw.cmd` no Windows).

---

## 2. Modo Rápido Local (Comandos Curtos e Padrão)

Você pode subir tudo em **1 único terminal** usando os atalhos da raiz do projeto:

* `./iniciar.sh dev` *(ou `make dev`)* — sobe a **API (porta 8080)** e o **Frontend Web (porta 5173)** juntos em um terminal.
* `./iniciar.sh api` *(ou `make api`)* — sobe apenas a **API**.
* `./iniciar.sh web` *(ou `make web`)* — sobe apenas o **Frontend Web**.
* `./iniciar.sh desktop` *(ou `make desktop`)* — sobe o cliente **Desktop Swing**.
* `./iniciar.sh docker` *(ou `make docker`)* — gera `.env` se não existir e sobe **PostgreSQL 16 + API + Web** em `http://localhost:3000`.
* `./iniciar.sh stop` *(ou `make stop`)* — para os containers Docker (necessário antes de rodar `./iniciar.sh dev` para liberar a porta `8080`).

Caso prefira rodar os comandos completos manualmente:

1. **Terminal 1 — Subir a API Spring Boot (perfil `dev`):**
   ```bash
   cd /Users/artur/Downloads/prontuario-eletronico
   ./mvnw -pl api spring-boot:run -Dspring-boot.run.profiles=dev
   ```
   Aguarde a mensagem `Started ProntuarioApplication` na porta `8080`.

2. **Terminal 2 — Subir o Frontend Web (React + Vite):**
   ```bash
   cd /Users/artur/Downloads/prontuario-eletronico/web
   npm install
   npm run dev
   ```
   Acesse no navegador: **`http://localhost:5173`**

3. *(Opcional)* **Terminal 3 — Cliente Desktop:**
   ```bash
   cd /Users/artur/Downloads/prontuario-eletronico
   ./mvnw -pl desktop compile exec:java
   ```

---

## 3. Modo Full-Stack com Docker Compose (PostgreSQL 16 + API + Nginx Web)

O jeito mais simples (cria o `.env` automaticamente se não existir e gera as chaves `CRYPTO_KEY` e `JWT_SECRET`):
```bash
cd /Users/artur/Downloads/prontuario-eletronico
./iniciar.sh docker
```

Se preferir configurar o `.env` manualmente antes:
1. Copie o modelo: `cp .env.example .env`
2. Gere as chaves com `openssl rand -base64 32` para `CRYPTO_KEY` e `JWT_SECRET` e defina `DB_PASSWORD` (nunca versione o `.env`).
3. Suba toda a stack: `docker compose up --build -d` (porta `DB_PORT=5436` padrão para evitar conflito com outro PostgreSQL na `5432`).

Acesse a aplicação Web em **`http://localhost:3000`** (o Nginx faz proxy reverso automático de `/api/*` para o container da API).

> **Sobre alterações no código e o Docker:**
> * No modo **`./iniciar.sh docker`**, o frontend (`Nginx`) e a API (`JAR Spring Boot`) rodam compilados dentro de imagens Docker. Portanto, após alterar qualquer arquivo em `web/` ou `api/`, execute `docker compose up --build -d` para gerar uma nova imagem e publicar a alteração (os dados no volume `pgdata` do PostgreSQL são preservados).
> * Durante o desenvolvimento contínuo com recarregamento instantâneo sem rebuild, pare os containers (`./iniciar.sh stop`) e rode `./iniciar.sh dev` (`http://localhost:5173`).

---

## 4. Contas Iniciais (Perfil `dev` / Primeira Execução)

A senha inicial padrão das contas abaixo é **`senha123`** (configurável por `SENHA_INICIAL` no `.env`):

| Perfil | Login | Descrição |
| :--- | :--- | :--- |
| **Administrador** | `admin` | Acesso total a usuários, reset de senhas, auditoria LGPD, recepção, médico e painel TV |
| **Recepção** | `bruna` | Cadastros SUS completos, importação CSV, acesso do paciente, pré-triagem e agenda |
| **Médico (Cardiologia)** | `arthur` | Prontuário, prescrição com alerta de alergias, exames cifrados, gráficos e sua fila |
| **Médico (Pneumologia)** | `dra.helena` | Consultório e fila isolada para Pneumologia |
| **Médico (Endocrinologia)** | `dr.carlos` | Consultório e fila isolada para Endocrinologia |
| **Paciente** | `felipe` | Portal do Paciente (histórico sem notas médicas, exames, sinais vitais, agendamento) |

### Segurança e Fluxos Implementados
* **Separação de Portais (`Paciente` vs `Funcionário`):** a tela de login possui apenas dois botões de acesso. Caso uma conta de funcionário tente entrar pela aba de paciente (ou um paciente pela aba de funcionário), o sistema bloqueia e orienta qual botão selecionar.
* **Aceite de Termos LGPD no 1º Acesso do Paciente:** ao entrar pela primeira vez no Portal do Paciente, é exibido o Termo de Uso e Privacidade (`POST /me/aceitar-lgpd`), com registro auditável de data e hora (`ACEITE_TERMO_LGPD`).
* **Confirmação e Política de Senha Forte:** ao criar acessos novos, autocadastrar paciente ou alterar senha, o sistema exige confirmação idêntica e mínimo de 8 caracteres com maiúscula, minúscula, número, símbolo e sem repetir o login.
* **Troca obrigatória no 1º acesso:** contas criadas pela Recepção ou Administrador são redirecionadas automaticamente para definição de nova senha pessoal antes de acessar o restante do sistema.
* **Esqueci minha senha:** disponível na tela de login e dentro do modal **Minha Conta** (gera código temporário de 15 minutos validado por e-mail/CPF cadastrado).
* **Dados Completos do Paciente para o Médico:** no consultório, o médico conta com a aba **Dados do Paciente** com identificação SUS, endereço, contatos, filiação e histórico clínico basal, além de busca rápida e resumo dos últimos sinais vitais.
* **Portal do Paciente Padrão Saúde:** cartão digital com botão de ocultar/mostrar dados sensíveis, card de próximo compromisso, filtros por receitas/exames/consultas e gráfico de sinais vitais.
* **Painel TV com Voz (`/painel-chamada`):** mantém o navbar superior visível (com alternância opcional para Modo TV), atualização automática em tempo real, campainha sonora (Web Audio API) e leitura por voz em português (Web Speech API).
* **Documentos Imprimíveis / PDF:** receituários, atestados médicos, relatórios clínicos e relatórios gerenciais via `Imprimir / Salvar PDF`.

---

## 5. Executar Verificações e Testes Automatizados

* **Backend API (55 testes) + Desktop (64 testes):**
  ```bash
  cd /Users/artur/Downloads/prontuario-eletronico
  ./mvnw test
  ```
* **Build de Produção TypeScript + Vite (Frontend Web):**
  ```bash
  cd /Users/artur/Downloads/prontuario-eletronico/web
  npm run build
  ```
