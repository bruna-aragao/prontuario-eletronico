# 📋 PLANO DE EXPANSÃO - Novas Funcionalidades

**Data**: 2026-12-05  
**Status**: Planejamento  
**Prioridade**: ALTA

---

## 🎯 VISÃO GERAL

Este plano detalha as novas funcionalidades a serem adicionadas ao **Prontuário Eletrônico**, organizadas por:
1. **Fase 1**: Backend (API - Spring Boot)
2. **Fase 2**: Frontend Web (React)
3. **Fase 3**: Integração

**Escopo Total**: ~40 novas funcionalidades distribuídas em 3 fases

---

## 📊 FUNCIONALIDADES POR PERFIL

### **RECEPÇÃO - 12 Novas Funcionalidades**

| ID | Funcionalidade | Descrição | Prioridade |
|----|----|-----------|-----------|
| R1 | Ver Dados Completos do Paciente | Visualizar nome, data nasc., endereço, SUS, histórico | 🔴 ALTA |
| R2 | Pré-Triagem com Sintomas | Formulário: sintomas, histórico atual, medicações | 🔴 ALTA |
| R3 | Marcar Consulta | Agenda com filtro por especialidade/médico | 🔴 ALTA |
| R4 | Editar Dados do Paciente | Atualizar enderço, SUS, contato | 🟡 MÉDIA |
| R5 | Visualizar Todos os Pacientes | Lista paginada com 20+ pacientes | 🔴 ALTA |
| R6 | Filtros Avançados | Por data, especialidade, médico, status | 🟡 MÉDIA |
| R7 | Triagem - Chamar Paciente | Interface para chamar paciente + notificação | 🔴 ALTA |
| R8 | Relatório de Atendimentos | PDF com resumo do dia/período | 🟡 MÉDIA |
| R9 | Fila de Espera Visual | Dashboard com pacientes aguardando | 🟡 MÉDIA |
| R10 | Importar Múltiplos Pacientes | Suportar arquivo CSV com 100+ registros | 🟢 BAIXA |
| R11 | Validar Dados SUS | Integração/validação com código SUS | 🟢 BAIXA |
| R12 | Histórico de Triagens | Ver triagens anteriores por paciente | 🟢 BAIXA |

### **MÉDICO - 8 Novas Funcionalidades**

| ID | Funcionalidade | Descrição | Prioridade |
|----|----|-----------|-----------|
| M1 | Separar Consultas por Perfil | Cardiologia, Clínica Geral, etc. | 🔴 ALTA |
| M2 | Ver Dados Completos do Paciente | Incluindo pré-triagem da recepção | 🔴 ALTA |
| M3 | Gerador de Relatório/Parecer | PDF com diagnóstico, recomendações | 🟡 MÉDIA |
| M4 | Gerador de Receita | Formato padrão com assinatura digital | 🟡 MÉDIA |
| M5 | Visualizar Agenda de Hoje | Com dados da triagem + alertas | 🟡 MÉDIA |
| M6 | Atestado Médico | Gerar PDF com ICD-10 e dias afastamento | 🟢 BAIXA |
| M7 | Histórico de Prescrições | Consultar receitas prescritas anteriormente | 🟢 BAIXA |
| M8 | Dashboard do Médico | KPIs: pacientes atendidos, alertas, próximos | 🟢 BAIXA |

### **PACIENTE - 4 Novas Funcionalidades**

| ID | Funcionalidade | Descrição | Prioridade |
|----|----|-----------|-----------|
| P1 | Ver Pré-Triagem | Dados que preencheu na recepção | 🟡 MÉDIA |
| P2 | Baixar Relatórios | Acesso a parecer médico e receitas | 🟡 MÉDIA |
| P3 | Histórico de Triagens | Ver triagens anteriores | 🟢 BAIXA |
| P4 | Notificações | Lembrete de consulta, alta, resultado exame | 🔴 ALTA |

### **ADMINISTRADOR - 8 Novas Funcionalidades** (Novo Perfil)

| ID | Funcionalidade | Descrição | Prioridade |
|----|----|-----------|-----------|
| A1 | Gerenciar Usuários | CRUD de usuários, perfis, permissões | 🔴 ALTA |
| A2 | Resetar Senha | Obrigatório no primeiro login | 🔴 ALTA |
| A3 | Auditoria | Log de todas as ações (quem, quando, o quê) | 🟡 MÉDIA |
| A4 | Backups | Programar e executar backups do banco | 🟡 MÉDIA |
| A5 | Relatórios Sistêmicos | Uso do sistema, volume de dados, performance | 🟡 MÉDIA |
| A6 | Configurações do Sistema | Horário, fuso, unidade de medida, etc. | 🟢 BAIXA |
| A7 | Importar Médicos | CSV com médicos + especialidades | 🟢 BAIXA |
| A8 | Visibilidade de Alertas | Configurar quais alertas aparecem para quem | 🟢 BAIXA |

### **GLOBAL - 8 Novas Funcionalidades**

