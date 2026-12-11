# Arquitetura, Estrutura de Arquivos, Classes e POO — +saúde Prontuário Eletrônico

Este documento explica como o sistema está organizado entre as branches **`main`** e **`versao-web`**, detalha toda a arquitetura em camadas, cataloga os diretórios e classes principais (`api/`, `web/` e `desktop/`), demonstra como **Programação Orientada a Objetos (POO)** é aplicada no código real e traz o guia rápido de execução.

---

## 1. Organização das Branches Git

| Branch | O que contém | Cliente principal | Persistência |
| :--- | :--- | :--- | :--- |
| **`main`** | Aplicação original consolidada (API Spring Boot + Cliente Desktop Swing embutido no mesmo repositório) | `desktop/` (Java Swing) | H2 em memória (`dev`) ou PostgreSQL 16 (Docker) |
| **`versao-web`** | Tudo da `main` preservado + **Frontend Web React/TypeScript**, **JWT + troca obrigatória no 1º acesso**, **esqueci senha**, **perfil ADMIN**, **cadastro SUS completo**, **pré-triagem Manchester + Painel TV com voz**, **notificações**, **auditoria LGPD** e **Docker Full-Stack** | `web/` (React + Vite + Nginx) e `desktop/` | H2 em memória (`dev`) ou PostgreSQL 16 (Docker Full-Stack) |

> Para alternar entre as duas versões localmente:
> - `git checkout versao-web` -> usa a versão Web completa (+ API e Desktop).
> - `git checkout main` -> usa a aplicação original (API + Desktop).

---

## 2. Visão Geral da Arquitetura

O sistema segue uma arquitetura cliente-servidor **stateless** em camadas, separando **apresentação** (`web/` e `desktop/`), **borda/segurança**, **regras de negócio**, **persistência** e **infraestrutura**:

```mermaid
flowchart LR
    U1["Navegador (React + TypeScript)"] -->|"HTTP /api/*"| NX["Nginx (web/nginx.conf)"]
    U2["Cliente Desktop (Java Swing)"] -->|"HTTP Basic"| API
    NX -->|"Proxy reverso -> http://api:8080"| API

    subgraph API["Backend Spring Boot 3 (api/)"]
        F["Filtros: RateLimitFilter -> JwtAuthFilter -> BasicAuth -> TrocaSenhaFilter"]
        C["Controllers REST (@RestController)"]
        S["Services (@Service) + RegrasAlerta + CryptoService"]
        R["Repositories (Spring Data JPA)"]
        F --> C --> S --> R
    end

    R -->|"Perfil dev (em memoria)"| H2["Banco H2"]
    R -->|"Docker / Producao"| PG["PostgreSQL 16 (pgdata)"]
```

### Fluxo de uma requisição na prática
1. **Cliente (`web/` ou `desktop/`):** o `web/src/services/api.ts` envia `Authorization: Bearer <JWT>` para `/api/...`; no `desktop/`, o `ApiClient.java` envia HTTP Basic diretamente para `http://localhost:8080`.
2. **Filtros de Segurança (`config/`):**
   * `RateLimitFilter` limita tentativas por IP (lendo `X-Real-IP` / `X-Forwarded-For`).
   * `JwtAuthFilter` valida o token HS256 (`JwtService`) e popula o `SecurityContextHolder`.
   * `BasicAuthenticationFilter` autentica requisições HTTP Basic (usadas pelo Desktop e testes).
   * `TrocaSenhaFilter` bloqueia com HTTP `403` qualquer rota operacional (exceto `GET /me`, `PUT /me/senha`, `/auth/**` e `/error`) enquanto `precisaTrocarSenha == true`.
   * `SecurityConfig` valida o perfil (`ROLE_ADMIN`, `ROLE_RECEPCAO`, `ROLE_MEDICO`, `ROLE_PACIENTE`).
