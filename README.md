# Prontuário Eletrônico e Apoio Clínico — Projeto de Programação

Serviço REST em Java 17 + Spring Boot 3.3.5 (`api/`) e Cliente Desktop moderno em Swing + FlatLaf (`desktop/`).
Alertas são ferramentas de apoio à decisão clínica e não substituem avaliação nem diagnóstico médico.

## Maven Wrapper (não precisa instalar o Maven)
Na raiz há o `pom.xml` agregador (módulos `api` e `desktop`) e o Maven Wrapper. Só é preciso ter o **JDK 17**; na primeira execução o wrapper baixa a versão certa do Maven sozinho.

| | Linux/macOS/Git Bash | Windows (PowerShell) |
|---|---|---|
| testar tudo (API e desktop) | `./mvnw test` | `.\mvnw.cmd test` |
| subir a API (perfil dev) | `./mvnw -pl api spring-boot:run -Dspring-boot.run.profiles=dev` | `.\mvnw.cmd -pl api spring-boot:run "-Dspring-boot.run.profiles=dev"` |
| subir a API (PostgreSQL) | `./mvnw -pl api spring-boot:run` | `.\mvnw.cmd -pl api spring-boot:run` |
| abrir o cliente desktop | `./mvnw -pl desktop compile exec:java` | `.\mvnw.cmd -pl desktop compile exec:java` |

Os comandos com `mvn` dentro de `api/` e `desktop/`, mais abaixo, continuam valendo para quem tem o Maven instalado.

## Executar (sem Docker: H2 em memória para testes rápidos)
```
cd api
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```
## Executar com PostgreSQL (os dados ficam salvos entre execuções)
O perfil `dev` usa H2 **em memória**: ao reiniciar a API, tudo o que foi cadastrado some. Para guardar os dados, use o PostgreSQL.

**Uma vez só** (primeira vez na máquina):
```
cp .env.example .env
openssl rand -base64 32      # cole o resultado em CRYPTO_KEY no .env
```
No PowerShell, para gerar a chave: `$b = New-Object byte[] 32; [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($b); [Convert]::ToBase64String($b)`.
Troque também `DB_PASSWORD` no `.env`.

**Sempre** que for rodar:
```
docker compose up -d
cd api && mvn spring-boot:run
```
Se a porta `5432` já estiver ocupada no computador, defina `DB_PORT=5434` no `.env` (ou antes dos comandos).
A API lê o `.env` da raiz sozinha (`spring.config.import` no `application.yml`), então não é preciso `export`. Uma variável de ambiente com o mesmo nome tem prioridade sobre o `.env`.

Cuidados para não perder dados:
- **Não troque a `CRYPTO_KEY`** depois de gravar dados. As notas clínicas e os arquivos de exame são cifrados com ela; com outra chave eles não abrem mais (o cadastro dos pacientes continua, mas o prontuário fica ilegível).
- O banco fica no volume `pgdata`. `docker compose down` e `up` mantêm os dados; **`docker compose down -v` apaga o volume** e o banco volta vazio.
- A `DB_PASSWORD` só é aplicada quando o volume é criado. Se mudá-la depois, apague o volume (`down -v`) ou volte a senha antiga.

Teste rápido de persistência: cadastre um paciente, pare a API (Ctrl+C), rode `mvn spring-boot:run` de novo e confira que ele continua na lista (e que o prontuário com nota/exame ainda abre).
## Testes
```
cd api && mvn test
```
Inclui `PersistenciaTest`, que liga a API, grava paciente, exame com arquivo, sinais, alerta e agendamento, **desliga e liga de novo** sobre um banco em arquivo e confere que tudo voltou. Não precisa de Docker.

## Documentação
Contrato REST, OpenAPI, matriz dos slides 21–24, diagrama de classes e matriz de rastreabilidade ficam em [`docs/`](docs/README.md).
## Contas de acesso (login real, guardado no banco)
As contas ficam na tabela `usuarios` com a senha em hash BCrypt (nunca em texto). Na primeira execução (tabela vazia) são criadas três contas da equipe, todas com a senha inicial `senha123` (variável `SENHA_INICIAL`, só vale para essa carga). Cada pessoa deve trocar a própria senha em **Sessão > Alterar senha**.

| login | perfil | pode |
|---|---|---|
| bruna | RECEPCAO | cadastrar paciente, criar o acesso do paciente e cuidar da agenda (marcar, ver, concluir e cancelar consultas/exames). Não vê prontuário, sinais vitais nem alertas |
| arthur | MEDICO | prontuário completo (alergias, comorbidades, tipo sanguíneo, notas decifradas, exames com arquivo, receitas e atendimentos), sinais vitais + PA/IMC, alertas e agenda |
| felipe | PACIENTE | ler o próprio histórico (exames, receitas e atendimentos, sem notas médicas), baixar anexos, ver seus sinais vitais/IMC, sua agenda e editar os próprios dados em **Meu Perfil & Senha** |

Novos pacientes ganham acesso pelo próprio **autocadastro na tela inicial** (`POST /auth/registrar-paciente`, exclusivo do perfil PACIENTE) ou pela recepção (`POST /usuarios`). Contas de recepção e médico são criadas apenas na carga inicial pela TI. Login: 3 a 30 caracteres (letras minúsculas, números, `.`, `-`, `_`); senha: 6 a 72 caracteres. Endpoints de conta: `GET /me`, `PUT /me`, `PUT /me/senha`, `POST /auth/registrar-paciente` e `POST /usuarios` (só RECEPCAO).

