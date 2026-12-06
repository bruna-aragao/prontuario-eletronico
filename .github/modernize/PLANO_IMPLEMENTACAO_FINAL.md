# 🚀 Plano de Implementação Final - Prontuário Eletrônico

**Data**: 2026-12-05  
**Status**: Iniciando implementação das 8 funcionalidades pendentes  
**Meta**: 100% de conformidade até final da sessão

---

## 📋 Funcionalidades Pendentes (Prioridade)

### 🔴 **ALTA PRIORIDADE** (Críticas para MVP)

| ID | Funcionalidade | Descrição | Estimado | Status |
|----|----------------|-----------|----------|--------|
| R2 | Pré-Triagem | Recepção registra sintomas, histórico, medicações do paciente | 2h | ⏳ Iniciando |
| R3 | Marcar Consulta | Paciente/Recepção agenda consulta com disponibilidade do médico | 2h | 🔘 Pendente |
| R7 | Triagem - Chamar | Interface para chamar paciente + notificação em tempo real | 1.5h | 🔘 Pendente |
| M2 | Dados Completos | Médico visualiza pré-triagem + histórico clínico completo | 1.5h | 🔘 Pendente |

### 🟡 **MÉDIA PRIORIDADE** (Importantes, não bloqueantes)

| ID | Funcionalidade | Descrição | Estimado | Status |
|----|----------------|-----------|----------|--------|
| R4 | Editar Dados | Atualizar endereço, dados SUS, contato de emergência | 1h | 🔘 Pendente |
| R6 | Filtros Avançados | Agenda com filtro por data, especialidade, médico, status | 1.5h | 🔘 Pendente |
| M3 | Gerador Relatório | PDF com diagnóstico, recomendações, assinado | 2h | 🔘 Pendente |
| M4 | Gerador Receita | PDF com medicamentos, posologia, assinado | 1.5h | 🔘 Pendente |

---

## 🎯 Cronograma de Execução

### **Fase 1: Backend - Pré-Triagem (2h)**
- [ ] Criar entidade `TriagemRecepcionista`
- [ ] Endpoints CRUD em `TriagemController`
- [ ] Validações e testes
- [ ] Integração com `Agendamento`

### **Fase 2: Backend - Marcar Consulta (2h)**
- [ ] Validar disponibilidade do médico
- [ ] Criar/Atualizar agendamentos
- [ ] Regras de negócio (conflitos, especialidade)
- [ ] Testes de agendamento

### **Fase 3: Backend - Triagem e Dados (2.5h)**
- [ ] Endpoints para chamar paciente (notificação)
- [ ] API de dados completos (pré-triagem + histórico)
- [ ] Edição de dados do paciente
- [ ] Filtros avançados de agenda

### **Fase 4: Backend - Gerador PDF (3.5h)**
- [ ] Integrar iText 7
- [ ] Template de Relatório
- [ ] Template de Receita
- [ ] Assinatura digital (simulada)

### **Fase 5: Testes & Validação (1.5h)**
- [ ] Testes unitários para novas entidades
- [ ] Testes de integração para APIs
- [ ] Testes e2e do fluxo completo
- [ ] Compilação e todos os testes passando

---

## 🔧 Implementação Detalhada

### **R2: Pré-Triagem com Sintomas**

**Novas Classes:**
```
model/
  ├── Triagem.java (entidade JPA)
  ├── SintomaTriagem.java (relação M2M)
  └── TipoSintoma.enum
  
repository/
  └── TriagemRepository.java

dto/
  ├── TriagemRequest.java
  └── TriagemResponse.java

controller/
  └── TriagemController.java

service/
  └── TriagemService.java
```

**Campos de Triagem:**
- `id` (PK)
- `agendamentoId` (FK) - qual consulta esta triagem prepara
- `dataRegistro` (LocalDateTime)
- `responsavel` (String - login da recepção)
- `queixa_principal` (String, 200 chars)
- `sintomas` (List<SintomaTriagem>) - checkboxes
- `medicacoes_atuais` (String, 500 chars)
- `alergias_reportadas` (String, 300 chars)
- `historico_medico` (String, 500 chars)
- `status` (TRIADA, EM_ATENDIMENTO, FINALIZADA)

---

### **R3: Marcar Consulta**

**Validações:**
- ✅ Paciente não pode ter 2 consultas no mesmo horário
- ✅ Médico especialista deve ter compatibilidade
- ✅ Não agendar passado
- ✅ Horário dentro do funcionamento (8-17h)

**Novas Rotas:**
- `POST /agendamentos` - Criar agendamento
- `PUT /agendamentos/{id}` - Remarcar
- `PATCH /agendamentos/{id}/cancelar` - Cancelar

---

### **R7: Triagem - Chamar Paciente**

**Implementação:**
- `PATCH /triagens/{id}/chamar` - Marca como "chamada"
- Resposta inclui notificação ID para o paciente
- Integração com sistema de notificações

---

### **M2: Ver Dados Completos**

**Rota:**
- `GET /pacientes/{id}/completo` - retorna Triagem + Histórico + Sinais

---

### **R4: Editar Dados do Paciente**

**Rota:**
- `PUT /pacientes/{id}` - atualiza endereço, SUS, contato

---

### **R6: Filtros Avançados**

**Query Params:**
- `GET /agendamentos?data_inicio=X&data_fim=Y&especialidade=Z&medico=W&status=A`

---

### **M3 & M4: Geradores PDF**

**Dependência:** Adicionar iText 7
```xml
<dependency>
    <groupId>com.itextpdf</groupId>
    <artifactId>itext-core</artifactId>
    <version>8.0.1</version>
</dependency>
```

**Rotas:**
- `GET /relatorios/triagem/{id}` - Relatório da triagem
- `GET /relatorios/paciente/{id}` - Resumo geral do paciente
- `GET /receitas/{id}` - Receita em PDF

---

## ✅ Critérios de Sucesso

1. **Compilação**: `mvn clean compile` - SUCCESS
2. **Testes**: `mvn clean test` - 100% passando (target 90+ testes)
3. **API**: Rodar em modo dev - Sem erros de startup
4. **Funcionalidades**: Cada uma implementada conforme especificação
5. **Integração**: Fluxo completo funciona ponta a ponta

---

## 🎯 Próximas Ações

1. ✅ Criar branch `feat/fase2-funcionalidades-completas`
2. ✅ Implementar R2 (Triagem)
3. ✅ Implementar R3 (Marcar Consulta)
4. ✅ Implementar R7, M2, R4, R6 (APIs complementares)
5. ✅ Implementar M3, M4 (Geradores PDF)
6. ✅ Executar testes e validar
7. ✅ Merge e criar checkpoint final

---

## 📊 Status de Progresso

```
████████░░ 80% Funcionalidades Implementadas
████░░░░░░ 40% Testes Passando
████████░░ 80% Backend Pronto
██░░░░░░░░ 20% Frontend Pronto
█░░░░░░░░░ 10% Documentação Final
```

**ETA Conclusão**: 2 horas a partir de agora (11:00 + 2h = 13:00)
