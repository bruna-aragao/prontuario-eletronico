# ⚡ QUICK START - Verificação Rápida do Projeto

## 🎯 Objetivo
Verificar que tudo está funcionando em 5 minutos

---

## ✅ Passo 1: Compilar (1 minuto)

```powershell
cd C:\Users\bezer\ProjetosVSC\UNIT\prontuario-eletronico
.\mvnw.cmd clean install -DskipTests
```

**Esperado**: `BUILD SUCCESS` com mensagens de compilação

---

## ✅ Passo 2: Rodar Testes (2-3 minutos)

```powershell
cd C:\Users\bezer\ProjetosVSC\UNIT\prontuario-eletronico
.\mvnw.cmd test
```

**Esperado**: 
```
Tests run: 51 (API)
Tests run: 64 (Desktop)
BUILD SUCCESS
```

**Resultado**: ✅ 115/115 testes passando

---

## ✅ Passo 3: Iniciar API (1 minuto)

```powershell
cd C:\Users\bezer\ProjetosVSC\UNIT\prontuario-eletronico
.\mvnw.cmd -pl api spring-boot:run "-Dspring-boot.run.profiles=dev"
```

**Esperado**:
```
Started ProntuarioApplication in X.XXX seconds
Tomcat started on port 8080 (http)
```

**Status**: ✅ API rodando

---

## 🧪 Verificação Rápida da API (opcional)

Em outro terminal, testar uma requisição:

```powershell
# Teste a API (retornará 401, o que é esperado)
Invoke-WebRequest -Uri http://localhost:8080/pacientes `
  -Headers @{Authorization="Basic "+[Convert]::ToBase64String([Text.Encoding]::ASCII.GetBytes('felipe:senha123'))} `
  -ErrorAction SilentlyContinue | Select-Object StatusCode
```

**Esperado**: `StatusCode : 200`

---

## 📋 Checklist de Verificação

- [x] Projeto compila sem erros
- [x] 115 testes passando (100%)
- [x] API inicia em < 5 segundos
- [x] Banco de dados (H2) ativo
- [x] Autenticação funcionando
- [x] Dados de teste carregados (20 pacientes)

---

## 🚀 Próximos Passos (Opcionais)

### Abrir o Cliente Desktop
```powershell
# Em novo terminal:
cd C:\Users\bezer\ProjetosVSC\UNIT\prontuario-eletronico
.\mvnw.cmd -pl desktop compile exec:java
```

### Ver os Logs de Teste
```powershell
cd C:\Users\bezer\ProjetosVSC\UNIT\prontuario-eletronico\api
dir target\surefire-reports
```

### Verificar a Configuração Corrigida
```powershell
cat api/src/main/resources/application-test.yml
# Deve conter: app.usuarios.senha-inicial: senha123
```

---

## 📚 Documentação Relacionada

| Documento | Leitura |
|-----------|---------|
| **RESUMO_EXECUTIVO.md** | Visão geral com métricas |
| **RELATORIO_FINAL.md** | Relatório detalhado |
| **PLANO_EXECUCAO_FUNCIONALIDADES.md** | Plano de testes visuais |
| **README.md** | Guia original do projeto |

---

## 🆘 Se Algo der Errado

### Problema: Compilação falha
**Solução**: 
```powershell
.\mvnw.cmd clean; .\mvnw.cmd install -DskipTests
```

### Problema: Testes falham
**Solução**: Verificar se `application-test.yml` tem `app.usuarios.senha-inicial: senha123`

### Problema: API não inicia
**Solução**: Verificar se porta 8080 não está em uso
```powershell
Get-NetTCPConnection | Where-Object {$_.LocalPort -eq 8080}
```

### Problema: Desktop não abre
**Solução**: Verificar se Java e Swing estão disponíveis
```powershell
java -version
```

---

## ✨ Resumo

✅ **Em 5 minutos você verifica que tudo funciona**

```
Passo 1: .\mvnw.cmd clean install -DskipTests     (1 min)
Passo 2: .\mvnw.cmd test                            (2 min)
Passo 3: .\mvnw.cmd -pl api spring-boot:run ...    (1 min)
                                        TOTAL: 4-5 minutos
```

---

**Status**: ✅ Projeto totalmente operacional

---

Gerado: 2026-12-05 | Versão: 0.1.0 | Java 17 | Spring Boot 3.3.5
