# Matriz de rastreabilidade

Liga cada requisito do projeto ao código que o atende e ao teste que comprova. Cenários: **N** = normal, **L** = limite, **F** = falha.
Testes da API em `api/src/test/java/com/health/prontuario/`; testes do desktop em `desktop/src/test/java/com/health/prontuario/`.

## Critérios de aceite do contrato (slide 4)

| Critério | Onde está | Teste | Cenário |
|---|---|---|---|
| Leitor não altera registros | `config/SecurityConfig` (PACIENTE só tem GET no próprio histórico e no anexo) | `ProntuarioApiTest.leitorNaoAlteraRegistros` | F |
| Nota não fica legível no banco | `service/CryptoService` (AES-256/GCM), `RegistroClinico.notaCifrada` | `ProntuarioApiTest.notaNaoFicaLegivelNoBancoEMedicoLeDecifrada`, `CryptoServiceTest.mesmoTextoGeraCifradosDiferentesPorCausaDoIv` | N |
| Alerta aparece em até 5 s no teste local | `SinalService.registrar` aplica as regras na mesma requisição; `PainelAlertas` consulta a cada 5 s (`config.bin`, 2 a 60 s) | `ProntuarioApiTest.sinalCriticoGeraAlertaComJustificativaEApareceNaLista` | N |
| Carga inicial de 20 pacientes e 100 leituras (`dev`) | `config/DadosIniciais` (perfil dev, semente 42) com leituras de `integration/MonitorSimulado`; `dados/pacientes.csv`, `dados/leituras.csv`, `dados/README.md` | `MonitorSimuladoTest` (reproduz `leituras.csv`, faixas exatas, intervalo, parâmetros inválidos) | N, L, F |
| `RegistroClinico` com `Exame` e `Receita` | `model/RegistroClinico`, `Exame`, `Receita`, `Atendimento` | `ProntuarioApiTest.pacienteVeSoOProprioHistoricoSemNotas` | N |
| Interface `RegraAlerta` e duas regras de teste | `regra/RegraAlerta`, `RegraLimitesVitais`, `RegraFebreComTaquicardia` | `RegrasAlertaTest` (todos) | N, L, F |

## Requisitos funcionais

| Requisito | Rota / tela | Código | Testes | Cenários |
|---|---|---|---|---|
| RF01 Cadastro de pacientes (recepção) | `POST /pacientes`; aba Triagem inicial | `PacienteService.criar`, `Paciente(...)`, `PainelCadastro.cadastrar` | `ProntuarioApiTest.entradasInvalidasRetornam400ComMensagem`, `ApiClientTest.criarPacienteEnviaJsonSemUsuarioQuandoVazio`, `ValidacaoTest.dataInvalidaOuFuturaOuVaziaGeraMensagemClara` | N, F |
| RF02 Registro de sinais vitais | `POST /pacientes/{id}/sinais`; aba Sinais vitais | `SinalService.registrar`, `PainelSinais.registrar` | `ProntuarioApiTest.sinalNormalNaoGeraAlerta`, `ApiClientTest.registrarSinalEnviaSoOsCamposPreenchidosELeOsAlertas`, `ValidacaoTest.inteiroNosLimitesEhAceito` | N, L |
| RF03 Alerta com justificativa | `GET /alertas`; aba Alertas | `RegraLimitesVitais`, `RegraFebreComTaquicardia`, `AlertaService.listar` | `RegrasAlertaTest.saturacaoMuitoBaixaEhAltaComJustificativa`, `RegrasAlertaTest.valoresNoLimiteExatoNaoDisparamFrequencia`, `RegrasAlertaTest.ausenciaDeSinaisNaoQuebraARegra` | N, L, F |
| RF04 Histórico de exames, receitas e atendimentos | `GET /pacientes/{id}/historico`; aba Prontuário / Meu histórico | `RegistroService.historico`, `PainelProntuario` | `ProntuarioApiTest.pacienteVeSoOProprioHistoricoSemNotas`, `ApiClientTest.historicoNaoTrazNotaParaPaciente` | N, F |
| RF05 Novo registro clínico; exame exige arquivo | `POST /pacientes/{id}/registros` | `RegistroService.criar`, `files/ValidadorAnexo.validar` | `AgendaAnexoApiTest.exameComArquivoGuardaCifradoEDevolveIgualParaOMedico`, `AgendaAnexoApiTest.exameSemArquivoEhRecusadoPorJsonEPorMultipartSemAnexo`, `AgendaAnexoApiTest.anexoInvalidoEhRecusado`, `AgendaAnexoApiTest.receitaNaoAceitaAnexo`, `ValidadorAnexoTest.limiteAceitaExatamente5MbERecusaUmByteAMais` | N, L, F |
| RF06 Download do arquivo do exame | `GET /pacientes/{id}/registros/{registroId}/anexo` | `RegistroService.baixarAnexo` | `AgendaAnexoApiTest.pacienteNaoBaixaArquivoDeOutroPacienteNemRecepcaoBaixa`, `ApiClientTest.baixarAnexoDevolveNomeEConteudo` | N, F |
| RF07 Agenda de consultas e exames | `/agendamentos`; aba Agenda | `AgendamentoService`, `Agendamento.cancelar`, `PainelAgenda` | `AgendaAnexoApiTest.recepcaoAgendaConsultaEVeNaLista`, `AgendaAnexoApiTest.agendaRecusaDataPassadaHorarioRepetidoEPacienteInexistente`, `AgendaAnexoApiTest.cancelarSaiDaListaECancelarDeNovoFalha`, `ValidacaoTest.dataHoraFuturaAceitaFuturoELimiteRecusaPassadoEFormatoErrado` | N, L, F |
| RF08 Login e perfis (recepção, médico, paciente) | HTTP Basic; `GET /me`; tela de login | `SecurityConfig`, `UsuarioDetailsService`, `MainFrame` | `UsuariosApiTest.cargaInicialCriaTresPerfisComSenhaEmHash`, `UsuariosApiTest.loginComSenhaErradaOuUsuarioInexistenteRetorna401`, `ProntuarioApiTest.semLoginRetorna401`, `ProntuarioApiTest.meInformaOPerfilDeQuemEstaLogado` | N, F |
| RF09 Recepção não vê dados clínicos | regras de `SecurityConfig` | `SecurityConfig` | `AgendaAnexoApiTest.recepcaoNaoVeProntuarioSinaisNemAlertas`, `ProntuarioApiTest.listaDePacientesSoParaRecepcaoEMedico` | F |
| RF10 Acesso do paciente e troca de senha | `POST /usuarios`, `PUT /me/senha` | `UsuarioService.criarAcessoPaciente`, `UsuarioService.alterarSenha`, `DialogoSenha` | `UsuariosApiTest.recepcaoCriaAcessoDoPacienteEEleEntra`, `UsuariosApiTest.criarAcessoRecusaLoginRepetidoSenhaCurtaEPacienteInexistente`, `UsuariosApiTest.trocaDeSenhaFuncionaERecusaSenhaAtualErrada` | N, F |
| RF11 Importar pacientes e leituras (CSV) | botões Importar (CSV) | `ImportadorPacientes`, `ImportadorLeituras`, `ArquivoTexto`, `Csv` | `ImportadoresTest` (todos), `CsvTest` | N, L, F |
| RF12 Exportar alertas (CSV) | botão Exportar CSV | `ExportadorAlertas` | `ExportadorAlertasTest` (todos) | N, L, F |
| RF13 Configurações em arquivo binário | Sessão > Configurações | `ArquivoConfiguracoes`, `Configuracoes` | `ArquivoConfiguracoesTest` (todos) | N, L, F |