3. **Controller (`controller/`):** valida entrada com Bean Validation (`@Valid`) e delega para os serviços.
4. **Service (`service/`):** aplica regras de domínio, cifra/decifra notas e anexos (`CryptoService` AES-256-GCM), gera alertas (`List<RegraAlerta>`), registra auditoria (`AuditoriaService` com `Propagation.REQUIRES_NEW`) e dispara notificações (`NotificacaoService`).
5. **Repository (`repository/`):** executa queries JPA/Hibernate (incluindo `join fetch` para evitar consultas N+1).

---

## 3. Estrutura de Diretórios e Arquivos

```text
prontuario-eletronico/
├── pom.xml                       # POM agregador Maven (junta módulos api + desktop)
├── compose.yaml                  # Stack Docker completa: db (Postgres 16) + api + web (Nginx)
├── .env.example                  # Modelo de variáveis de ambiente (DB_PASSWORD, CRYPTO_KEY, JWT_SECRET)
├── .gitignore                    # Ignora .env, chaves, target/, node_modules/, dist/, *.tsbuildinfo
├── Makefile                      # Atalhos: make api | web | dev | desktop | docker | test
├── iniciar.sh                    # Script único: ./iniciar.sh {api|web|dev|desktop|docker|test}
├── GUIA_EXECUCAO_COMPLETO.md     # Passo a passo operacional e contas de acesso
├── ARQUITETURA_E_POO_SISTEMA.md  # Este documento técnico
├── dados/                        # GeradorDados.java e CSVs de exemplo (válidos e com erros)
├── docs/                         # Documentação acadêmica (OpenAPI, contrato REST, matriz PEA)
│
├── api/                          # Módulo Backend (Java 17 + Spring Boot 3)
│   ├── Dockerfile                # Multi-stage build (Maven -> Temurin 17 JRE Alpine não-root)
│   ├── pom.xml
│   └── src/
│       ├── main/resources/
│       │   ├── application.yml       # Config padrão (PostgreSQL via env + CORS + JWT + Crypto)
│       │   ├── application-dev.yml   # Perfil dev (H2 em memória + CRYPTO_KEY dev + código dev)
│       │   └── application-test.yml  # Perfil test (H2 isolado para testes)
│       ├── main/java/com/health/prontuario/
│       │   ├── ProntuarioApplication.java
│       │   ├── config/           # Segurança, JWT, RateLimit, TrocaSenha, Seeds iniciais
│       │   ├── controller/       # 11 controllers REST
│       │   ├── dto/              # 27 records imutáveis de entrada/saída
│       │   ├── exception/        # Tratamento global de exceções amigáveis (HTTP 400/401/403/404/405)
│       │   ├── files/            # ValidadorAnexo (Magic bytes PDF/PNG/JPG + limite de tamanho)
│       │   ├── integration/      # Interface FonteLeituras e adaptador MonitorSimulado
│       │   ├── model/            # Entidades JPA e Enums de domínio
│       │   ├── regra/            # Motor de regras clínicas (Strategy via RegraAlerta)
│       │   ├── repository/       # 11 interfaces Spring Data JPA
│       │   └── service/          # Regras de negócio, criptografia AES-GCM, auditoria, notificações
│       └── test/java/com/health/prontuario/  # 11 suítes de teste (53 testes)
│
├── web/                          # Módulo Frontend Web (branch versao-web)
│   ├── Dockerfile                # Multi-stage (Node 22 build -> Nginx 1.27 Alpine)
│   ├── nginx.conf                # Proxy reverso /api/ -> api:8080, SPA fallback e headers de segurança
│   ├── package.json              # React 18, TypeScript, Vite, TailwindCSS, React Router, Lucide
│   ├── vite.config.ts            # Dev server na porta 5173 com proxy /api -> localhost:8080
│   └── src/
│       ├── types/index.ts        # Interfaces TypeScript espelhando os DTOs da API
│       ├── services/api.ts       # Cliente HTTP Fetch com JWT Bearer, FormData e ViaCEP
│       ├── contexts/AuthContext.tsx
│       ├── utils/                # formatters.ts e alergias.ts (detecção de reação cruzada)
│       └── components/           # Atomic Design: atoms/ -> molecules/ -> organisms/ -> templates/ -> pages/
│
└── desktop/                      # Módulo Cliente Desktop (Java Swing)
    └── src/main/java/com/health/prontuario/
        ├── DesktopApp.java       # Ponto de entrada Swing
        ├── client/               # ApiClient HTTP, DTOs e UsuarioLogado
        ├── files/                # Csv, Importadores, Exportadores (CSV/PDF) e ArquivoConfiguracoes
        ├── ui/                   # Telas LoginFrame, MainFrame e painéis por perfil + gráficos
        └── util/Validacao.java
```

