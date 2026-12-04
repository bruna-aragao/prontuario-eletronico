# Contrato REST

Base: `http://localhost:8080`. Formato: JSON (UTF-8), exceto o envio e o download do arquivo de exame.
Autenticação: **HTTP Basic Stateless** em todas as rotas protegidas (contas na tabela `usuarios`, senha em hash BCrypt e filtro de *Rate Limiting* contra força bruta).
A especificação base em OpenAPI 3 está em [`openapi.yaml`](openapi.yaml).

Os alertas atuam como apoio à decisão clínica e não diagnosticam nem prescrevem.

## Rotas e permissões

| Método e rota | Quem pode | O que faz | Sucesso |
|---|---|---|---|
| `POST /auth/registrar-paciente` | público | Autocadastro exclusivo para o perfil `PACIENTE` | 201 |
| `POST /pacientes` | RECEPCAO | Cadastra paciente (com dados de contato e clínicos opcionais) | 201 |
| `GET /pacientes/{id}` | RECEPCAO, MEDICO; PACIENTE (próprio) | Dados cadastrais e clínicos do paciente | 200 |
| `PUT /pacientes/{id}/dados-clinicos` | MEDICO | Atualiza tipo sanguíneo, alergias e comorbidades | 200 |
| `GET /pacientes/{id}/historico` | MEDICO; PACIENTE (só o próprio) | Histórico do prontuário (médico vê notas decifradas; paciente vê receitas, exames e atendimentos sem notas) | 200 |
| `POST /pacientes/{id}/registros` | MEDICO | Novo registro (`RECEITA`/`ATENDIMENTO` em JSON; `EXAME` em `multipart/form-data` com arquivo obrigatório) | 201 |
| `POST /pacientes/{id}/sinais` | MEDICO | Registra sinais vitais + PA + peso/altura e avalia alertas na hora | 201 |
| `GET /pacientes/{id}/sinais` | MEDICO; PACIENTE (só o próprio) | Histórico de medições de sinais vitais e IMC | 200 |
| `GET /alertas?pacienteId=` | MEDICO | Lista alertas (mais recentes primeiro); filtro por paciente é opcional | 200 |
| `GET /pacientes` | RECEPCAO, MEDICO | Lista pacientes por nome | 200 |
| `GET /pacientes/{id}/registros/{registroId}/anexo` | MEDICO; PACIENTE (só o próprio) | Baixa o arquivo do exame (decifrado) | 200 |
| `GET /me` | qualquer logado | Dados de perfil do usuário autenticado | 200 |
| `PUT /me` | qualquer logado | Atualiza dados pessoais (nome, e-mail, telefone, CRM ou contato de emergência/endereço) | 200 |
| `PUT /me/senha` | qualquer logado | Troca a própria senha | 204 |
| `POST /usuarios` | RECEPCAO | Cria o acesso (perfil PACIENTE) de um paciente já cadastrado | 201 |
| `POST /agendamentos` | RECEPCAO, MEDICO, PACIENTE (apenas próprios) | Marca consulta ou exame | 201 |
| `GET /agendamentos?pacienteId=` | RECEPCAO, MEDICO, PACIENTE | Agendamentos futuros (paciente vê apenas os próprios) | 200 |
| `PATCH /agendamentos/{id}/concluir` | RECEPCAO, MEDICO | Marca um agendamento como concluído | 200 |
| `PATCH /agendamentos/{id}/cancelar` | RECEPCAO, MEDICO, PACIENTE (apenas próprios) | Cancela um agendamento | 200 |

Qualquer outra rota é negada (`denyAll`). Regras de acesso em `config/SecurityConfig`.

## Erros

Toda resposta de erro tem o mesmo formato (`exception/ErroResponse`):

```json
{ "status": 400, "mensagem": "Dados inválidos. Corrija os campos indicados.", "detalhes": ["saturacaoO2: deve ser menor ou igual a 100"] }
```

| Código | Quando |
|---|---|
| 400 | Campo inválido (`detalhes` lista cada campo), regra de negócio violada (ex.: agendamento no passado, exame sem arquivo, arquivo de outro formato ou acima de 5 MB), JSON ilegível |
| 401 | Sem login ou senha errada |
| 403 | Perfil sem permissão para a rota, ou paciente tentando ver o prontuário de outro |
| 404 | Paciente, registro, agendamento ou arquivo inexistente |
| 500 | Erro interno. Caso conhecido: a `CRYPTO_KEY` foi trocada e as notas/arquivos gravados antes não podem ser decifrados (ver README) |

## Corpos das requisições e respostas

### Paciente
`POST /pacientes`
```json
{ "nome": "Maria Souza", "dataNascimento": "1985-03-02", "usuario": "maria" }
```
`nome` obrigatório; `dataNascimento` obrigatória e no passado (`AAAA-MM-DD`); `usuario`, `email`, `telefone`, `contatoEmergencia`, `endereco`, `tipoSanguineo`, `alergias` e `comorbidades` são opcionais.
Resposta: `{ "id": 21, "nome": "Maria Souza", "dataNascimento": "1985-03-02", "usuario": "maria" }`