## Requisitos não funcionais

| Requisito | Código / configuração | Testes | Cenários |
|---|---|---|---|
| RNF01 Persistência: dados sobrevivem ao reinício da API | PostgreSQL com volume `pgdata` (`compose.yaml`); `ddl-auto: update`; `CRYPTO_KEY` fixa no `.env` | `PersistenciaTest.normalTudoQueFoiGravadoVoltaDepoisDeReiniciar`, `PersistenciaTest.limiteReiniciarVariasVezesNaoDuplicaCargaInicialNemDados`, `PersistenciaTest.falhaOutraChaveNaoAbreNotasEArquivosEAChaveCertaRecupera` | N, L, F |
| RNF02 Senhas nunca em texto | BCrypt em `Usuario.senhaHash`; `config.bin` não guarda senha | `UsuariosApiTest.cargaInicialCriaTresPerfisComSenhaEmHash` | N |
| RNF03 Criptografia de notas e arquivos | `CryptoService` (AES-256/GCM, IV aleatório) | `CryptoServiceTest` (todos) | N, F |
| RNF04 Janela não trava | `ui/Tarefas` (`SwingWorker`) em todas as chamadas HTTP | demonstração (importar CSV grande sem a janela congelar) | N |
| RNF05 Mensagens úteis | `GlobalExceptionHandler`; `ApiException`; `util/Validacao` | `ApiClientTest.erro400MostraMensagemEDetalhesDaApi`, `ApiClientTest.erro500NaoVazaDetalhesInternos`, `ApiClientTest.apiForaDoArEhExplicadaEmPortugues` | F |
| RNF06 Base reprodutível para demonstração | `DadosIniciais`, `integration/MonitorSimulado`, `dados/GeradorDados.java` (semente fixa) | `MonitorSimuladoTest.normalReproduzAsPrimeirasLinhasDeLeiturasCsv` | N |
| RF14 Autocadastro, edição de perfil e dados clínicos completos | `POST /auth/registrar-paciente`, `PUT /me`, `PUT /pacientes/{id}/dados-clinicos`, `GET /pacientes/{id}/sinais` | `FluxoCompletoE2ETest`, `ProntuarioCompletoApiTest` | N, F |

## Os três cenários na demonstração

| Cenário | Roteiro (perfil dev ou PostgreSQL) | Resultado esperado |
|---|---|---|
| Normal | Recepção cadastra paciente → médico registra FC 80, SpO2 98, 36,5 °C | Leitura gravada, **nenhum** alerta |
| Limite | Médico registra FC 120 e SpO2 92 (exatamente nos limites) | **Nenhum** alerta (regras usam `>` e `<`); com SpO2 91 surge alerta MEDIA |
| Falha | Médico registra SpO2 85; depois tenta salvar exame sem arquivo; paciente tenta abrir prontuário de outro | Alerta ALTA com justificativa em até 5 s; exame recusado com mensagem; acesso negado (403) |