---

## 4. Catálogo Completo de Classes por Pacote

### 4.1 Backend (`api/src/main/java/com/health/prontuario/`)

* **`config/`**
  * `SecurityConfig`: configura `SecurityFilterChain`, CORS, headers HTTP (`X-Content-Type-Options`, `X-Frame-Options: DENY`, `ReferrerPolicy: NO_REFERRER`), `BCryptPasswordEncoder` e matriz RBAC por rota/método.
  * `JwtService` & `JwtAuthFilter`: geração e validação de tokens HMAC-SHA256 com Java puro (sem dependência externa de JWT), expiração de 8 horas.
  * `TrocaSenhaFilter`: impede acesso às rotas do sistema antes de redefinir a senha provisória no 1º acesso.
  * `RateLimitFilter`: proteção contra força bruta por IP real (`20/min` em `/auth/login`, `10/min` em recuperação de senha, `30/min` em autocadastro, `120/min` em `/me`).
  * `UsuariosIniciais` (`@Profile("dev")` ou seed inicial) & `DadosIniciais` (`@ConditionalOnProperty("app.seed.demo")`): criam os 6 usuários iniciais (`admin`, `bruna`, `arthur`, `dra.helena`, `dr.carlos`, `felipe`), 20 pacientes com campos SUS, 100 sinais vitais simulados, casos clínicos e 3 pré-triagens.

* **`model/` (Entidades JPA e Enums)**
  * `Usuario` & `PerfilUsuario` (`ADMIN`, `RECEPCAO`, `MEDICO`, `PACIENTE`).
  * `Paciente`: dados civis, contato, dados clínicos base e 20 campos padrão SUS (`nomeSocial`, `cpf`, `cns`, `sexoBiologico`, `identidadeGenero`, `racaCor`, `nomeMae`, `nomePai`, `nacionalidade`, `naturalidade`, `cep`, `logradouro`, `numero`, `complemento`, `bairro`, `municipio`, `uf`, `medicamentosUsoContinuo`, `gestante`, `deficiencia`).
  * `RegistroClinico` *(abstrata)* -> subclasses `Exame`, `Receita`, `Atendimento` + enum `TipoRegistro`.
  * `AnexoExame`: armazenamento binário (`byte[]`) criptografado ligado `1:1` a `Exame`.
  * `SinalVital`, `Alerta` e enum `Severidade` (`BAIXA`, `MEDIA`, `ALTA`, `CRITICA`).
  * `Agendamento`, `TipoAgendamento` (`CONSULTA`, `EXAME`) e `StatusAgendamento` (`AGENDADO`, `CONCLUIDO`, `CANCELADO`), incluindo `medicoLogin` e `especialidade`.
  * `Triagem`, `PrioridadeManchester` (`VERMELHO`, `LARANJA`, `AMARELO`, `VERDE`, `AZUL`) e `StatusTriagem` (`AGUARDANDO`, `CHAMADO`, `EM_ATENDIMENTO`, `FINALIZADO`, `CANCELADO`).
  * `TokenRecuperacao`, `Notificacao`, `LogAuditoria`.

