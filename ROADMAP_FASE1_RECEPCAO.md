# 🏥 ROADMAP - FASE 1: RECEPÇÃO (2-3 semanas)

**Data Início**: 2026-12-05  
**Data Fim Esperada**: 2026-12-19 (ou 2026-12-26)  
**Equipe**: 2-3 desenvolvedores  
**Status**: 📋 Pronto para Kick-off

---

## 📌 ESCOPO - SPRINT 1 (Semana 1-2)

### **Sprint 1A: Backend - Dados do Paciente (3-4 dias)**
**Dev 1 + Dev 2 (paralelo)**

#### Task 1.1 - Expandir Tabela `pacientes` (Dev 1)
- **O que fazer**:
  ```sql
  ALTER TABLE pacientes ADD COLUMN endereco VARCHAR(255);
  ALTER TABLE pacientes ADD COLUMN numero VARCHAR(10);
  ALTER TABLE pacientes ADD COLUMN complemento VARCHAR(100);
  ALTER TABLE pacientes ADD COLUMN cidade VARCHAR(100);
  ALTER TABLE pacientes ADD COLUMN estado CHAR(2);
  ALTER TABLE pacientes ADD COLUMN cep VARCHAR(10);
  ALTER TABLE pacientes ADD COLUMN sus_numero VARCHAR(15) UNIQUE;
  ALTER TABLE pacientes ADD COLUMN telefone VARCHAR(20);
  ALTER TABLE pacientes ADD COLUMN email VARCHAR(100);
  ALTER TABLE pacientes ADD COLUMN data_nascimento DATE;
  ```
- **Arquivos**:
  - `api/src/main/resources/db/migration/V3__add_endereco_sus_to_pacientes.sql` (Flyway)
  - Atualizar `api/src/main/java/com/health/prontuario/model/Paciente.java`
  - Atualizar `api/src/main/java/com/health/prontuario/dto/PacienteDTO.java`

#### Task 1.2 - Criar Entidade `Triagem` (Dev 1)
- **O que fazer**:
  - Criar `Triagem.java` (JPA Entity)
  - Endpoints REST em `TriagemController`:
    - `POST /api/triagens` - Criar nova triagem
    - `GET /api/triagens/{id}` - Ver triagem específica
    - `GET /api/pacientes/{id}/triagens` - Histórico de triagens do paciente
  - `TriagemDTO` para serialização
  - `TriagemRepository` (JPA)
  - `TriagemService` com lógica de negócio

#### Task 1.3 - API de Paciente - Endpoints Expandidos (Dev 2)
- **O que fazer**:
  - GET `/api/pacientes` - Listar com filtros (data, especialidade, médico, status)
  - GET `/api/pacientes/{id}` - Dados completos + histórico triagens
  - PUT `/api/pacientes/{id}` - Editar dados
  - GET `/api/pacientes/buscar?nome=&cpf=` - Busca por nome/CPF
  - Adicionar filtros:
    ```java
    @GetMapping
    public Page<PacienteDTO> listar(
      @RequestParam(required = false) String nome,
      @RequestParam(required = false) String cpf,
      @RequestParam(required = false) LocalDate dataNascimento,
      @RequestParam(required = false) String susNumero,
      Pageable pageable
    )
    ```

#### Task 1.4 - Testes Unitários (Dev 2)
- `PacienteControllerTest.java` - 10+ testes
- `TriagemControllerTest.java` - 8+ testes
- `PacienteServiceTest.java` - Lógica de filtros

**Resultado esperado**: ✅ 51 testes passando (dos atuais) + 20+ novos

---

### **Sprint 1B: Backend - Agenda & Triagem (3-4 dias)**
**Dev 1 + Dev 2**

