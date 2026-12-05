# 🚀 PLANO COMPLETO - Implementação de 15+ Funcionalidades

**Branch**: `feat/recepcao-fase1-dados-paciente`  
**Status**: 64/64 testes passando ✅

---

## 📋 FUNCIONALIDADES A IMPLEMENTAR

### **FASE 1: Backend - Recepção (Semana 1-2)**

#### ✅ Já Implementadas:
1. ✅ Dados expandidos do Paciente (CPF, SUS, Endereço)
2. ✅ Entidade Triagem com pré-sintomas
3. ✅ Endpoints REST da Triagem

#### 📌 A Fazer (Ordem de Dificuldade):

**FÁCEIS (Dia 1-2):**
- [ ] **1.1** Filtros Avançados - GET `/pacientes?nome=&cpf=&especialidade=&medico=`
- [ ] **1.2** Visualizar todos os Pacientes - GET `/pacientes` com paginação
- [ ] **1.3** Editar Dados do Usuário - PUT `/usuarios/{id}` (perfil)
- [ ] **1.4** Ver Dados do Paciente - GET `/pacientes/{id}` completo

**MÉDIAS (Dia 3-4):**
- [ ] **2.1** Fila de Espera - GET `/fila-espera` + PUT `/fila-espera/{id}/chamar`
- [ ] **2.2** Separar por Perfil de Médico - GET `/consultas?medico={id}`
- [ ] **2.3** Marcar Consulta - POST `/agendamentos` com triagem_id

**COMPLEXAS (Dia 5-7):**
- [ ] **3.1** Gerador de Relatório - POST `/relatorios` (iText 7)
- [ ] **3.2** Gerador de Receita - POST `/receitas` (iText 7)
- [ ] **4.1** Autenticação - Altera Senha Obrigatória no 1º login
- [ ] **4.2** Regras de Senha - Validação complexa + Campo "Esqueci Senha"
- [ ] **4.3** Perfil de Administrador - Nova role + endpoints admin
- [ ] **5.1** Notificações - Campo de notificação para todos perfis

### **FASE 2: Frontend - React (Semana 3+)**
- [ ] 6.1 Setup React + MUI + Routing
- [ ] 6.2 Telas de Login/Cadastro
- [ ] 6.3 Dashboard Recepção
- [ ] 6.4 Formulário de Triagem
- [ ] 6.5 Integração com Backend

---

## 🛠️ COMO EXECUTAR

### Ordem Recomendada:

```
HOJE (Dia 1):
├─ 1.1 Filtros Avançados
├─ 1.2 Listar Pacientes
└─ 1.3 Editar Usuário

AMANHÃ (Dia 2):
├─ 1.4 Ver Paciente
├─ 2.1 Fila de Espera
└─ 2.2 Separar por Médico

DIA 3:
├─ 2.3 Marcar Consulta
├─ 3.1 Relatório
└─ 3.2 Receita

DIA 4-5:
├─ 4.1 Altera Senha Obrigatória
├─ 4.2 Regras de Senha
└─ 4.3 Perfil Admin

DIA 6-7:
└─ 5.1 Notificações
```

---

## 📊 PROGRESSO

| Tarefa | Status | % | Commits |
|--------|--------|---|---------|
| 1.1 Filtros | ⏳ Em Progresso | 0% | - |
| 1.2 Listar | ⏳ Próximo | 0% | - |
| 1.3 Editar | 🔘 Pendente | 0% | - |
| 1.4 Ver | 🔘 Pendente | 0% | - |
| 2.1 Fila | 🔘 Pendente | 0% | - |
| 2.2 Médico | 🔘 Pendente | 0% | - |
| 2.3 Marcar | 🔘 Pendente | 0% | - |
| 3.1 Relatório | 🔘 Pendente | 0% | - |
| 3.2 Receita | 🔘 Pendente | 0% | - |
| 4.1 Senha Obrig | 🔘 Pendente | 0% | - |
| 4.2 Senha Rules | 🔘 Pendente | 0% | - |
| 4.3 Admin | 🔘 Pendente | 0% | - |
| 5.1 Notificações | 🔘 Pendente | 0% | - |

---

## 🎯 Próximo Passo

**Executar**: Task 1.1 - Filtros Avançados
- Implementar Spring Data JPA Specifications
- Suporte a querystring: `?nome=&cpf=&especialidade=&medico=&dataInicio=&dataFim=`
- Testes unitários com 5+ cenários

