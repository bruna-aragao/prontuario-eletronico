# Prontuário eletrônico (MVP) — Projeto de Programação

Serviço REST em Java 17 + Spring Boot (`api/`). Cliente Swing em `desktop/` (veja a seção "Cliente desktop").
**Todos os dados são fictícios.** Alertas são triagem simulada: não diagnosticam nem prescrevem.

## Maven Wrapper (não precisa instalar o Maven)
Na raiz há o `pom.xml` agregador (módulos `api` e `desktop`) e o Maven Wrapper. Só é preciso ter o **JDK 17**; na primeira execução o wrapper baixa a versão certa do Maven sozinho.

| | Linux/macOS/Git Bash | Windows (PowerShell) |
|---|---|---|
| testar tudo (API e desktop) | `./mvnw test` | `.\mvnw.cmd test` |
| subir a API (perfil dev) | `./mvnw -pl api spring-boot:run -Dspring-boot.run.profiles=dev` | `.\mvnw.cmd -pl api spring-boot:run "-Dspring-boot.run.profiles=dev"` |
| subir a API (PostgreSQL) | `./mvnw -pl api spring-boot:run` | `.\mvnw.cmd -pl api spring-boot:run` |
| abrir o cliente desktop | `./mvnw -pl desktop compile exec:java` | `.\mvnw.cmd -pl desktop compile exec:java` |

Os comandos com `mvn` dentro de `api/` e `desktop/`, mais abaixo, continuam valendo para quem tem o Maven instalado.

## Executar (sem Docker: H2 em memória + 20 pacientes e 100 leituras fictícias)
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
| bruna | RECEPCAO | cadastrar paciente, criar o acesso do paciente e cuidar da agenda (marcar, ver e cancelar consultas e exames). Não vê prontuário, sinais vitais nem alertas |
| arthur | MEDICO | prontuário completo, notas decifradas, registrar exames (com arquivo)/receitas/atendimentos, sinais, alertas e agenda |
| felipe | PACIENTE | ler o próprio histórico (exames e atendimentos, sem notas) e baixar o arquivo dos próprios exames; no perfil `dev` está ligado ao paciente nº 1 |

Novos pacientes ganham acesso pela recepção: na Triagem inicial, preencha *Login* e *Senha* ao cadastrar, ou use **Criar acesso de paciente já cadastrado...**. Contas de recepção e médico novas só entram pela carga inicial (`UsuariosIniciais`), para a recepção não conseguir se dar permissões maiores. Login: 3 a 30 caracteres (letras minúsculas, números, ponto, hífen, sublinhado); senha: 6 a 72 caracteres. Endpoints: `POST /usuarios` (só RECEPCAO) e `PUT /me/senha` (qualquer usuário logado).

## Exemplos
```
curl -u bruna:senha123 -H 'Content-Type: application/json' \
  -d '{"nome":"Maria Ficticia","dataNascimento":"1985-03-02"}' localhost:8080/pacientes
curl -u bruna:senha123 -H 'Content-Type: application/json' \
  -d '{"saturacaoO2":85}' localhost:8080/pacientes/1/sinais
curl -u arthur:senha123 localhost:8080/alertas
```
## Regras de alerta (valores didáticos; unidades: bpm, %, °C)
- LIMITES_VITAIS: FC > 120 ou < 50 → MEDIA; SpO2 < 92 → MEDIA, < 90 → ALTA; Temp ≥ 38,0 → MEDIA, ≥ 39,5 → ALTA
- FEBRE_COM_TAQUICARDIA: Temp ≥ 38,0 e FC > 100 → ALTA

## Cliente desktop (Swing)
Com a API no ar (`mvn spring-boot:run "-Dspring-boot.run.profiles=dev"` na pasta `api`), abra **outro terminal**:
```
cd desktop
mvn test
mvn compile exec:java
```
Outro endereço de API: `mvn compile exec:java "-Dexec.args=http://localhost:8080"`.