* **`controller/`**
  * `AuthController` (`/auth/login`, `/auth/registrar-paciente`, `/auth/esqueci-senha`, `/auth/redefinir-senha`)
  * `MeController` (`GET /me`, `PUT /me`)
  * `UsuarioController` (`POST /usuarios`, `PUT /me/senha`, `GET /medicos`)
  * `AdminController` (`/admin/usuarios`, `/ativo`, `/reset-senha`, `/admin/auditoria`, `/admin/dashboard`)
  * `PacienteController` (`GET/POST /pacientes`, `PUT /pacientes/{id}`, `GET /pacientes/{id}`, `PUT /pacientes/{id}/dados-clinicos`)
  * `RegistroController` (`/pacientes/{id}/registros`, `/historico`, `/registros/{registroId}/anexo`)
  * `SinalController` (`/pacientes/{id}/sinais`)
  * `AlertaController` (`GET /alertas`)
  * `AgendamentoController` (`/agendamentos`, `/cancelar`, `/concluir`)
  * `TriagemController` (`/triagens`, `/triagens/painel`, `/{id}/chamar`, `/{id}/status`)
  * `NotificacaoController` (`/notificacoes`, `/nao-lidas`, `/{id}/ler`, `/ler-todas`)

* **`service/`**
  * `UsuarioService`, `UsuarioDetailsService`, `ValidadorSenha`
  * `PacienteService`, `RegistroService`, `SinalService`, `AlertaService`
  * `AgendamentoService`, `TriagemService`, `NotificacaoService`, `AuditoriaService`, `CryptoService`

* **`regra/`, `files/`, `integration/`, `exception/`**
  * `RegraAlerta`, `ResultadoAlerta`, `RegraLimitesVitais`, `RegraFebreComTaquicardia`, `RegraPressaoArterial`.
  * `ValidadorAnexo`: valida assinaturas reais de arquivo (PDF `%PDF`, PNG, JPEG) e limite de tamanho.
  * `FonteLeituras`, `MonitorSimulado`: abstração de monitor multiparamétrico.
  * `GlobalExceptionHandler`, `ErroResponse`, `RecursoNaoEncontradoException`, `PortalAcessoException`, `ChaveCriptografiaException`.

### 4.2 Frontend Web (`web/src/` — Atomic Design)

* **Átomos (`components/atoms/`):** `Button.tsx` (com feedback tátil ao clique), `Badge.tsx` (`Badge` e `ManchesterBadge`), `PasswordStrengthMeter.tsx`.
* **Moléculas (`components/molecules/`):** `Modal.tsx` (sem bordas esbranquiçadas e com animações `modalScaleIn`/`scaleOut`), `HeartbeatLoader.tsx` (tela e bloco de carregamento com batimento cardíaco ECG), `NotificationBell.tsx`, `SparklineChart.tsx`.
* **Organismos (`components/organisms/`):** `PacienteSusModal.tsx` (3 abas SUS + ViaCEP), `PerfilSecurityModal.tsx` (dados, senha, esqueci senha interno e selo LGPD), `TermoLgpdModal.tsx` (consentimento obrigatório no 1º acesso do paciente), `PrintableDocumentModal.tsx` (receita, atestado, relatório clínico e gerencial com `@media print`).
* **Templates (`components/templates/`):** `AppShell.tsx` (navbar institucional limpo `+saúde` com menu unificado de conta à direita) e `AuthLayout.tsx` (fundo verde-petróleo com animação contínua de batimento cardíaco ECG).
* **Páginas (`pages/`):** `LoginPage.tsx` (seletor exclusivo `Paciente` | `Funcionário` com bloqueio cruzado e confirmação de senha), `TrocarSenhaPage.tsx`, `RecepcaoPage.tsx`, `PainelChamadaPage.tsx` (navbar mantido + Modo TV + Web Speech API `pt-BR`), `MedicoPage.tsx` (fila isolada, busca rápida, aba `Dados do Paciente`, resumo de sinais e alerta de alergia cruzada via `alergias.ts`), `PacientePage.tsx` (cartão digital, ocultar dados sensíveis, próximo compromisso e filtros), `AdminPage.tsx`.

### 4.3 Cliente Desktop (`desktop/src/main/java/com/health/prontuario/`)

