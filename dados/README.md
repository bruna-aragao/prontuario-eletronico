# Dados do projeto

**Todos os dados são fictícios.** Nenhuma pessoa real é representada.

| Arquivo | O que é | Origem |
|---|---|---|
| `pacientes.csv` | 20 pacientes fictícios | sintético, gerado por `GeradorDados.java` |
| `leituras.csv` | 100 leituras de sinais vitais fictícias | sintético, gerado por `GeradorDados.java` |
| `pacientes_com_erros.csv` | exemplo com linhas inválidas, para demonstrar a rejeição | escrito à mão |
| `leituras_com_erros.csv` | idem, para leituras | escrito à mão |

## Como foram gerados (regras e semente)
`java GeradorDados.java` (Java 17+, dentro desta pasta) usa `java.util.Random` com **semente 42**, então o resultado é sempre o mesmo. É a mesma lógica do perfil `dev` da API, onde as leituras vêm do adaptador `api/.../integration/MonitorSimulado` (o teste `MonitorSimuladoTest` confere que ele reproduz este CSV).

- Pacientes: nome `Paciente Fictício NN` (NN de 01 a 20); data de nascimento sorteada entre 1950 e 2004 (ano, mês de 1 a 12, dia de 1 a 28).
- Leituras: 100, uma a cada 10 minutos a partir de 2026-12-01T08:00:00Z, distribuídas em rodízio entre os 20 pacientes (`paciente_id` = posição + 1, de 1 a 20). Valores sorteados de forma uniforme:
  frequência cardíaca de 60 a 139 bpm, saturação de 88 a 100 %, temperatura de 35,5 a 40,4 °C (passo de 0,1).
- Dado **simulado**: não foi medido nem publicado por nenhuma fonte; serve só para testar as regras de alerta.
- Como a faixa sorteada passa dos limites das regras, boa parte das leituras gera alerta (de propósito, para testar).

## Dicionário de dados

### `pacientes.csv`
| Coluna | Tipo | Unidade/formato | Obrigatório | Significado |
|---|---|---|---|---|
| `nome` | texto | | sim | Nome do paciente (fictício) |
| `data_nascimento` | data | `dd/mm/aaaa` ou `aaaa-mm-dd`, não pode ser futura | sim | Data de nascimento |
| `usuario` | texto | | não | Login do paciente para ver o próprio histórico (deve ser único) |

### `leituras.csv`
| Coluna | Tipo | Unidade/formato | Obrigatório | Significado |
|---|---|---|---|---|
| `paciente_id` | inteiro positivo | | sim | Número do paciente já cadastrado (os 20 do perfil `dev` têm 1 a 20) |
| `frequencia_cardiaca` | inteiro | bpm, de 20 a 250 | não* | Batimentos por minuto |
| `saturacao_o2` | inteiro | %, de 50 a 100 | não* | Saturação de oxigênio |
| `temperatura_c` | decimal | °C, de 30 a 45 (ponto ou vírgula) | não* | Temperatura corporal |
| `medido_em` | instante | ISO-8601 em UTC, ex.: `2026-12-01T08:00:00Z` | não | Quando foi medido (vazio = momento do envio) |

\* ao menos um dos três sinais precisa estar preenchido.

### Alertas exportados (botão "Exportar CSV" da aba Alertas)
`id;paciente_id;paciente;regra;severidade;justificativa;criado_em`. `criado_em` é ISO-8601 em UTC.

## Formato dos arquivos CSV
- Separador `;` (padrão do Excel em português), codificação **UTF-8**, primeira linha é o cabeçalho (exatamente as colunas acima, na ordem).
- Campos com `;` ou aspas vão entre aspas duplas; aspas internas são dobradas (`""`).
- A exportação grava a marca BOM do UTF-8 para o Excel abrir os acentos; a importação aceita com ou sem BOM.
- Linhas em branco são ignoradas.

## Tratamento na importação (nada some em silêncio)
Cada linha é validada. As aproveitáveis são enviadas para a API; as demais aparecem num resumo com o **número da linha, o motivo e o conteúdo**:
- campo obrigatório vazio, número ou data inválidos, valor fora da faixa;
- número de campos diferente do cabeçalho;
- paciente repetido no mesmo arquivo (mesmo nome e data de nascimento) e leitura repetida;
- recusa da API (por exemplo, login já usado ou paciente inexistente).

Erros do arquivo todo (não é `.csv`, vazio, maior que 5 MB, fora de UTF-8, cabeçalho diferente) cancelam a importação com uma mensagem.

## Arquivo binário de configurações (`config.bin`)
Guardado em `~/.prontuario-eletronico/config.bin` (ou no caminho dado por `-Dprontuario.config=...`). **Não guarda senha nem dado de paciente.**

| Ordem | Tipo | Campo |
|---|---|---|
| 1 | int | magia `0x50524346` ("PRCF") |
| 2 | int | versão do formato (hoje `1`) |
| 3 | UTF | endereço da API |
| 4 | int | intervalo de atualização dos alertas, em segundos (2 a 60) |
| 5 | UTF | último usuário ("" se não houver) |

Arquivo ausente, corrompido ou de outra versão: o programa usa os valores padrão e avisa na abertura.
