# Plano de Execução — Completar Checklist de Funcionalidades

**Data**: 2026-12-05  
**Status da API**: ✅ RODANDO na porta 8080  
**Próximo passo**: Executar cliente Desktop e validar itens visuais

---

## 📋 Resumo da Checklist

A checklist em `CHECKLIST_TESTES_CONFORMIDADE.md` tem **13 itens com `[ ]`** (não marcados):

### ✅ Já Validados Automaticamente (115/115 testes passando)
- Preparação e carga inicial
- Autocadastro de paciente
- Login e autenticação
- Papel da Recepção (cadastro, importação CSV, agenda)
- Papel do Médico (prontuário, sinais vitais, alertas, PDF)
- Papel do Paciente (histórico, sigilo médico, agenda)
- Segurança e segregação de acesso

### 🔲 Itens Pendentes (Requerem Validação Visual Desktop)

| # | Categoria | Item | Descrição |
|---|-----------|------|-----------|
| 1 | Preparação | Encerrar instância antiga | Matar PID 49086 se houver |
| 2 | Setup Desktop | Iniciar cliente | `./mvnw -pl desktop compile exec:java` |
| 3 | Tela Inicial | Animação ECG + cartões | Verificar onda, 3 perfis, cores |
| 4 | Tela Inicial | Autocadastro vs Recepção/Médico | Confirmar botões ocultos e aviso TI |
| 5 | Recepção | Iniciais + abas | Verificar `BR` + `RECEPCAO` na sidebar |
| 6 | Prontuário | Buscar + alergias dinâmicas | Digitar `Felipe`, verificar faixa vermelha/verde |
| 7 | Agenda Paciente | Formulário + cancelamento | Testar agendar e cancelar próprio agendamento |
| 8 | Perfil Paciente | Atualização visual | Conferir atualização cabeçalho/sidebar + troca de senha |

---

## 🚀 Próximos Passos

### Fase 1: Setup (5 min)
1. **Verificar processo antigo**
   ```powershell
   Get-Process | Where-Object {$_.Name -like "*java*"}
   ```
   - Se houver processo na porta 8080 diferente do PID atual, encerrar: `Stop-Process -Id <PID>`

2. **Iniciar Desktop** (em novo terminal/janela)
   ```powershell
   cd C:\Users\bezer\ProjetosVSC\UNIT\prontuario-eletronico
   .\mvnw.cmd -pl desktop compile exec:java
   ```

### Fase 2: Validação Visual (20-30 min)
Execute cada item da checklist pendente:

#### 2.1 Tela Inicial
- [ ] Conferir animação da onda ECG
- [ ] Verificar 3 cartões: **Sou Paciente**, **Recepção**, **Médico**
- [ ] Clicar em **Recepção**: botão autocadastro desaparece, aviso "Criada pela TI" aparece
- [ ] Clicar em **Médico**: idem

#### 2.2 Login Recepção (`bruna` / `senha123`)
- [ ] Verificar iniciais `BR` + label `RECEPCAO` na sidebar
- [ ] Confirmar abas: **Triagem & Pacientes**, **Agenda de Consultas**, **Meu Perfil & Senha**

#### 2.3 Login Médico (`arthur` / `senha123`)
- [ ] Buscar `Felipe` na barra de busca
- [ ] Verificar faixa de alergias: **VERMELHA** (Felipe tem alergias)
- [ ] Buscar `Mariana`: faixa **VERMELHA** (tem alergias)
- [ ] Buscar `Carlos`: faixa **VERDE-PETRÓLEO** (sem alergias)

#### 2.4 Login Paciente (`felipe` / `senha123`)
- [ ] Abrir **Minha Agenda**
- [ ] Clique em **"Agendar minha consulta ou exame"**
- [ ] Preencher e submeter → verificar agendamento criado
- [ ] Clicar em **"Cancelar meu agendamento"** → verificar cancelamento

#### 2.5 Perfil do Paciente
- [ ] Abrir **Meu Perfil & Senha**
- [ ] Editar `nomeExibicao`
- [ ] Verificar atualização no cabeçalho/sidebar em tempo real
- [ ] Testar alterar senha
- [ ] Testar botão **"Trocar usuário"**

---

## 📊 Critério de Sucesso

✅ **Completo** quando:
1. API está rodando (porta 8080)
2. Desktop abre e conecta na API
3. Todos os 8 itens visuais são validados e marcados com `[x]`
4. Nenhuma exceção ou erro aparece nos logs

---

## 🎯 Outputs Esperados

- [ ] Screenshot de cada tela principal (Inicial, Recepção, Médico, Paciente)
- [ ] Atualização da checklist com todos os `[ ]` → `[x]`
- [ ] Relatório final confirmando 100% de conformidade

---

## 📝 Notas
- A API deve **permanecer ligada** durante toda a validação
- Se Desktop der erro de conexão, verificar se a API está realmente rodando
- Se algum item falhar, registrar o erro exato e a tela onde ocorreu
