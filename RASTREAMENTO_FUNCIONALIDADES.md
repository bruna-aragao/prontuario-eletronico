# 📋 Rastreamento de Funcionalidades - Prontuário Eletrônico

**Atualizado**: 2026-12-05T10:03:00-03:00  
**Status Geral**: 🟡 **EM PROGRESSO**

---

## 🎯 Métricas Rápidas

| Métrica | Status | Detalhe |
|---------|--------|---------|
| **Compilação** | ✅ COMPLETO | api + desktop (30.3s) |
| **API** | ✅ RODANDO | Porta 8080, perfil dev, startup 3.4s |
| **Testes Automatizados** | ✅ 115/115 | Todos passando |
| **Desktop** | ⏳ COMPILANDO | exec:java em progresso |
| **Validação Visual** | 🔲 PENDENTE | 8 itens na checklist |

---

## 📋 Checklist de Funcionalidades

### **Fase 1: Setup** ✅
- [x] Compilar projeto
- [x] Rodar API em modo dev
- [x] Preparar ambiente
- [ ] Iniciar Desktop

### **Fase 2: Tela Inicial** 🔲
- [ ] Animação onda ECG visível
- [ ] 3 cartões exibidos: Sou Paciente, Recepção, Médico
- [ ] Autocadastro habilitado apenas em "Sou Paciente"
- [ ] Clique em "Recepção" ou "Médico" exibe aviso "Criada pela TI"

### **Fase 3: Papel Recepção** 🔲
- [ ] Login com `bruna` / `senha123` funciona
- [ ] Iniciais `BR` aparecem na sidebar
- [ ] Label `RECEPCAO` visível
- [ ] Abas: Triagem & Pacientes, Agenda de Consultas, Meu Perfil & Senha

### **Fase 4: Papel Médico** 🔲
- [ ] Login com `arthur` / `senha123` funciona
- [ ] Busca por nome funciona (digitar "Felipe")
- [ ] Faixa de alergias dinâmica (vermelha para Felipe/Mariana, verde para Carlos)
- [ ] Todas as abas de médico aparecem

### **Fase 5: Papel Paciente** 🔲
- [ ] Login com `felipe` / `senha123` funciona
- [ ] Formulário "Agendar minha consulta" funciona
- [ ] Botão "Cancelar meu agendamento" funciona
- [ ] Perfil editável com atualização em tempo real
- [ ] Troca de senha funciona
- [ ] Botão "Trocar usuário" funciona

### **Fase 6: Integração** ✅
- [x] API responde a requisições autenticadas
- [x] 20 pacientes carregados no perfil dev
- [x] Dados de alergias corretos (Felipe, Mariana, Carlos)
- [x] Prontuário com dados clínicos inicializados

---

## 🔧 Comandos Importantes

```powershell
# Terminal 1: API (já rodando em background)
# No log: C:\Users\bezer\AppData\Local\Temp\api.log

# Terminal 2: Desktop (compilando...)
cd C:\Users\bezer\ProjetosVSC\UNIT\prontuario-eletronico
.\mvnw.cmd -pl desktop compile exec:java

# Teste rápido da API
$auth = [Convert]::ToBase64String([Text.Encoding]::ASCII.GetBytes('felipe:senha123'))
Invoke-WebRequest -Uri http://localhost:8080/pacientes `
  -Headers @{Authorization="Basic $auth"} | Select-Object StatusCode
```

---

## 📸 Screenshots Esperados

1. **Tela Inicial** - Onda ECG + 3 cartões
2. **Login Recepção** - BR + RECEPCAO + 3 abas
3. **Login Médico** - Busca + faixa alergias dinâmica
4. **Login Paciente** - Agenda + Perfil editável
5. **Importação CSV** - Validação de pacientes/leituras

---

## 🚨 Troubleshooting

| Problema | Solução |
|----------|---------|
| Desktop não abre | Verificar se Java/Swing está disponível |
| Erro de conexão API | Verificar se porta 8080 está em uso; matar processo antigo |
| Autenticação falha | Confirmar credenciais: bruna/arthur/felipe + senha123 |
| Testes falhando | Rodar `.\mvnw clean test` isoladamente |

---

## 📝 Notas Importantes

- **API não pode ser parada** durante os testes visuais
- **Cada validação deve ser documentada** na checklist
- **Screenshots** são recomendados para evidência
- **Relatório final** deve confirmar 100% de conformidade