* `DesktopApp.java`: inicializa Look&Feel e abre `LoginFrame`.
* `client/`: `ApiClient` (comunicação HTTP JSON e multipart), DTOs (`PacienteDto`, `RegistroDto`, `SinalDto`, `AlertaDto`, `AgendamentoDto`, `ResultadoSinal`, `ArquivoBaixado`, `UsuarioLogado`, `Perfil`) e `ApiException`.
* `ui/`: `LoginFrame`, `MainFrame`, `PainelCadastro`, `PainelProntuario`, `PainelSinais`, `PainelMeusSinais`, `PainelAgenda`, `PainelAlertas`, `PainelPerfil`, `GraficoSinais`, `PainelCard`, `Cabecalho`, `BotaoPrimario`, `BotaoSecundario`, `Animacoes`, `Tema`, `DialogoConfiguracoes`, `DialogoSenha`, `SeletorPaciente`, `Tabelas`, `Tarefas`, `Formatos`, `Mensagens`, `Arquivos`, `ModeloPacientes`.
* `files/`: `Csv`, `Linha`, `LinhaRejeitada`, `ImportadorPacientes`, `ImportadorLeituras`, `ExportadorAgenda`, `ExportadorAlertas`, `ExportadorHistorico`, `ExportadorPdf`, `ArquivoConfiguracoes`, `Configuracoes`, `ArquivoAnexo`, `ArquivoTexto`.

---

## 5. Conceitos de POO Aplicados no Sistema

Abaixo está o diagrama UML simplificado dos principais pilares de Orientação a Objetos implementados no projeto:

```mermaid
classDiagram
    class RegistroClinico {
        <<abstract>>
        -Long id
        -Paciente paciente
        -String responsavel
        -String notaCifrada
        +getTipo()* TipoRegistro
        +getTitulo()* String
        +getDetalhe()* String
        +getUnidade() String
        +getAnexoNome() String
        +isVisivelAoPaciente() boolean
    }
    class Exame {
        -String nome
        -String resultado
        -String unidade
        -String anexoNome
        +registrarAnexo(nome, tipo, tamanho)
        +isVisivelAoPaciente() boolean
    }
    class Receita {
        -String medicamento
        -String posologia
        +isVisivelAoPaciente() boolean
    }
    class Atendimento {
        -String motivo
        -String resumo
        +isVisivelAoPaciente() boolean
    }
    RegistroClinico <|-- Exame
    RegistroClinico <|-- Receita
    RegistroClinico <|-- Atendimento

    class RegraAlerta {
        <<interface>>
        +nome() String
        +avaliar(SinalVital) Optional~ResultadoAlerta~
    }
    class RegraLimitesVitais
    class RegraFebreComTaquicardia
    class RegraPressaoArterial
    RegraAlerta <|.. RegraLimitesVitais
    RegraAlerta <|.. RegraFebreComTaquicardia
    RegraAlerta <|.. RegraPressaoArterial

    class FonteLeituras {
        <<interface>>
        +nome() String
        +proximaLeitura() SinalRequest
    }
    class MonitorSimulado
    FonteLeituras <|.. MonitorSimulado

    Paciente "1" <-- "*" RegistroClinico : possui
    Paciente "1" <-- "*" SinalVital : mede
    Exame "1" -- "0..1" AnexoExame : contem cifrado
```

### Exemplos concretos de POO no código
1. **Abstração e Herança (`RegistroClinico` -> `Exame`, `Receita`, `Atendimento`):**
   * `RegistroClinico.java` é uma classe **abstrata** com `@Inheritance(strategy = InheritanceType.JOINED)`. Ela centraliza `id`, `paciente`, `responsavel`, `criadoEm` e `notaCifrada`, enquanto cada subclasse herda esses atributos e implementa seus campos específicos.
   * No Desktop Swing, componentes visuais reutilizam herança sobre Swing, como `PainelCard extends JPanel`.
2. **Polimorfismo:**
   * Em `RegistroService.historico(...)`, o sistema busca uma lista heterogênea de `RegistroClinico` e chama `r.isVisivelAoPaciente()`, `r.getTitulo()`, `r.getDetalhe()` e `r.getAnexoNome()` sem usar `if/else` por tipo — cada subclasse responde de acordo com sua própria implementação.
   * Em `SinalService.registrar(...)`, o Spring injeta automaticamente `List<RegraAlerta> regras`; o serviço percorre todas chamando `regra.avaliar(s)` polimorficamente (`RegraLimitesVitais`, `RegraFebreComTaquicardia`, `RegraPressaoArterial`). Para criar uma nova regra médica, basta criar uma nova `@Component implements RegraAlerta` sem alterar o `SinalService` (Princípio Aberto/Fechado — OCP).
