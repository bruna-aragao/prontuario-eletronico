# Plano e Checklist de Validação de Conformidade — Prontuário Eletrônico

Este checklist permite validar manualmente e de forma didática se todos os papéis (**Acesso/Autocadastro**, **Recepção**, **Médico** e **Paciente**) e os requisitos de **segurança** estão 100% conformes.

---

## 1. Preparação do Ambiente e Carga Inicial
- [ ] Encerrar qualquer instância antiga da API na porta `8080` antes de subir a versão atual (`lsof -i :8080` → `kill <PID>` ou `Ctrl + C` no terminal antigo).
- [ ] Subir a API no perfil `dev` (`./mvnw -pl api spring-boot:run -Dspring-boot.run.profiles=dev`) e confirmar no log `Started ProntuarioApplication`.
- [ ] *(Opcional — Persistência)* Se usar PostgreSQL via Docker, confirmar `docker compose ps` com status `healthy` (usando `DB_PORT=5434` caso a porta `5432` esteja em uso).
- [ ] Subir o cliente Desktop em outro terminal (`./mvnw -pl desktop compile exec:java`).
- [ ] Confirmar que a suíte automatizada passa integralmente: `./mvnw test` (sem falhas nem erros).

---

## 2. Acesso, Perfis e Autocadastro (Tela Inicial)
- [ ] Verificar a animação da onda ECG e os 3 cartões de perfil (**Sou Paciente**, **Recepção**, **Médico**).
- [ ] Confirmar que ao selecionar **Recepção** ou **Médico** o botão de autocadastro fica oculto e aparece o aviso de que colaboradores são criados pela TI.
- [ ] Selecionar **Sou Paciente**, clicar em **"Primeiro acesso? Criar conta de paciente"**, preencher os dados e validar:
  - [ ] Bloqueia campos obrigatórios vazios, data de nascimento futura ou senha curta com mensagem clara em português (sem códigos técnicos).
  - [ ] Cria a conta com sucesso e preenche automaticamente o campo de usuário para login.
- [ ] Testar login com senha errada e confirmar mensagem amigável (`401` traduzido).

---

## 3. Papel da Recepção (`bruna` / `senha123`)
- [ ] **Avatar & Navegação:** Confirmar iniciais `BR` + perfil `RECEPCAO` na sidebar e abas **Triagem & Pacientes**, **Agenda de Consultas** e **Meu Perfil & Senha**.
- [ ] **Cadastro individual:** Cadastrar um novo paciente (com ou sem login inicial) e confirmar que aparece imediatamente no seletor de pacientes.
- [ ] **Criar acesso para paciente existente:** Clicar em **"Criar acesso para já cadastrado..."** e vincular login/senha a um paciente sem conta (ex.: `Mariana Oliveira Santos`).
- [ ] **Importação CSV de pacientes:**
  - [ ] Importar `dados/pacientes.csv` e verificar que 20 pacientes brasileiros realistas são cadastrados com resumo de sucesso.
  - [ ] Importar `dados/pacientes_com_erros.csv` e conferir que o modal exibe exatamente as linhas rejeitadas e seus motivos sem travar a tela.
- [ ] **Agenda da Recepção:**
  - [ ] Selecionar `Felipe Bezerra` no seletor (usando a caixa **"Buscar por nome..."**) e agendar uma consulta futura.
  - [ ] Confirmar erro amigável ao tentar agendar data passada ou horário repetido para o mesmo paciente.
  - [ ] Selecionar um agendamento na tabela e testar **"Concluir selecionado"** e **"Cancelar selecionado"** pelos modais estilizados.
  - [ ] Clicar em **"Exportar CSV"** da agenda e confirmar geração do arquivo.
- [ ] **Edição de Perfil:** Abrir **Meu Perfil & Senha**, atualizar o nome de exibição e verificar atualização instantânea no cabeçalho e na barra lateral.
- [ ] **Segregação de Acesso:** Confirmar que a Recepção **não** possui abas de Prontuário, Sinais Vitais nem Painel de Alertas.

---

## 4. Papel do Médico (`arthur` / `senha123`)
- [ ] **Busca Rápida e Casos Iniciais:**
  - [ ] Digitar `Felipe` na busca rápida do seletor e verificar o carregamento dos dados de `Felipe Bezerra`.
  - [ ] Conferir que a faixa de alergias fica **vermelha** em `Felipe Bezerra` (`Dipirona, Poeira domiciliar`) e `Mariana Oliveira Santos` (`Penicilina, Amoxicilina`).
  - [ ] Selecionar `Carlos Eduardo Almeida` e confirmar que a faixa muda dinamicamente para **verde-petróleo** (*Alergias: Nenhuma informada*).
