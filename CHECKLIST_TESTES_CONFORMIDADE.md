# Plano e Checklist de Validação de Conformidade — Prontuário Eletrônico

Este checklist registra a validação real dos papéis (**Acesso/Autocadastro**, **Recepção**, **Médico** e **Paciente**), integrações e **segurança**.  
Itens marcados com **`[x]`** foram comprovados por execução real nesta sessão (`./mvnw test` com 115/115 testes, API `dev` ao vivo na porta `8089`, importação real dos CSVs em `dados/`, inspeção de `config.bin`/`.gitignore` e Docker PostgreSQL). Itens com **`[ ]`** dependem apenas de você abrir a janela Desktop para conferência visual/mouse.

---

## 1. Preparação do Ambiente e Carga Inicial
- [ ] Encerrar a instância antiga na porta `8080` (`PID 49086`, iniciada às `14:43` antes do último commit) antes de subir a versão atual (`kill 49086`).
- [x] Subir a API no perfil `dev` (`Started ProntuarioApplication` validado ao vivo na porta `8089` com 20 pacientes reais e casos clínicos).
- [x] *(Opcional — Persistência)* PostgreSQL 16 via Docker validado com status `Healthy` usando `DB_PORT=5434` (pois `5432` estava em uso por outro container no seu Mac).
- [ ] Subir o cliente Desktop em outro terminal (`./mvnw -pl desktop compile exec:java`) para inspeção visual.
- [x] Suíte automatizada integral aprovada: **`./mvnw test` → `115 / 115` testes (`51` API + `64` Desktop, `0` falhas)**.

---

## 2. Acesso, Perfis e Autocadastro (Tela Inicial)
- [ ] *(Visual Swing)* Conferir na tela a animação da onda ECG e os 3 cartões de perfil (**Sou Paciente**, **Recepção**, **Médico**).
- [ ] *(Visual Swing)* Confirmar ao clicar em **Recepção** ou **Médico** que o botão de autocadastro oculta e exibe o aviso de criação pela TI.
- [x] Autocadastro exclusivo de paciente (`POST /auth/registrar-paciente` validado ao vivo):
  - [x] Bloqueia campos obrigatórios vazios, data de nascimento futura ou senha curta (`400`, mensagens claras em português).
  - [x] Cria a conta com sucesso restrita ao perfil `PACIENTE` (`201`).
- [x] Login com senha errada retorna `401` na API e `ApiClientTest` comprova tradução amigável em português no Desktop.

---

## 3. Papel da Recepção (`bruna` / `senha123`)
- [ ] *(Visual Swing)* Conferir iniciais `BR` + `RECEPCAO` na sidebar e abas **Triagem & Pacientes**, **Agenda de Consultas** e **Meu Perfil & Senha**.
- [x] **Cadastro individual:** Recepção cadastra novo paciente (`POST /pacientes`) e impede vincular login pertencente à equipe (`400`).
- [x] **Criar acesso para paciente existente:** Vinculado acesso para `Mariana Oliveira Santos` via `POST /usuarios` (`201`).
- [x] **Importação CSV de pacientes (validado com os arquivos reais):**
  - [x] `dados/pacientes.csv` → `20` válidos, `0` rejeitados (20 nomes brasileiros reais).
  - [x] `dados/pacientes_com_erros.csv` → `2` válidos, `5` rejeitados com número da linha e motivo.
- [x] **Agenda da Recepção:**
  - [x] Agendamento futuro criado para `Felipe Bezerra` (`201`); horário repetido e data passada bloqueados (`400`).
  - [x] Conclusão (`PATCH /agendamentos/{id}/concluir` → `CONCLUIDO`) e cancelamento (`PATCH /agendamentos/{id}/cancelar` → `CANCELADO`) validados; exportação CSV (`ExportadorAgenda`) validada em teste.
- [x] **Edição de Perfil (`PUT /me`):** validada na API; *(conferência visual da atualização em tempo real na barra lateral/cabeçalho pendente ao abrir Swing)*.
- [x] **Segregação de Acesso:** Recepção bloqueada (`403`) em prontuário, sinais vitais e painel de alertas.

---