## Exemplos
```
curl -u bruna:senha123 -H 'Content-Type: application/json' \
  -d '{"nome":"Maria Souza","dataNascimento":"1985-03-02"}' localhost:8080/pacientes
curl -u arthur:senha123 -H 'Content-Type: application/json' \
  -d '{"saturacaoO2":85,"pressaoSistolica":150,"pressaoDiastolica":95}' localhost:8080/pacientes/1/sinais
curl -u arthur:senha123 localhost:8080/alertas
```
## Regras de alerta (unidades: bpm, %, °C, mmHg, kg, cm)
- `LIMITES_VITAIS`: FC > 120 ou < 50 → MEDIA; SpO2 < 92 → MEDIA, < 90 → ALTA; Temp ≥ 38,0 → MEDIA, ≥ 39,5 → ALTA
- `FEBRE_COM_TAQUICARDIA`: Temp ≥ 38,0 e FC > 100 → ALTA
- `PRESSAO_ARTERIAL`: PA ≥ 140/90 → MEDIA; PA ≥ 180/110 ou < 90/60 → ALTA

## Cliente desktop (Swing + FlatLaf)
Com a API no ar (`./mvnw -pl api spring-boot:run -Dspring-boot.run.profiles=dev`), abra **outro terminal**:
```
./mvnw -pl desktop compile exec:java
```
Outro endereço de API: `./mvnw -pl desktop compile exec:java "-Dexec.args=http://localhost:8080"`.

Na tela de entrada escolha seu perfil (**Sou Paciente**, **Recepção** ou **Médico**) ou use o autocadastro de paciente. As telas na barra lateral mudam conforme o perfil:
| perfil | telas |
|---|---|
| RECEPCAO | Triagem & Pacientes, Agenda de Consultas, Meu Perfil & Senha |
| MEDICO | Prontuário Clínico (alergias, comorbidades, histórico, exames e receitas), Sinais Vitais & IMC, Painel de Alertas, Agenda Clínica, Meu Perfil & Senha |
| PACIENTE | Histórico & Receitas (sem notas médicas), Meus Sinais Vitais, Minha Agenda, Meu Perfil & Senha |

Alertas: o painel consulta a API a cada 5 segundos (polling) e informa quantos são novos.
Todas as chamadas HTTP rodam fora da thread da tela (`SwingWorker`), então a janela não trava.

### Arquivos: CSV e configuração binária
Os dados de exemplo estão em `dados/` (dicionário de dados em `dados/README.md`).

| onde | botão / menu | o que faz |
|---|---|---|
| Triagem & Pacientes (recepção) | **Importar pacientes (CSV)** | lê `nome;data_nascimento;usuario`, cadastra pela API e mostra um resumo com as linhas rejeitadas e o motivo |
| Sinais Vitais & IMC (médico) | **Importar leituras (CSV)** | lê `paciente_id;frequencia_cardiaca;saturacao_o2;temperatura_c;medido_em`, registra cada leitura e informa quantos alertas surgiram |
| Prontuário / Alertas / Agenda | **Exportar CSV** | grava histórico, alertas ou agenda em UTF-8 com BOM, separador `;` e proteção contra *CSV Formula Injection* |
| Menu Sessão | **Configurações...** | endereço da API e intervalo de atualização dos alertas (2 a 60 s) |

Para demonstrar: importe `dados/pacientes.csv` e `dados/leituras.csv`; depois tente `dados/pacientes_com_erros.csv` e `dados/leituras_com_erros.csv` para ver as linhas rejeitadas.

**Configuração binária** (`config.bin`, em `~/.prontuario-eletronico/`; outro caminho com `-Dprontuario.config=...`): magia `0x50524346`, versão (int), endereço da API (UTF), intervalo (int) e último usuário (UTF). Nunca guarda senha. Grava em arquivo temporário e troca de forma atômica.

Onde fica cada tipo de arquivo: o CSV e o `config.bin` estão no cliente (`desktop/.../files`), porque quem lê e grava esses arquivos é a tela. Na API, `api/.../files` tem o `ValidadorAnexo` (confere os *magic bytes* do anexo) e `api/.../integration` tem a fonte `FonteLeituras` com o adaptador `MonitorSimulado`, que gera a carga inicial do perfil `dev`.

### Agenda e arquivo do exame
- **Agenda** (recepção e médico): consultas e exames marcados para pacientes. Endpoints `POST /agendamentos`, `GET /agendamentos?pacienteId=` (só futuros e não cancelados) e `PATCH /agendamentos/{id}/cancelar`. Recusa data/hora passada e dois agendamentos do mesmo paciente no mesmo horário. A agenda guarda só tipo, especialidade/nome do exame e horário, nenhum dado clínico.
- **Exame exige arquivo**: ao registrar um exame o médico precisa anexar um PDF, PNG ou JPG (1 byte a 5 MB; o conteúdo precisa combinar com a extensão). Sem arquivo a API responde 400 e a tela nem envia. O arquivo é guardado **cifrado** (AES/GCM, mesma chave das notas) na tabela `anexos_exame`. Envio: `POST /pacientes/{id}/registros` em `multipart/form-data` (parte `registro` em JSON e parte `anexo`). Download: `GET /pacientes/{id}/registros/{registroId}/anexo` (médico, ou o paciente dono do prontuário).
- Receita e atendimento continuam em JSON e não aceitam arquivo.
