# Guia de Apresentação — Prontuário Eletrônico e Apoio Clínico

Este documento resume a arquitetura, as bibliotecas, a segurança e um roteiro prático para você apresentar o sistema hoje com segurança e clareza.

---

## 1. Visão Geral do Sistema (Explicação Simples)

O **Prontuário Eletrônico** é um sistema **cliente-servidor** dividido em dois módulos independentes:
1. **Servidor REST (`api/`):** concentra todas as regras de negócio, autenticação, permissões por perfil, criptografia de notas/exames, cálculo de alertas clínicos e gravação no banco de dados.
2. **Aplicativo Desktop (`desktop/`):** é a interface gráfica que o usuário utiliza. Ele **nunca acessa o banco diretamente**; toda operação passa pela API via requisições HTTP autenticadas em JSON (e multipart para anexos).

---

## 2. Bibliotecas e Tecnologias Utilizadas

### Backend (`api/`)
* **Java 17 LTS + Spring Boot 3.3.5:** base moderna e padronizada do servidor REST.
* **Spring Web:** criação dos endpoints REST (`/me`, `/auth/registrar-paciente`, `/pacientes`, `/sinais`, `/alertas`, `/agendamentos`).
* **Spring Data JPA + Hibernate:** mapeamento objeto-relacional seguro (previne SQL Injection usando queries parametrizadas).
* **Spring Security:** autenticação **HTTP Basic Stateless**, controle de acesso por perfil (`RECEPCAO`, `MEDICO`, `PACIENTE`), senhas com hash **BCrypt**, headers de proteção HTTP e filtro **Rate Limiting** contra força bruta.
* **Bean Validation (`jakarta.validation`):** validação automática de campos obrigatórios, datas e limites fisiológicos.
* **Criptografia Nativa Java (`javax.crypto` — AES-256/GCM):** cifra notas clínicas e arquivos de exames (`PDF`, `PNG`, `JPG`) no banco usando IV aleatório de 12 bytes e tag de autenticidade GCM.
* **PostgreSQL 16 (Docker Compose) e H2 Database:** banco persistente em produção e banco em memória para execução rápida (`dev`) e testes automatizados.
* **JUnit 5 + MockMvc:** testes unitários, de integração, persistência e fluxo ponta a ponta (E2E).

### Cliente Desktop (`desktop/`)
* **Java 17 + Swing + FlatLaf 3.5.2 (`com.formdev:flatlaf`):** interface visual moderna com cantos arredondados, *placeholders*, botão de mostrar/ocultar senha, sidebar com cartão de perfil/iniciais, KPIs e transições animadas (`Animacoes.java` com onda ECG no login, indicador pulsante e hover suave).
* **Gráfico Clínico Nativo (`GraficoSinais.java` em Java2D):** evolução interativa de Frequência Cardíaca, SpO₂, Pressão Arterial e IMC com faixa de referência fisiológica e tooltip ao passar o mouse.
* **Java 11+ `HttpClient` (`java.net.http`):** comunicação HTTP assíncrona executada em `SwingWorker` para nunca travar a tela.
* **Jackson Databind (`2.17.2`):** serialização e desserialização JSON segura.
* **Manipulação de Arquivos (Texto CSV + PDF 1.4 + Binário `config.bin`):** importação de pacientes e leituras CSV (suportando também PA/peso/altura) com relatório de linhas rejeitadas, exportação CSV em UTF-8 com BOM protegida contra *CSV Formula Injection*, geração de receitas/documentos clínicos em PDF (`ExportadorPdf.java`) e arquivo binário atômico `~/.prontuario-eletronico/config.bin` com *magic number* `PRCF` (nunca salva senhas).

---

## 3. Destaques de Segurança para Mencionar na Apresentação

1. **Segregação Estrita de Perfis (Zero Escalação de Privilégio):** Recepção não vê prontuário, notas nem alertas; Paciente vê apenas o próprio histórico, receitas, sinais e agenda (nunca notas confidenciais nem dados de outro paciente); autocadastro público só cria perfil `PACIENTE`.
2. **Notas e Exames Cifrados em AES-256/GCM:** Mesmo quem abrir o banco de dados diretamente não consegue ler notas clínicas nem abrir PDFs/imagens sem a `CRYPTO_KEY`.
3. **Validação Real de Arquivos (Magic Bytes):** Anexos são conferidos pelos bytes iniciais reais do arquivo (`%PDF-`, assinatura PNG/JPG), não apenas pela extensão `.pdf`.
4. **Proteção contra CSV Injection e Força Bruta:** Fórmulas maliciosas em exportações CSV são neutralizadas e tentativas repetidas de login/cadastro são limitadas por IP.

---

## 4. Roteiro Sugerido de Apresentação (5 Minutos)

1. **Abertura & Arquitetura (1 min):** Mostre a divisão `api/` + `desktop/` e o Launcher moderno com escolha de perfil (**Sou Paciente**, **Recepção**, **Médico**) e autocadastro exclusivo de paciente.
2. **Fluxo da Recepção (`bruna` / `senha123`) (1 min):** Cadastre um paciente ou importe `dados/pacientes.csv`, mostrando a validação de linhas, e crie um agendamento na Agenda com o card de **Lembretes 24h**.
3. **Fluxo do Médico (`arthur` / `senha123`) (1,5 min):**
   - Abra o **Prontuário**, registre uma **Alergia** (ex.: Dipirona) para ver a faixa vermelha de segurança, anexe um exame PDF e lance uma receita com nota clínica confidencial.
   - Vá em **Sinais Vitais & IMC**, lance SpO₂ `85` + PA `150/95` + Peso/Altura, mostrando o cálculo automático de IMC e o disparo imediato no **Painel de Alertas**.
4. **Portal do Paciente (`felipe` ou conta recém-criada) (1 min):** Mostre que o paciente vê suas receitas, histórico e exames (sem notas médicas), vê seus sinais vitais/IMC, sua agenda e pode editar os próprios dados em **Meu Perfil & Senha**.
5. **Encerramento Técnico (30 s):** Mostre rapidamente `./mvnw test` passando todos os testes automatizados (API + Desktop).