- [ ] **Prontuário Clínico:**
  - [ ] Clicar em **"Editar alergias / tipo"**, alterar um campo e confirmar atualização imediata do banner.
  - [ ] Selecionar um exame na tabela (ex.: `Hemograma Completo` de Felipe) e clicar em **"Baixar anexo..."** para conferir a abertura do PDF decifrado.
  - [ ] Registrar novo **Exame** anexando PDF/PNG/JPG (confirmar que sem anexo ou com arquivo inválido o sistema bloqueia).
  - [ ] Registrar nova **Receita** (ex.: `Amoxicilina` ou `Dipirona`) preenchendo uma **Nota clínica** sigilosa e verificar na tabela que a nota aparece decifrada para o médico.
  - [ ] Testar **"Gerar PDF"** e **"Exportar CSV"** do histórico.
- [ ] **Sinais Vitais, IMC e Gráfico Evolutivo:**
  - [ ] Visualizar para `Felipe Bezerra` as 3 medições históricas na tabela e alternar as abas do **`GraficoSinais`** (`FC`, `SpO₂`, `PA`, `IMC`) observando tooltips e faixas de referência.
  - [ ] Tentar enviar pressão invertida (ex.: `90` / `130`) e confirmar bloqueio amigável (*sistólica deve ser maior que diastólica*).
  - [ ] Registrar leitura alterada (ex.: SpO₂ `86`, PA `160/100`, Peso `78`, Altura `176`) e confirmar cálculo automático de IMC e disparo imediato de alertas.
  - [ ] Testar **"Importar leituras (CSV)"** usando `dados/leituras.csv` e `dados/leituras_com_erros.csv`.
- [ ] **Painel de Alertas:**
  - [ ] Confirmar que os 3 cards de **KPI** (`TOTAL DE ALERTAS`, `CRÍTICOS`, `ATENÇÃO`) e o indicador pulsante estão ativos.
  - [ ] Testar o filtro **"Mostrar só o paciente selecionado"** e o botão **"Exportar CSV"**.
- [ ] **Agenda Clínica:** Confirmar que o médico visualiza, cria, conclui e cancela agendamentos.

---

## 5. Papel do Paciente (`felipe` / `senha123` ou conta recém-criada)
- [ ] **Histórico & Receitas (Sigilo Médico):**
  - [ ] Conferir que o paciente vê seus exames, receitas e atendimentos (ex.: `Hemograma Completo`, `Losartana Potássica 50mg`, `Consulta de rotina`), **sem** a coluna nem o conteúdo das notas médicas confidenciais.
  - [ ] Baixar anexo de um exame próprio (`hemograma-felipe.pdf`).
  - [ ] Clicar em **"Gerar PDF"** e confirmar que o PDF gerado **não** expõe notas clínicas do médico.
- [ ] **Meus Sinais Vitais & Evolução:**
  - [ ] Confirmar visualização do gráfico evolutivo (`FC`, `SpO₂`, `PA`, `IMC`) e da tabela com suas medições e IMC calculado.
- [ ] **Minha Agenda (Acompanhamento + Agendamento Próprio):**
  - [ ] Conferir que o card **LEMBRETES (24H)** destaca a consulta próxima (`Cardiologia — Avaliação pressórica`).
  - [ ] Usar o formulário inferior **"Agendar minha consulta ou exame"** para marcar um novo horário futuro e vê-lo aparecer na tabela.
  - [ ] Selecionar o agendamento recém-criado e clicar em **"Cancelar meu agendamento"** confirmando o cancelamento.
- [ ] **Meu Perfil & Senha:**
  - [ ] Editar apenas o nome (ou telefone/endereço/contato de emergência), salvar sem erro e verificar atualização instantânea na barra superior/lateral.
  - [ ] Conferir o card **Resumo Clínico** exibindo tipo sanguíneo, alergias e comorbidades.
  - [ ] Testar **Alterar minha senha...** e voltar com **"Trocar usuário"**.

---

## 6. Segurança e Integridade Técnica
- [ ] Tentar acessar `/alertas` ou `/pacientes/2/historico` autenticado como `felipe` (via `curl` ou API) e confirmar bloqueio `403 Forbidden`.
- [ ] Confirmar que `.env`, chaves `*.key`, bancos `*.mv.db` e `config.bin` estão protegidos no `.gitignore` (`git status` limpo de segredos).
- [ ] Confirmar que `config.bin` em `~/.prontuario-eletronico/config.bin` salva preferências de API/usuário sem jamais gravar senhas.