| ID | Funcionalidade | Descrição | Prioridade |
|----|----|-----------|-----------|
| G1 | Autenticação com Dois Fatores (2FA) | SMS ou TOTP | 🟡 MÉDIA |
| G2 | Recuperação de Senha | "Esqueci minha senha" com e-mail | 🔴 ALTA |
| G3 | Regras de Senha | Mín. 12 caracteres, complexidade, histórico | 🔴 ALTA |
| G4 | Mudar Senha no Primeiro Login | Obrigatório + regras | 🔴 ALTA |
| G5 | Sistema de Notificações | Real-time + SMS/E-mail | 🔴 ALTA |
| G6 | Relatórios Customizáveis | Dashboard com gráficos, filtros | 🟡 MÉDIA |
| G7 | Dark Mode | Tema escuro para reduzir cansaço | 🟢 BAIXA |
| G8 | Mobile Responsivo | Funcionar bem em celular | 🟡 MÉDIA |

---

## 🏗️ ARQUITETURA PROPOSTA - FASES

### **FASE 1: Backend (API REST - Spring Boot)**

**Duração Estimada**: 4 semanas  
**Deliverables**: 
- Endpoints REST para todas as funcionalidades
- Banco de dados expandido
- Autenticação melhorada (2FA, recuperação de senha)
- Sistema de notificações

**Novas Entidades JPA**:
- `Triagem` - Pré-triagem de sintomas
- `Endereco` - Endereço completo do paciente
- `Notificacao` - Sistema de notificações
- `Auditoria` - Log de ações
- `ConfiguracaoSistema` - Configurações globais
- `PerfilMedico` - Especialidade do médico

**Novos Controllers**:
- `RecepsaoController` - Endpoints da recepção
- `NotificacaoController` - Notificações
- `AdministradorController` - Gerenciamento do sistema
- `TriagemController` - Pré-triagem

### **FASE 2: Frontend Web (React + TypeScript)**

**Duração Estimada**: 6 semanas  
**Stack**:
- **Framework**: React 18+
- **UI**: Material-UI (MUI) + Tailwind CSS
- **State Management**: Redux Toolkit
- **HTTP Client**: Axios
- **Build**: Vite
- **Responsivo**: Mobile-first design

**Componentes Principais**:
- LoginPage (com recuperação de senha)
- RecepsaoDashboard (triagem, agenda, pacientes)
- MedicoDashboard (consultas, gerador de receita)
- PacienteDashboard (histórico, notificações)
- AdminDashboard (gerenciamento de usuários)
- NotificacaoCenter (real-time)

### **FASE 3: Integração + Deploy**

**Duração Estimada**: 2 semanas  
**Incluindo**:
- Integração API ↔ Frontend
- Testes E2E (Playwright/Cypress)
- Deploy em produção (AWS/Azure)
- Documentação de API (Swagger)

---

## 🗄️ MODELO DE DADOS EXPANDIDO

### **Novas Tabelas/Campos**

```sql
-- Expandir paciente
ALTER TABLE pacientes ADD COLUMN endereco VARCHAR(255);
ALTER TABLE pacientes ADD COLUMN numero VARCHAR(10);
ALTER TABLE pacientes ADD COLUMN complemento VARCHAR(100);
ALTER TABLE pacientes ADD COLUMN cidade VARCHAR(100);
ALTER TABLE pacientes ADD COLUMN estado CHAR(2);
ALTER TABLE pacientes ADD COLUMN cep VARCHAR(10);
ALTER TABLE pacientes ADD COLUMN sus_numero VARCHAR(15) UNIQUE;
ALTER TABLE pacientes ADD COLUMN telefone VARCHAR(20);
ALTER TABLE pacientes ADD COLUMN email VARCHAR(100);

-- Nova: Triagem (pré-triagem de sintomas)
CREATE TABLE triagens (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  paciente_id BIGINT NOT NULL REFERENCES pacientes(id),
  data_criacao TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  sintomas TEXT,
  historico_medicacoes TEXT,
  alergias_reportadas TEXT,
  medicamentos_em_uso TEXT,
  prioridade ENUM('BAIXA', 'MEDIA', 'ALTA', 'CRITICA'),
  status ENUM('AGUARDANDO', 'TRIADA', 'VISTO_MEDICO', 'CONCLUIDO'),
  criada_por BIGINT REFERENCES usuarios(id),
  UNIQUE KEY uk_paciente_data (paciente_id, data_criacao)
);

-- Nova: Notificacao
CREATE TABLE notificacoes (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  usuario_id BIGINT NOT NULL REFERENCES usuarios(id),
  titulo VARCHAR(100),
  mensagem TEXT,
  tipo ENUM('INFO', 'ALERTA', 'CRITICA', 'LEMBRETE'),
  lida BOOLEAN DEFAULT FALSE,
  data_criacao TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  data_leitura TIMESTAMP NULL,
  link VARCHAR(255)
);

-- Nova: Auditoria
CREATE TABLE auditorias (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  usuario_id BIGINT REFERENCES usuarios(id),
  acao VARCHAR(100),
  tabela VARCHAR(50),
  registro_id BIGINT,
  dados_anteriores JSON,
  dados_novos JSON,
  ip_address VARCHAR(45),
  data_acao TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Nova: ConfiguracaoSistema
CREATE TABLE configuracoes_sistema (
  chave VARCHAR(100) PRIMARY KEY,
  valor TEXT,
  tipo ENUM('STRING', 'INT', 'BOOLEAN', 'JSON'),
  descricao VARCHAR(255)
);

-- Expandir usuario
ALTER TABLE usuarios ADD COLUMN senha_alterada BOOLEAN DEFAULT FALSE;
ALTER TABLE usuarios ADD COLUMN ultima_alteracao_senha TIMESTAMP;
ALTER TABLE usuarios ADD COLUMN tentativas_login INT DEFAULT 0;
ALTER TABLE usuarios ADD COLUMN bloqueado_ate TIMESTAMP NULL;
ALTER TABLE usuarios ADD COLUMN totp_secret VARCHAR(32) NULL;
ALTER TABLE usuarios ADD COLUMN totp_habilitado BOOLEAN DEFAULT FALSE;

-- Expandir agendamento
ALTER TABLE agendamentos ADD COLUMN especialidade VARCHAR(50);
ALTER TABLE agendamentos ADD COLUMN medico_id BIGINT REFERENCES usuarios(id);
ALTER TABLE agendamentos ADD COLUMN triagem_id BIGINT REFERENCES triagens(id);
```

