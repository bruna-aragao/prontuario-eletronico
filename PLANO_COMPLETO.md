# 🚀 PLANO COMPLETO - Implementação de 15+ Funcionalidades

**Branch**: `feat/recepcao-fase1-dados-paciente`  
**Status**: 72/72 testes passando ✅ | **Commits**: 1 (Filtros Avançados)

---

## ✅ IMPLEMENTADAS HOJE

### **Task 1.1 - Filtros Avançados** ✅ 
- Commit: f6a429c
- PacienteSpecification com 8 filtros (nome, cpf, sus, data, cidade, estado, telefone, email)
- Endpoint: `GET /pacientes/filtro?nome=&cpf=&sus=&dataNascimentoInicio=&dataNascimentoFim=&cidade=&estado=&telefone=&email=`
- 8 testes unitários implementados
- Resultado: **72/72 testes passando**

---

## 📋 PRÓXIMAS TAREFAS

### **FÁCEIS (Semana 1)**:
- [ ] **1.2** Listar Pacientes com Paginação - GET `/pacientes?page=0&size=10&sort=nome,asc`
- [ ] **1.3** Editar Dados do Usuário - PUT `/usuarios/{id}` (perfil)
- [ ] **1.4** Ver Dados do Paciente - GET `/pacientes/{id}` (autorização por perfil)

### **MÉDIAS (Semana 2)**:
- [ ] **2.1** Fila de Espera - GET `/fila-espera` + PUT `/fila-espera/{id}/chamar` (notificação)
- [ ] **2.2** Separar por Perfil de Médico - GET `/consultas?medico={id}`
- [ ] **2.3** Marcar Consulta - POST `/agendamentos` (com triagem_id)

### **COMPLEXAS (Semana 3-4)**:
- [ ] **3.1** Gerador de Relatório - POST `/relatorios` (iText 7, PDF)
- [ ] **3.2** Gerador de Receita - POST `/receitas` (iText 7, PDF)
- [ ] **4.1** Altera Senha Obrigatória - 1º login force change
- [ ] **4.2** Regras de Senha - Validações + "Esqueci Senha"
- [ ] **4.3** Perfil de Admin - Nova role + endpoints
- [ ] **5.1** Notificações - Campo notification para todos perfis

### **FRONTEND (Semana 4-5)**:
- [ ] 6.1 Setup React + MUI + Routing
- [ ] 6.2 Login/Cadastro
- [ ] 6.3 Dashboard Recepção
- [ ] 6.4 Triagem Form
- [ ] 6.5 Integração API

---

## 🎯 PRÓXIMO PASSO: Task 1.2 - Listar Pacientes com Paginação

**O que fazer:**
1. Adicionar `PagingAndSortingRepository` em `PacienteRepository`
2. Atualizar `PacienteService.listar()` para retornar `Page<PacienteResponse>`
3. Atualizar `PacienteController.listar()` com `@RequestParam Pageable pageable`
4. Endpoint: `GET /pacientes?page=0&size=10&sort=nome,asc`
5. Testes: 5+ cenários (paginação, sort, default size)

**Tempo estimado**: 30 minutos

---

## 📊 PROGRESSO GERAL

| Tarefa | Status | Testes | Commit |
|--------|--------|--------|--------|
| **1.1 Filtros** | ✅ | 8 | f6a429c |
| **1.2 Listar** | ⏳ | - | - |
| 1.3 Editar | 🔘 | - | - |
| 1.4 Ver | 🔘 | - | - |
| 2.1 Fila | 🔘 | - | - |
| 2.2 Médico | 🔘 | - | - |
| 2.3 Marcar | 🔘 | - | - |
| 3.1 Relatório | 🔘 | - | - |
| 3.2 Receita | 🔘 | - | - |
| 4.1 Senha Obrig | 🔘 | - | - |
| 4.2 Senha Rules | 🔘 | - | - |
| 4.3 Admin | 🔘 | - | - |
| 5.1 Notificações | 🔘 | - | - |

**Total: 1/13 Concluído (7.7%)**

---

## 💡 DECISÕES DE DESIGN

### 1. Specification Pattern para Filtros
- ✅ Usar `JpaSpecificationExecutor` em vez de Query DSL
- Vantagem: Menos dependências, mais legível
- Exemplo: `PacienteSpecification.comNome("João").and(comEstado("SP"))`

### 2. Paginação com Spring Data
- ✅ Usar `Pageable` ao invés de custom pagination
- Vantagem: Suporte a sort automático, offset/limit padrão
- Exemplo: `GET /pacientes?page=0&size=10&sort=nome,asc`

### 3. DTOs com Sobrecarga
- ✅ Manter `PacienteResponse` como record (imutável)
- Vantagem: Type-safe, Null-safe com record components