#### Task 2.1 - Expandir Agendamento (Dev 1)
- **Novas Colunas**:
  ```sql
  ALTER TABLE agendamentos ADD COLUMN especialidade VARCHAR(50);
  ALTER TABLE agendamentos ADD COLUMN medico_id BIGINT REFERENCES usuarios(id);
  ALTER TABLE agendamentos ADD COLUMN triagem_id BIGINT REFERENCES triagens(id);
  ALTER TABLE agendamentos ADD COLUMN status ENUM('AGENDADO', 'TRIADO', 'EM_ATENDIMENTO', 'CONCLUIDO', 'CANCELADO');
  ALTER TABLE agendamentos ADD COLUMN prioridade ENUM('BAIXA', 'MEDIA', 'ALTA', 'CRITICA');
  ```
- **Atualizar**:
  - `Agendamento.java` (JPA)
  - `AgendamentoDTO`
  - `AgendamentoController` - Novos endpoints

#### Task 2.2 - Controller: Triagem & Fila (Dev 1)
- **Endpoints**:
  ```
  POST /api/triagens - Criar pré-triagem
  GET /api/triagens/{id} - Dados da triagem
  PUT /api/triagens/{id} - Atualizar status
  GET /api/fila-espera - Lista de pacientes aguardando (triados)
  GET /api/fila-espera?especialidade=cardiologia - Filtrar por especialidade
  POST /api/fila-espera/{id}/chamar - Chamar paciente (gera notificação)
  ```

#### Task 2.3 - Service de Busca & Filtros (Dev 2)
- `PacienteSearchService.java`:
  - Busca por nome (LIKE case-insensitive)
  - Filtro por data (range)
  - Filtro por especialidade (JOIN com agendamentos)
  - Filtro por médico (JOIN com agendamentos)
  - Paginação eficiente (evitar N+1)
- Usar Spring Data JPA Specifications ou QueryDSL

#### Task 2.4 - Testes (Dev 2)
- `AgendamentoControllerTest.java` - 12 testes
- `TriagemServiceTest.java` - 10 testes
- Testes de filtros (cenários edge case)

**Resultado esperado**: ✅ Todos os testes passando

---

## 📌 ESCOPO - SPRINT 2 (Semana 3)

### **Sprint 2A: Relatórios & Receitas (Dev 1)**

#### Task 3.1 - Gerador de Relatório (Dev 1)
- **Dependência**: iText 7 ou Apache POI
- **Endpoints**:
  ```
  GET /api/relatorios/atendimentos?dataInicio=&dataFim=&especialidade= - PDF com resumo do período
  GET /api/relatorios/paciente/{id} - Relatório completo do paciente
  GET /api/relatorios/triagem/{id} - Relatório da triagem específica
  ```
- **Conteúdo do PDF**:
  - Cabeçalho com logo + data
  - Dados do paciente (nome, CPF, SUS, endereço)
  - Dados da triagem (sintomas, medicações)
  - Assinatura digital (opcional - Fase 2)

#### Task 3.2 - Gerador de Receita (Dev 1)
- **Endpoints**:
  ```
  POST /api/receitas - Criar receita
  GET /api/receitas/{id} - Exibir receita
  GET /api/receitas/paciente/{id} - Histórico de receitas
  GET /api/receitas/{id}/download - Download PDF
  ```
- **Campos**:
  - Paciente (nome, CPF, data nasc.)
  - Medicamentos (nome, dosagem, frequência, quantidade)
  - Instruções de uso
  - Médico responsável + assinatura
  - Validade (padrão: 1 ano)

#### Task 3.3 - Testes (Dev 1)
- Testes de geração de PDF (verificar conteúdo básico)
- Mock de banco de dados

**Resultado esperado**: ✅ Relatórios funcionando, PDFs gerados corretamente

---

### **Sprint 2B: Frontend Web - Setup Inicial (Dev 2 + Dev 3)**

#### Task 4.1 - Scaffolding do Projeto React (Dev 2)
- **Criar**:
  ```bash
  npm create vite@latest prontuario-web -- --template react-ts
  cd prontuario-web
  npm install
  ```
- **Dependências**:
  ```bash
  npm install @mui/material @emotion/react @emotion/styled
  npm install @tanstack/react-query axios
  npm install react-router-dom
  npm install @reduxjs/toolkit react-redux
  npm install typescript
  ```