---

## 🔐 SEGURANÇA APRIMORADA

### Autenticação
- ✅ **2FA**: TOTP (Google Authenticator) + SMS
- ✅ **Recuperação de Senha**: E-mail com token temporário (1 hora)
- ✅ **Regras de Senha**: 
  - Mín. 12 caracteres
  - 1 maiúscula + 1 minúscula + 1 número + 1 símbolo
  - Não pode repetir últimas 5 senhas
  - Expiração: 90 dias
  - Bloqueio após 5 tentativas incorretas (15 min)

### Autorização
- ✅ **RBAC** (Role-Based Access Control)
- ✅ **Auditoria** completa de todas as ações
- ✅ **Segregação de Dados**: Recepção não vê prontuário, etc.

---

## 💻 TECNOLOGIAS PROPOSTAS

### **Backend**
- Java 17 + Spring Boot 3.3
- Spring Security (OAuth2 + JWT + 2FA)
- Spring Data JPA + Hibernate
- PostgreSQL 15+
- Redis (cache + sessões)
- RabbitMQ ou Kafka (notificações)
- AWS S3 (armazenamento de arquivos)

### **Frontend Web**
- React 18 + TypeScript
- Next.js (framework)
- Material-UI + Tailwind CSS
- Redux Toolkit
- React Query
- Vite (build tool)
- Jest + Playwright (testes)

### **DevOps**
- Docker + Docker Compose
- GitHub Actions (CI/CD)
- AWS ECS (deploy)
- Nginx (reverse proxy)
- Let's Encrypt (SSL/TLS)

---

## 📅 CRONOGRAMA ESTIMADO

| Fase | Duração | Datas | Status |
|------|---------|-------|--------|
| **Fase 1: Backend** | 4 semanas | Semanas 1-4 | 📋 Planejado |
| **Fase 2: Frontend Web** | 6 semanas | Semanas 3-8 | 📋 Planejado |
| **Fase 3: Integração** | 2 semanas | Semanas 8-9 | 📋 Planejado |
| **Testes de Aceitação** | 1 semana | Semana 9 | 📋 Planejado |
| **Deploy em Produção** | 1 semana | Semana 10 | 📋 Planejado |

**Total**: ~10 semanas (2.5 meses) para implementação completa

---

## 💰 ESTIMATIVA DE ESFORÇO

| Componente | Story Points | Horas | Dev Semanas |
|-----------|-------------|-------|------------|
| Backend (API + BD) | 55 | 440 | 2.75 |
| Frontend Web | 85 | 680 | 4.25 |
| Testes (Unit + E2E) | 30 | 240 | 1.5 |
| Documentação | 15 | 120 | 0.75 |
| **TOTAL** | **185** | **1,480** | **9.25** |

**Para 2 desenvolvedores**: ~4.5-5 semanas  
**Para 1 desenvolvedor**: ~9-10 semanas

---

## ✅ CRITÉRIOS DE ACEITAÇÃO

### Por Funcionalidade
- [x] Código revisado e aprovado
- [x] Testes unitários: 80%+ cobertura
- [x] Testes de integração passando
- [x] Documentação de API (Swagger)
- [x] Sem vulnerabilidades (SonarQube)

### Global
- [x] 100% dos testes passando
- [x] Performance: < 2s para 90% das requisições
- [x] Uptime: 99.5%+
- [x] Documentação de usuário pronta
- [x] Treinamento de equipe realizado

---

## 🚀 PRÓXIMOS PASSOS

1. **Semana 1**: Aprovação do plano + Setup do ambiente
2. **Semana 2**: Kickoff com equipe + Prototipagem
3. **Semana 3**: Iniciar desenvolvimento em paralelo
4. **Semana 10**: Deploy em produção

---

**Versão**: 1.0  
**Data**: 2026-12-05  
**Autor**: Copilot SDK  
**Status**: 🔴 Em Revisão
