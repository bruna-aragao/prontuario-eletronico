# Contrato REST

Base: `http://localhost:8080`. Formato: JSON (UTF-8), exceto o envio e o download do arquivo de exame.
Autenticação: **HTTP Basic** em todas as rotas (contas na tabela `usuarios`, senha em hash BCrypt). Sem sessão: cada requisição manda usuário e senha.
A especificação completa em OpenAPI 3 está em [`openapi.yaml`](openapi.yaml) (abre em https://editor.swagger.io).

Todos os dados são fictícios. Os alertas são triagem **simulada**: não diagnosticam nem prescrevem.

## Rotas e permissões

As cinco primeiras são a **API mínima do contrato** (slide 4). As outras foram acrescentadas para a tela.

| Método e rota | Quem pode | O que faz | Sucesso |
|---|---|---|---|
| `POST /pacientes` | RECEPCAO | Cadastra paciente (triagem inicial) | 201 |
| `GET /pacientes/{id}/historico` | MEDICO; PACIENTE (só o próprio) | Histórico do prontuário. Médico: tudo, com notas decifradas. Paciente: só exames e atendimentos, sem notas | 200 |
| `POST /pacientes/{id}/registros` | MEDICO | Novo registro. Receita/atendimento em JSON; exame em `multipart/form-data` com arquivo obrigatório | 201 |
| `POST /pacientes/{id}/sinais` | MEDICO | Registra sinais vitais e aplica as regras na hora; devolve os alertas gerados | 201 |
| `GET /alertas?pacienteId=` | MEDICO | Lista alertas (mais recentes primeiro); filtro por paciente é opcional | 200 |
| `GET /pacientes` | RECEPCAO, MEDICO | Lista pacientes por nome | 200 |
| `GET /pacientes/{id}/registros/{registroId}/anexo` | MEDICO; PACIENTE (só o próprio) | Baixa o arquivo do exame (decifrado) | 200 |
| `GET /me` | qualquer logado | Quem entrou, perfil e (para PACIENTE) o id do prontuário | 200 |
| `PUT /me/senha` | qualquer logado | Troca a própria senha | 204 |
| `POST /usuarios` | RECEPCAO | Cria o acesso (perfil PACIENTE) de um paciente já cadastrado | 201 |
| `POST /agendamentos` | RECEPCAO, MEDICO | Marca consulta ou exame | 201 |
| `GET /agendamentos?pacienteId=` | RECEPCAO, MEDICO | Agendamentos futuros e não cancelados | 200 |
| `PATCH /agendamentos/{id}/cancelar` | RECEPCAO, MEDICO | Cancela um agendamento | 200 |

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
{ "nome": "Maria Ficticia", "dataNascimento": "1985-03-02", "usuario": "maria" }
```
`nome` obrigatório; `dataNascimento` obrigatória e no passado (`AAAA-MM-DD`); `usuario` opcional (reserva o login do paciente).
Resposta: `{ "id": 21, "nome": "Maria Ficticia", "dataNascimento": "1985-03-02" }`

### Sinais vitais
`POST /pacientes/{id}/sinais` — ao menos um sinal. Unidades: **bpm**, **%** e **°C**. `medidoEm` é opcional (ISO-8601 UTC; se faltar, usa a hora do servidor).
```json
{ "frequenciaCardiaca": 110, "saturacaoO2": 97, "temperaturaC": 38.6, "medidoEm": "2026-12-03T14:00:00Z" }
```
Faixas aceitas: FC 20–250, SpO2 50–100, temperatura 30,0–45,0.
Resposta (alertas gerados na mesma chamada):
```json
{ "id": 101, "pacienteId": 1, "medidoEm": "2026-12-03T14:00:00Z",
  "alertas": [ { "id": 7, "pacienteId": 1, "pacienteNome": "Maria Ficticia", "regra": "FEBRE_COM_TAQUICARDIA",
                 "severidade": "ALTA", "justificativa": "Temperatura 38.6 °C combinada com frequência cardíaca 110 bpm",
                 "criadoEm": "2026-12-03T14:00:01Z" } ] }
```

### Regras de alerta (valores didáticos)
| Regra | Condição | Severidade |
|---|---|---|
| `LIMITES_VITAIS` | FC > 120 ou < 50 bpm | MEDIA |
| | SpO2 < 92 % / < 90 % | MEDIA / ALTA |
| | Temperatura ≥ 38,0 °C / ≥ 39,5 °C | MEDIA / ALTA |
| `FEBRE_COM_TAQUICARDIA` | Temperatura ≥ 38,0 °C **e** FC > 100 bpm | ALTA |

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
Resposta: `{ "id": 4, "pacienteId": 1, "pacienteNome": "Maria Ficticia", "tipo": "CONSULTA", "descricao": "Clínica geral", "dataHora": "2026-12-10T09:00:00", "status": "AGENDADO" }`
Recusa (400): data passada; mesmo paciente com outro agendamento no mesmo horário; cancelar o que já está cancelado.

### Contas
`GET /me` → `{ "login": "felipe", "perfil": "PACIENTE", "pacienteId": 1 }`
`PUT /me/senha` → `{ "senhaAtual": "senha123", "novaSenha": "outraSenha" }` (nova: 6 a 72 caracteres, diferente da atual)
`POST /usuarios` → `{ "login": "maria", "senha": "senha456", "pacienteId": 21 }` → `{ "id": 4, "login": "maria", "perfil": "PACIENTE", "pacienteId": 21 }`
Login: 3 a 30 caracteres (letras minúsculas, números, `.`, `-`, `_`); maiúsculas e espaços nas pontas são ignorados.