- **Estrutura**:
  ```
  src/
  ├── components/
  │   ├── Login/
  │   ├── Navbar/
  │   └── Layout/
  ├── pages/
  │   ├── Recepcao/
  │   ├── Medico/
  │   └── Admin/
  ├── services/
  │   └── api.ts (Axios client)
  ├── store/
  │   └── store.ts (Redux)
  └── App.tsx
  ```
- **Arquivo**: `web/` (novo módulo)

#### Task 4.2 - Componentes Básicos (Dev 2)
- `LoginPage.tsx` - Tela de login
- `Navbar.tsx` - Menu superior
- `Layout.tsx` - Layout padrão (sidebar + main)
- `NotFound.tsx` - Página 404

#### Task 4.3 - API Client (Dev 2)
- `services/api.ts`:
  ```typescript
  import axios from 'axios';
  
  const api = axios.create({
    baseURL: process.env.REACT_APP_API_URL || 'http://localhost:8080/api',
    headers: {
      'Content-Type': 'application/json'
    }
  });
  
  api.interceptors.request.use((config) => {
    const token = localStorage.getItem('token');
    if (token) {
      config.headers.Authorization = `Bearer ${token}`;
    }
    return config;
  });
  
  export default api;
  ```

#### Task 4.4 - Tela de Login (Dev 3)
- `LoginPage.tsx`:
  - Campos: email + senha
  - Validação de entrada
  - Chamada à API: `POST /api/auth/login`
  - Armazenar JWT em `localStorage`
  - Redirecionar para dashboard (depois identificar perfil)
- Estilo com MUI

**Resultado esperado**: ✅ Login funcionando, JWT armazenado

---

## 📌 ESCOPO - SPRINT 3 (Semana 3 cont.)

### **Sprint 3A: Dashboard da Recepção (Dev 3)**

#### Task 5.1 - Página Principal - RecepsaoDashboard (Dev 3)
- **Layout**:
  - Sidebar: menu
  - Top: notificações, perfil, logout
  - Main: 
    - Card 1: "Buscar Paciente" (busca por nome/CPF)
    - Card 2: "Fila de Espera" (pacientes triados, chamada)
    - Card 3: "Triagem Rápida" (botão para nova triagem)
    - Card 4: "Próximas Consultas" (hoje)

#### Task 5.2 - Tabela de Pacientes (Dev 3)
- `PacientesPage.tsx`:
  - Tabela com MUI DataGrid:
    - Colunas: Nome, CPF, SUS, Telefone, Data Nasc., Status
    - Ações: Ver Detalhes, Editar, Triagem, Marcar Consulta
  - Filtros: Nome, CPF, Data de Nascimento, Especialidade
  - Paginação: 25 pacientes/página
  - Busca em tempo real (debounce 500ms)

#### Task 5.3 - Detalhes do Paciente (Dev 3)
- `PacienteDetalhes.tsx`:
  - Dados: Nome, CPF, SUS, Endereço, Telefone, E-mail, Data Nasc.
  - Abas:
    - **Dados Pessoais** - Exibição dos dados (com botão Editar)
    - **Triagens** - Histórico de triagens
    - **Agendamentos** - Próximas consultas
  - Botões de ação: Marcar Consulta, Triagem, Editar

#### Task 5.4 - Formulário de Triagem (Dev 3)
- `TriagemForm.tsx`:
  - Campos:
    - Sintomas principais (textarea)
    - Histórico de medicações (textarea)
    - Alergias reportadas (checkboxes)
    - Prioridade (dropdown)
    - Status (dropdown)
  - Validação: Sintomas obrigatório
  - Chamada: `POST /api/triagens`

**Resultado esperado**: ✅ Dashboard da recepção funcional

---

## 🗄️ BANCO DE DADOS - MIGRATIONS

**Arquivo**: `api/src/main/resources/db/migration/V3__add_recepcao_features.sql`