3. **Interfaces e Inversão de Dependência (DIP):**
   * `RegraAlerta` e `FonteLeituras` separam contrato de implementação. Em `DadosIniciais`, o código depende apenas da interface `FonteLeituras`, permitindo trocar `MonitorSimulado` por um equipamento HL7/FHIR real sem mudar o consumidor.
4. **Encapsulamento e Proteção de Invariantes:**
   * Atributos das entidades (`Paciente`, `Agendamento`, `Triagem`, `Usuario`) são `private`, sem setters públicos cegos.
   * As mudanças de estado acontecem por métodos com regra de negócio validada dentro do próprio objeto, como `Agendamento.cancelar()`, `Agendamento.concluir()`, `Triagem.chamar(salaOverride)`, `Paciente.atualizarDataNascimento(...)` e `Usuario.trocarSenhaHash(...)`.
5. **Imutabilidade com Java `record`s:**
   * Todos os DTOs (`PacienteRequest`, `PacienteResponse`, `MeResponse`, `LoginResponse`, `AgendamentoResponse`, `TriagemResponse`, `PainelChamadaResponse`, `ResultadoAlerta`) são `record`s imutáveis, evitando mutação acidental entre camadas.
6. **Enums com Comportamento:**
   * `PrioridadeManchester` não é apenas um rótulo: cada constante carrega `ordem` (1 a 5) e `rotulo` clínico usados na ordenação automática da fila de pré-triagem em `TriagemService`.

---

## 6. Como Fazer Rodar (Passo a Passo)

### Opção A — Rodar a Versão Web (`versao-web`) em Desenvolvimento (Mais Rápido)

1. Garanta que está na branch **`versao-web`**:
   ```bash
   cd /Users/artur/Downloads/prontuario-eletronico
   git checkout versao-web
   ```
2. Suba **API + Frontend Web juntos** com um comando:
   ```bash
   ./iniciar.sh dev
   ```
   *(Alternativa em dois terminais: `./iniciar.sh api` em um terminal e `./iniciar.sh web` no outro; ou `make dev` / `make api` / `make web`.)*
3. Acesse no navegador: **`http://localhost:5173`**.
4. **Contas iniciais (senha `senha123`):**
   * Admin: `admin`
   * Recepção: `bruna`
   * Médicos (filas separadas): `arthur`, `dra.helena`, `dr.carlos`
   * Paciente: `felipe`

### Opção B — Rodar a Versão Web Completa com Docker Compose (PostgreSQL 16 + API + Nginx)

```bash
cd /Users/artur/Downloads/prontuario-eletronico
git checkout versao-web
cp .env.example .env
```
Edite o `.env` preenchendo `DB_PASSWORD`, `CRYPTO_KEY` e `JWT_SECRET` (gere as chaves com `openssl rand -base64 32`) e suba tudo:
```bash
./iniciar.sh docker
```
Acesse no navegador: **`http://localhost:3000`**.

### Opção C — Rodar a Aplicação Original Embutida (Branch `main` — API + Desktop)

1. Troque para a branch `main`:
   ```bash
   cd /Users/artur/Downloads/prontuario-eletronico
   git checkout main
   ```
2. **Terminal 1 (API em modo dev):**
   ```bash
   ./mvnw -pl api spring-boot:run -Dspring-boot.run.profiles=dev
   ```
3. **Terminal 2 (Cliente Desktop Swing):**
   ```bash
   ./mvnw -pl desktop compile exec:java
   ```
   *(Na branch `versao-web`, você também pode abrir o Desktop rodando `./iniciar.sh desktop`.)*

### Opção D — Rodar Todos os Testes Automatizados

```bash
./iniciar.sh test
```
*(Executa `./mvnw test` nos módulos `api` e `desktop` e o build `npm run build` em `web/`.)*