### Sinais vitais
`POST /pacientes/{id}/sinais` — ao menos um sinal ou medida. Unidades: **bpm**, **%**, **°C**, **mmHg**, **kg** e **cm**. `medidoEm` é opcional (ISO-8601 UTC; se faltar, usa a hora do servidor).
```json
{ "frequenciaCardiaca": 110, "saturacaoO2": 97, "temperaturaC": 38.6, "pressaoSistolica": 150, "pressaoDiastolica": 95, "pesoKg": 70.0, "alturaCm": 175.0, "medidoEm": "2026-12-03T14:00:00Z" }
```
Faixas aceitas: FC 20–250, SpO2 50–100, temperatura 30,0–45,0, PA sistólica 50–260 (> diastólica), PA diastólica 30–160, peso 1,0–400,0, altura 30,0–250,0.
Resposta (alertas gerados na mesma chamada):
```json
{ "id": 101, "pacienteId": 1, "medidoEm": "2026-12-03T14:00:00Z",
  "alertas": [ { "id": 7, "pacienteId": 1, "pacienteNome": "Maria Souza", "regra": "FEBRE_COM_TAQUICARDIA",
                 "severidade": "ALTA", "justificativa": "Temperatura 38.6 °C combinada com frequência cardíaca 110 bpm",
                 "criadoEm": "2026-12-03T14:00:01Z" } ] }
```

### Regras de alerta
| Regra | Condição | Severidade |
|---|---|---|
| `LIMITES_VITAIS` | FC > 120 ou < 50 bpm | MEDIA |
| | SpO2 < 92 % / < 90 % | MEDIA / ALTA |
| | Temperatura ≥ 38,0 °C / ≥ 39,5 °C | MEDIA / ALTA |
| `FEBRE_COM_TAQUICARDIA` | Temperatura ≥ 38,0 °C **e** FC > 100 bpm | ALTA |
| `PRESSAO_ARTERIAL` | PA ≥ 140/90 mmHg | MEDIA |
| | PA ≥ 180/110 ou < 90/60 mmHg | ALTA |

Nos limites exatos (FC 120, SpO2 92, FC 100 na regra combinada) **não** há alerta. Quando a regra 1 acha mais de um problema, a severidade é a maior e a justificativa junta todos.

### Registro clínico
`POST /pacientes/{id}/registros`

| tipo | `titulo` | `detalhe` | `unidade` | arquivo |
|---|---|---|---|---|
| `EXAME` | nome do exame | resultado | obrigatória | **obrigatório** (PDF, PNG ou JPG, 1 byte a 5 MB) |
| `RECEITA` | medicamento | posologia | — | não aceita |
| `ATENDIMENTO` | motivo | resumo | — | não aceita |

`nota` é opcional em todos e é gravada **cifrada** (AES-256/GCM).

Receita/atendimento (`Content-Type: application/json`):
```json
{ "tipo": "ATENDIMENTO", "titulo": "Retorno de rotina", "detalhe": "Paciente estável", "nota": "Manter acompanhamento" }
```
Exame (`multipart/form-data`): parte `registro` (JSON acima, com `"tipo": "EXAME"` e `unidade`) e parte `anexo` (o arquivo).
```
curl -u arthur:senha123 -F 'registro={"tipo":"EXAME","titulo":"Hemoglobina","detalhe":"13.5","unidade":"g/dL"};type=application/json' \
     -F 'anexo=@hemoglobina.pdf' localhost:8080/pacientes/1/registros
```
Resposta (campos nulos não aparecem; `nota` só para o médico):
```json
{ "id": 3, "tipo": "EXAME", "titulo": "Hemoglobina", "detalhe": "13.5", "unidade": "g/dL", "responsavel": "arthur",
  "criadoEm": "2026-12-03T14:05:00Z", "nota": "Resultado dentro do esperado", "anexoNome": "hemoglobina.pdf", "anexoTamanho": 1834 }
```

### Agendamento
`POST /agendamentos` (`dataHora` local da clínica, sem fuso, precisa ser futura):
```json
{ "pacienteId": 1, "tipo": "CONSULTA", "descricao": "Clínica geral", "dataHora": "2026-12-10T09:00:00" }
```
Resposta: `{ "id": 4, "pacienteId": 1, "pacienteNome": "Maria Souza", "tipo": "CONSULTA", "descricao": "Clínica geral", "dataHora": "2026-12-10T09:00:00", "status": "AGENDADO" }`
Recusa (400): data passada; mesmo paciente com outro agendamento no mesmo horário; cancelar o que já está cancelado.

### Contas
`GET /me` → `{ "login": "felipe", "perfil": "PACIENTE", "pacienteId": 1 }`
`PUT /me/senha` → `{ "senhaAtual": "senha123", "novaSenha": "outraSenha" }` (nova: 6 a 72 caracteres, diferente da atual)
`POST /usuarios` → `{ "login": "maria", "senha": "senha456", "pacienteId": 21 }` → `{ "id": 4, "login": "maria", "perfil": "PACIENTE", "pacienteId": 21 }`
Login: 3 a 30 caracteres (letras minúsculas, números, `.`, `-`, `_`); maiúsculas e espaços nas pontas são ignorados.
