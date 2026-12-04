# Diagrama de classes

O GitHub desenha os diagramas abaixo automaticamente (Mermaid). Para exportar como imagem, cole o bloco em https://mermaid.live.

## 1. Domínio (API, pacote `model`)

```mermaid
classDiagram
    direction LR

    class Paciente {
        -Long id
        -String nome
        -LocalDate dataNascimento
        -String usuario
        +Paciente(nome, dataNascimento, usuario)
        +vincularUsuario(login)
        +toString() String
    }

    class RegistroClinico {
        <<abstract>>
        -Long id
        -String responsavel
        -Instant criadoEm
        -String notaCifrada
        +getTipo()* TipoRegistro
        +getTitulo()* String
        +getDetalhe()* String
        +getUnidade() String
        +isVisivelAoPaciente() boolean
    }
    class Exame {
        -String nome
        -String resultado
        -String unidade
        -String anexoNome
        -String anexoTipo
        -Long anexoTamanho
        +registrarAnexo(nome, tipo, tamanho)
        +isVisivelAoPaciente() boolean
    }
    class Receita {
        -String medicamento
        -String posologia
    }
    class Atendimento {
        -String motivo
        -String resumo
        +isVisivelAoPaciente() boolean
    }
    class AnexoExame {
        -Long id
        -byte[] conteudoCifrado
    }

    class SinalVital {
        -Long id
        -Integer frequenciaCardiaca
        -Integer saturacaoO2
        -Double temperaturaC
        -Instant medidoEm
        -String registradoPor
    }
    class Alerta {
        -Long id
        -String regra
        -Severidade severidade
        -String justificativa
        -Instant criadoEm
    }
    class Agendamento {
        -Long id
        -TipoAgendamento tipo
        -String descricao
        -LocalDateTime dataHora
        -StatusAgendamento status
        -String criadoPor
        +cancelar()
    }
    class Usuario {
        -Long id
        -String login
        -String senhaHash
        -PerfilUsuario perfil
        +normalizar(login)$ String
        +trocarSenhaHash(hash)
    }

    class TipoRegistro {
        <<enumeration>>
        EXAME
        RECEITA
        ATENDIMENTO
    }
    class Severidade {
        <<enumeration>>
        BAIXA
        MEDIA
        ALTA
    }
    class PerfilUsuario {
        <<enumeration>>
        RECEPCAO
        MEDICO
        PACIENTE
    }
    class TipoAgendamento {
        <<enumeration>>
        CONSULTA
        EXAME
    }
    class StatusAgendamento {
        <<enumeration>>
        AGENDADO
        CANCELADO
    }

    RegistroClinico <|-- Exame
    RegistroClinico <|-- Receita
    RegistroClinico <|-- Atendimento
    Paciente "1" <-- "*" RegistroClinico : paciente
    Exame "1" <-- "0..1" AnexoExame : exame
    Paciente "1" <-- "*" SinalVital : paciente
    Paciente "1" <-- "*" Alerta : paciente
    SinalVital "1" <-- "*" Alerta : sinal
    Paciente "1" <-- "*" Agendamento : paciente
    Usuario ..> PerfilUsuario
    Usuario .. Paciente : login = usuario (perfil PACIENTE)
    Alerta ..> Severidade
    Agendamento ..> TipoAgendamento
    Agendamento ..> StatusAgendamento
    RegistroClinico ..> TipoRegistro
```

## 2. Regras de alerta (polimorfismo, pacote `regra`)

```mermaid
classDiagram
    class RegraAlerta {
        <<interface>>
        +nome() String
        +avaliar(SinalVital) Optional~ResultadoAlerta~
    }
    class RegraLimitesVitais {
        +nome() String
        +avaliar(SinalVital) Optional~ResultadoAlerta~
    }
    class RegraFebreComTaquicardia {
        +nome() String
        +avaliar(SinalVital) Optional~ResultadoAlerta~
    }
    class ResultadoAlerta {
        <<record>>
        Severidade severidade
        String justificativa
    }
    class SinalService {
        -List~RegraAlerta~ regras
        +registrar(pacienteId, SinalRequest, autor) SinalResponse
    }

    RegraAlerta <|.. RegraLimitesVitais
    RegraAlerta <|.. RegraFebreComTaquicardia
    RegraAlerta ..> ResultadoAlerta : devolve
    SinalService o-- "2" RegraAlerta : aplica todas
```

## 3. Fonte de leituras (pacote `integration`)