Entre com `bruna` (recepção), `arthur` (médico) ou `felipe` (paciente), senha inicial `senha123`. As abas mudam conforme o perfil:
| perfil | telas |
|---|---|
| RECEPCAO | Triagem inicial (cadastro do paciente) e Agenda |
| MEDICO | Prontuário (histórico com notas, novo registro, arquivo do exame), Sinais vitais, Alertas, Agenda |
| PACIENTE | Meu histórico (somente leitura, sem notas; baixa o arquivo dos exames) |

Alertas: o painel consulta a API a cada 5 segundos (polling) e informa quantos são novos.
Todas as chamadas HTTP rodam fora da thread da tela (`SwingWorker`), então a janela não trava.

Endpoints usados pela tela, além dos do contrato: `GET /me` (perfil de quem entrou) e `GET /pacientes` (lista, só recepção e médico).

### Arquivos: CSV e configuração binária (desafio técnico)
Os dados de exemplo estão em `dados/` (dicionário de dados e regras de geração em `dados/README.md`).

| onde | botão / menu | o que faz |
|---|---|---|
| Triagem inicial (recepção) | **Importar pacientes (CSV)** | lê `nome;data_nascimento;usuario`, cadastra pela API e mostra um resumo com as linhas rejeitadas e o motivo |
| Sinais vitais (médico) | **Importar leituras (CSV)** | lê `paciente_id;frequencia_cardiaca;saturacao_o2;temperatura_c;medido_em`, registra cada leitura e informa quantos alertas surgiram |
| Alertas (médico) | **Exportar CSV** | grava os alertas exibidos (UTF-8 com BOM, separador `;`, abre direto no Excel) |
| Menu Sessão | **Configurações...** | endereço da API e intervalo de atualização dos alertas (2 a 60 s) |

Para demonstrar: importe `dados/pacientes.csv` e `dados/leituras.csv`; depois tente `dados/pacientes_com_erros.csv` e `dados/leituras_com_erros.csv` para ver as linhas rejeitadas.

**Configuração binária** (`config.bin`, em `~/.prontuario-eletronico/`; outro caminho com `-Dprontuario.config=...`): magia `0x50524346`, versão (int), endereço da API (UTF), intervalo (int) e último usuário (UTF). Nunca guarda senha. Grava em arquivo temporário e troca de forma atômica. Se o arquivo faltar, estiver corrompido ou tiver versão desconhecida, o programa abre com os padrões e avisa. Para demonstrar: altere o intervalo em Configurações, feche o programa e abra de novo; o valor e o último usuário voltam.

Onde fica cada tipo de arquivo: o CSV e o `config.bin` estão no cliente (`desktop/.../files`), porque quem lê e grava esses arquivos é a tela. Na API, `api/.../files` tem o `ValidadorAnexo` (confere o arquivo do exame) e `api/.../integration` tem a fonte de leituras `FonteLeituras` com o adaptador `MonitorSimulado`, que gera as 100 leituras fictícias do perfil `dev` (as mesmas de `dados/leituras.csv`).

### Agenda e arquivo do exame
- **Agenda** (recepção e médico): consultas e exames marcados para pacientes. Endpoints `POST /agendamentos`, `GET /agendamentos?pacienteId=` (só futuros e não cancelados) e `PATCH /agendamentos/{id}/cancelar`. Recusa data/hora passada e dois agendamentos do mesmo paciente no mesmo horário. A agenda guarda só tipo, especialidade/nome do exame e horário, nenhum dado clínico.
- **Exame exige arquivo**: ao registrar um exame o médico precisa anexar um PDF, PNG ou JPG (1 byte a 5 MB; o conteúdo precisa combinar com a extensão). Sem arquivo a API responde 400 e a tela nem envia. O arquivo é guardado **cifrado** (AES/GCM, mesma chave das notas) na tabela `anexos_exame`. Envio: `POST /pacientes/{id}/registros` em `multipart/form-data` (parte `registro` em JSON e parte `anexo`). Download: `GET /pacientes/{id}/registros/{registroId}/anexo` (médico, ou o paciente dono do prontuário).
- Receita e atendimento continuam em JSON e não aceitam arquivo.