```sql
-- Expandir pacientes
ALTER TABLE pacientes ADD COLUMN endereco VARCHAR(255) DEFAULT '';
ALTER TABLE pacientes ADD COLUMN numero VARCHAR(10) DEFAULT '';
ALTER TABLE pacientes ADD COLUMN complemento VARCHAR(100) DEFAULT '';
ALTER TABLE pacientes ADD COLUMN cidade VARCHAR(100) DEFAULT '';
ALTER TABLE pacientes ADD COLUMN estado CHAR(2) DEFAULT '';
ALTER TABLE pacientes ADD COLUMN cep VARCHAR(10) DEFAULT '';
ALTER TABLE pacientes ADD COLUMN sus_numero VARCHAR(15);
ALTER TABLE pacientes ADD COLUMN telefone VARCHAR(20) DEFAULT '';
ALTER TABLE pacientes ADD COLUMN email VARCHAR(100) DEFAULT '';
ALTER TABLE pacientes ADD COLUMN data_nascimento DATE;

-- Nova tabela: Triagem
CREATE TABLE triagens (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  paciente_id BIGINT NOT NULL,
  data_criacao TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  sintomas LONGTEXT,
  historico_medicacoes LONGTEXT,
  alergias_reportadas VARCHAR(255),
  medicamentos_em_uso VARCHAR(255),
  prioridade ENUM('BAIXA', 'MEDIA', 'ALTA', 'CRITICA') DEFAULT 'MEDIA',
  status ENUM('AGUARDANDO', 'TRIADA', 'VISTO_MEDICO', 'CONCLUIDO') DEFAULT 'AGUARDANDO',
  criada_por BIGINT,
  FOREIGN KEY (paciente_id) REFERENCES pacientes(id) ON DELETE CASCADE,
  FOREIGN KEY (criada_por) REFERENCES usuarios(id),
  UNIQUE KEY uk_paciente_data (paciente_id, data_criacao)
);

-- Nova tabela: Receita
CREATE TABLE receitas (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  paciente_id BIGINT NOT NULL,
  medico_id BIGINT NOT NULL,
  data_emissao TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  medicamentos LONGTEXT NOT NULL,
  instrucoes VARCHAR(500),
  data_validade DATE,
  FOREIGN KEY (paciente_id) REFERENCES pacientes(id) ON DELETE CASCADE,
  FOREIGN KEY (medico_id) REFERENCES usuarios(id)
);

-- Expandir agendamentos
ALTER TABLE agendamentos ADD COLUMN especialidade VARCHAR(50);
ALTER TABLE agendamentos ADD COLUMN medico_id BIGINT;
ALTER TABLE agendamentos ADD COLUMN triagem_id BIGINT;
ALTER TABLE agendamentos ADD COLUMN status ENUM('AGENDADO', 'TRIADO', 'EM_ATENDIMENTO', 'CONCLUIDO', 'CANCELADO') DEFAULT 'AGENDADO';
ALTER TABLE agendamentos ADD COLUMN prioridade ENUM('BAIXA', 'MEDIA', 'ALTA', 'CRITICA') DEFAULT 'MEDIA';
ALTER TABLE agendamentos ADD CONSTRAINT fk_agendamento_triagem FOREIGN KEY (triagem_id) REFERENCES triagens(id);
ALTER TABLE agendamentos ADD CONSTRAINT fk_agendamento_medico FOREIGN KEY (medico_id) REFERENCES usuarios(id);
```

---

## 🧪 TESTES - Cobertura Esperada

| Componente | Tests | Esperado | Dev |
|-----------|-------|----------|-----|
| PacienteController | 15 | ✅ PASS | Dev 2 |
| TriagemController | 12 | ✅ PASS | Dev 1 |
| AgendamentoController | 10 | ✅ PASS | Dev 1 |
| PacienteService (filtros) | 10 | ✅ PASS | Dev 2 |
| RelatorioController | 8 | ✅ PASS | Dev 1 |
| **TOTAL BACKEND** | **55** | **✅ 100% PASS** | - |
| LoginPage | 6 | ✅ PASS | Dev 3 |
| PacientesTable | 8 | ✅ PASS | Dev 3 |
| TriagemForm | 6 | ✅ PASS | Dev 3 |
| API Client | 5 | ✅ PASS | Dev 2 |
| **TOTAL FRONTEND** | **25** | **✅ 100% PASS** | - |