```mermaid
classDiagram
    class FonteLeituras {
        <<interface>>
        +nome() String
        +proximaLeitura() SinalRequest
    }
    class MonitorSimulado {
        -Random random
        -Instant inicio
        -Duration intervalo
        -long geradas
        +MonitorSimulado(random, inicio, intervalo)
        +nome() String
        +proximaLeitura() SinalRequest
        +toString() String
    }
    class DadosIniciais {
        +run(args)
    }
    class SinalService {
        +registrar(pacienteId, SinalRequest, autor) SinalResponse
    }

    FonteLeituras <|.. MonitorSimulado
    DadosIniciais --> FonteLeituras : 100 leituras (perfil dev)
    DadosIniciais --> SinalService : registra cada leitura
```

Um monitor real seria outra classe que implementa `FonteLeituras`; `SinalService` e as regras não mudam.

## 4. Camadas da API

```mermaid
classDiagram
    direction LR
    class PacienteController
    class RegistroController
    class SinalController
    class AlertaController
    class AgendamentoController
    class UsuarioController
    class MeController

    class PacienteService
    class RegistroService
    class SinalService
    class AlertaService
    class AgendamentoService
    class UsuarioService
    class CryptoService {
        +cifrar(String) String
        +decifrar(String) String
        +cifrarBytes(byte[]) byte[]
        +decifrarBytes(byte[]) byte[]
    }
    class ValidadorAnexo {
        +validar(nome, bytes)$ Anexo
    }
    class GlobalExceptionHandler

    PacienteController --> PacienteService
    RegistroController --> RegistroService
    SinalController --> SinalService
    AlertaController --> AlertaService
    AgendamentoController --> AgendamentoService
    UsuarioController --> UsuarioService
    MeController --> PacienteService

    RegistroService --> PacienteService
    RegistroService --> CryptoService
    RegistroService ..> ValidadorAnexo
    SinalService --> PacienteService
    AgendamentoService --> PacienteService

    PacienteService --> PacienteRepository
    RegistroService --> RegistroClinicoRepository
    RegistroService --> AnexoExameRepository
    SinalService --> SinalVitalRepository
    SinalService --> AlertaRepository
    AlertaService --> AlertaRepository
    AgendamentoService --> AgendamentoRepository
    UsuarioService --> UsuarioRepository
```

Controllers só recebem e devolvem DTOs (`dto/`); erros viram respostas pelo `GlobalExceptionHandler`. A segurança (quem pode chamar cada rota) fica em `config/SecurityConfig`.

## 5. Cliente desktop (Swing)

```mermaid
classDiagram
    direction LR
    class DesktopApp {
        +main(args)$
    }
    class LoginFrame
    class MainFrame
    class PainelCadastro
    class PainelSinais
    class PainelAlertas {
        -Timer timer
    }
    class PainelProntuario
    class PainelAgenda
    class ModeloPacientes
    class Tarefas {
        +executar(trabalho, sucesso)$
    }
    class ApiClient {
        +me() UsuarioLogado
        +criarPaciente(...)
        +registrarSinal(id, fc, spo2, temp)
        +registrarSinal(id, fc, spo2, temp, medidoEm)
        +listarAlertas(pacienteId)
        +historico(pacienteId)
        +criarExame(...)
    }
    class ArquivoConfiguracoes {
        +carregar() Carregamento
        +salvar(Configuracoes)
    }
    class ImportadorPacientes
    class ImportadorLeituras
    class ExportadorAlertas

    DesktopApp --> ArquivoConfiguracoes : lê config.bin
    DesktopApp --> LoginFrame
    LoginFrame --> ApiClient : GET /me
    LoginFrame --> MainFrame
    MainFrame *-- PainelCadastro : RECEPCAO
    MainFrame *-- PainelAgenda : RECEPCAO, MEDICO
    MainFrame *-- PainelProntuario : MEDICO, PACIENTE
    MainFrame *-- PainelSinais : MEDICO
    MainFrame *-- PainelAlertas : MEDICO
    PainelCadastro --> ImportadorPacientes
    PainelSinais --> ImportadorLeituras
    PainelAlertas --> ExportadorAlertas
    PainelCadastro ..> ModeloPacientes
    PainelSinais ..> ModeloPacientes
    PainelCadastro ..> Tarefas : SwingWorker
    PainelCadastro --> ApiClient
    PainelSinais --> ApiClient
    PainelAlertas --> ApiClient
    PainelProntuario --> ApiClient
    PainelAgenda --> ApiClient
```

O desktop nunca acessa o banco: tudo passa pela API REST (`ApiClient` com `java.net.http.HttpClient`).