## 4. Papel do Médico (`arthur` / `senha123`)
- [x] **Casos Clínicos Reais na Carga Inicial:**
  - [x] `Felipe Bezerra` possui alergias (`Dipirona, Poeira domiciliar`), `Mariana Oliveira Santos` possui alergias (`Penicilina, Amoxicilina`) e `Carlos Eduardo Almeida` não possui alergias (`alergias = null`).
  - [ ] *(Visual Swing)* Digitar `Felipe` em **"Buscar por nome..."** e confirmar na tela a mudança dinâmica da faixa de alergias (vermelha em Felipe/Mariana vs verde-petróleo em Carlos).
- [x] **Prontuário Clínico:**
  - [x] Edição de alergias/tipo sanguíneo/comorbidades (`PUT /pacientes/{id}/dados-clinicos`) validada.
  - [x] Download do anexo PDF decifrado (`hemograma-felipe.pdf` começa com `%PDF-1.4`).
  - [x] Exame sem anexo ou inválido bloqueado (`400`); receita com nota sigilosa salva (`201`) e lida decifrada apenas pelo médico.
  - [x] Geração de PDF (`ExportadorPdf`) e exportação CSV (`ExportadorHistorico`) validadas em testes unitários.
- [x] **Sinais Vitais, IMC e Gráfico Evolutivo:**
  - [x] `Felipe Bezerra` retorna histórico de medições com PA e IMC calculado pela API; *(alternar visualmente abas de `GraficoSinais` no Swing pendente)*.
  - [x] Pressão invertida (`90/130`) bloqueada com mensagem clara (`400`).
  - [x] Leitura alterada (`SpO2 86`, `PA 160/100`) gera alertas imediatos (`LIMITES_VITAIS` e `PRESSAO_ARTERIAL`).
  - [x] Importação CSV de leituras: `dados/leituras.csv` (`100` válidas, `0` rejeitadas), `dados/leituras_com_erros.csv` (`1` válida, `4` rejeitadas) e formato estendido de 9 colunas validado em `ImportadoresTest`.
- [x] **Painel de Alertas:** lista alertas ativos pela API (`GET /alertas`) e exporta CSV (`ExportadorAlertas`); *(conferir visualmente os 3 KPIs e indicador pulsante no Swing)*.
- [x] **Agenda Clínica:** médico agenda, conclui e cancela agendamentos pela API.

---

## 5. Papel do Paciente (`felipe` / `senha123` ou autocadastro)
- [x] **Histórico & Receitas (Sigilo Médico):**
  - [x] Paciente lê exames, receitas e atendimentos próprios **sem** exposição de notas médicas sigilosas.
  - [x] Download de exame próprio (`GET /pacientes/{id}/registros/{regId}/anexo`) validado.
  - [x] `ExportadorPdf` validado com `incluirNotas=false` garantindo omissão de notas médicas no PDF do paciente.
- [x] **Meus Sinais Vitais & Evolução:** endpoint `GET /pacientes/{id}/sinais` retorna medições e IMC do próprio paciente; *(conferir gráfico visualmente no Swing)*.
- [x] **Minha Agenda (Acompanhamento + Agendamento Próprio):**
  - [x] Consulta de `Cardiologia — Avaliação pressórica` nas próximas 24h retornada em `GET /agendamentos` (alimenta `LEMBRETES (24H)`).
  - [x] Agendamento próprio (`POST /agendamentos`) e cancelamento próprio (`PATCH /agendamentos/{id}/cancelar`) validados ao vivo com `felipe`.
  - [ ] *(Visual Swing)* Usar o formulário **"Agendar minha consulta ou exame"** e o botão **"Cancelar meu agendamento"** na janela.
- [x] **Meu Perfil & Senha:**
  - [x] Edição enviando apenas `nomeExibicao` via `PUT /me` retorna `200` mantendo tipo sanguíneo, alergias e comorbidades no resumo clínico.
  - [ ] *(Visual Swing)* Conferir visualmente atualização no cabeçalho/sidebar, alteração de senha e botão **"Trocar usuário"**.

---

## 6. Segurança e Integridade Técnica
- [x] Paciente (`felipe`) bloqueado com `403 Forbidden` ao tentar acessar `/alertas`, prontuário de outro paciente ou agendar/cancelar para terceiro.
- [x] `.gitignore` confirmado com `git check-ignore` protegendo `.env`, `*.key`, `*.pem`, `*.mv.db`, `*.bin`, `target/` e `logs/`.
- [x] `~/.prontuario-eletronico/config.bin` inspecionado: cabeçalho binário `PRCF` (`43 bytes`) e nenhuma senha gravada.