**Total Esperado**: 80 testes novos + 115 existentes = **195 testes**

---

## 🎯 DEFINIÇÃO DE PRONTO (DoD)

Cada task é considerada "pronta" quando:
- ✅ Código escrito e revisado (Pull Request)
- ✅ Testes unitários passando (80%+ cobertura)
- ✅ Sem vulnerabilidades (SonarQube)
- ✅ Documentação atualizada (Javadoc, README)
- ✅ Integrado com main branch
- ✅ Funciona em dev (H2) e prod (PostgreSQL)

---

## 🚀 MILESTONES & DELIVERABLES

| Data | Milestone | Entregável |
|------|-----------|-----------|
| **Fim Semana 1** | Backend Completo | API todos endpoints, 51 testes backend |
| **Fim Semana 2** | Relatórios + Web Setup | Gerador PDF + React scaffolding |
| **Fim Semana 3** | MVP Recepção | Dashboard + Tabelas + Formulários |
| **End of Week 3** | LAUNCH v1.0 | Homolog + Deploy |

---

## 💻 TECNOLOGIAS CONFIRMADAS

### Backend
- Java 17 + Spring Boot 3.3.5
- Spring Data JPA + Hibernate
- Flyway (migrations)
- JUnit 5 + Mockito
- iText 7 (PDFs)

### Frontend
- React 18 + TypeScript + Vite
- Material-UI (MUI)
- React Query
- Redux Toolkit
- Axios

### DevOps
- Docker + Docker Compose (opcional nesta fase)
- GitHub Actions (CI/CD opcional)

---

## 👥 ATRIBUIÇÕES - 2-3 DEVS

| Dev | Sprint 1 | Sprint 2 | Sprint 3 |
|-----|----------|----------|----------|
| **Dev 1** | Dados Paciente + Triagem | Relatórios + Receita | Suporte backend |
| **Dev 2** | API Filtros + Testes | API Client | UI Pacientes |
| **Dev 3** | - | Login + Setup React | Dashboard Recepção |

---

## ⚠️ RISCOS & MITIGAÇÕES

| Risco | Probabilidade | Impacto | Mitigação |
|-------|---|---------|----------|
| Flyway migration conflicts | Média | Alto | Revisar migrations antes de merge |
| N+1 queries em filtros | Média | Médio | Usar Specifications + testes de performance |
| React state management complexity | Baixa | Médio | Redux Toolkit simplifica; usar Redux DevTools |
| Comunicação API-Frontend | Baixa | Alto | Mock API endpoints; documentar contrato |
| Deadline 2-3 semanas apertado | Alta | Alto | Foco nas 7 tasks de Recepção; deixar relatórios para depois |

---

## 📞 COMUNICAÇÃO & STANDUP

**Daily Standup**: 9:00 AM (15 min)
- O que fiz ontem?
- O que faço hoje?
- Bloqueadores?

**Weekly Review**: Sexta 4:00 PM (30 min)
- Demo de features
- Testes de aceitação
- Ajustes no roadmap

**Slack Channel**: `#prontuario-dev`

---

## 📋 CHECKLIST PRÉ-INÍCIO

- [ ] Equipe confirmada (Dev 1, Dev 2, Dev 3)
- [ ] Repositório GIT estruturado
- [ ] Branches de feature configuradas
- [ ] Stack overflow de temas Java/React resolvido
- [ ] Ambientes dev/test/prod prontos
- [ ] Documentação de API (Swagger) configurada
- [ ] CI/CD pipeline pronto
- [ ] Comunicação diária agendada

---

**Versão**: 1.0  
**Data**: 2026-12-05  
**Próxima Revisão**: 2026-12-12 (fim Sprint 1)  
**Status**: 🔴 Aguardando Kick-off
