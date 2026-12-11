export type PerfilUsuario = 'ADMIN' | 'RECEPCAO' | 'MEDICO' | 'PACIENTE';
export type TipoAcesso = 'PACIENTE' | 'FUNCIONARIO';

export type TipoAgendamento = 'CONSULTA' | 'EXAME';
export type StatusAgendamento = 'AGENDADO' | 'CONCLUIDO' | 'CANCELADO';
export type TipoRegistro = 'ATENDIMENTO' | 'RECEITA' | 'EXAME';
export type PrioridadeManchester = 'VERMELHO' | 'LARANJA' | 'AMARELO' | 'VERDE' | 'AZUL';
export type StatusTriagem = 'AGUARDANDO' | 'CHAMADO' | 'EM_ATENDIMENTO' | 'FINALIZADO' | 'CANCELADO';

export interface MeResponse {
  login: string;
  perfil: PerfilUsuario;
  pacienteId: number | null;
  nomeExibicao: string | null;
  email: string | null;
  telefone: string | null;
  registroProfissional: string | null;
  especialidade: string | null;
  precisaTrocarSenha: boolean;
  tipoSanguineo: string | null;
  alergias: string | null;
  comorbidades: string | null;
  contatoEmergencia: string | null;
  endereco: string | null;
  termoLgpdAceito: boolean;
  termoLgpdAceitoEm: string | null;
}

export interface LoginResponse {
  token: string;
  usuario: MeResponse;
}

export interface MedicoResumo {
  login: string;
  nomeExibicao: string;
  registroProfissional: string | null;
  especialidade: string | null;
}

export interface PacienteResponse {
  id: number;
  nome: string;
  dataNascimento: string;
  email: string | null;
  telefone: string | null;
  tipoSanguineo: string | null;
  alergias: string | null;
  comorbidades: string | null;
  contatoEmergencia: string | null;
  endereco: string | null;
  usuario: string | null;
  nomeSocial: string | null;
  cpf: string | null;
  cns: string | null;
  sexoBiologico: string | null;
  identidadeGenero: string | null;
  racaCor: string | null;
  nomeMae: string | null;
  nomePai: string | null;
  nacionalidade: string | null;
  naturalidade: string | null;
  cep: string | null;
  logradouro: string | null;
  numero: string | null;
  complemento: string | null;
  bairro: string | null;
  municipio: string | null;
  uf: string | null;
  medicamentosUsoContinuo: string | null;
  gestante: boolean | null;
  deficiencia: string | null;
}

export interface PacientePayload {
  nome: string;
  dataNascimento: string;
  usuario?: string | null;
  email?: string | null;
  telefone?: string | null;
  tipoSanguineo?: string | null;
  alergias?: string | null;
  comorbidades?: string | null;
  contatoEmergencia?: string | null;
  endereco?: string | null;
  nomeSocial?: string | null;
  cpf?: string | null;
  cns?: string | null;
  sexoBiologico?: string | null;
  identidadeGenero?: string | null;
  racaCor?: string | null;
  nomeMae?: string | null;
  nomePai?: string | null;
  nacionalidade?: string | null;
  naturalidade?: string | null;
  cep?: string | null;
  logradouro?: string | null;
  numero?: string | null;
  complemento?: string | null;
  bairro?: string | null;
  municipio?: string | null;
  uf?: string | null;
  medicamentosUsoContinuo?: string | null;
  gestante?: boolean | null;
  deficiencia?: string | null;
}

export interface AgendamentoResponse {
  id: number;
  pacienteId: number;
  pacienteNome: string;
  tipo: TipoAgendamento;
  descricao: string;
  dataHora: string;
  status: StatusAgendamento;
  medicoLogin: string | null;
  medicoNome: string | null;
  especialidade: string | null;
}

export interface RegistroResponse {
  id: number;
  tipo: TipoRegistro;
  titulo: string;
  detalhe: string;
  unidade?: string | null;
  responsavel: string;
  criadoEm: string;
  nota?: string | null;
  anexoNome?: string | null;
  anexoTamanho?: number | null;
}

export interface SinalHistoricoResponse {
  id: number;
  pacienteId: number;
  frequenciaCardiaca: number | null;
  saturacaoO2: number | null;
  temperaturaC: number | null;
  pressaoSistolica: number | null;
  pressaoDiastolica: number | null;
  pesoKg: number | null;
  alturaCm: number | null;
  imc: number | null;
  medidoEm: string;
  registradoPor: string;
}

export interface AlertaResponse {
  id: number;
  pacienteId: number;
  pacienteNome: string;
  regra: string;
  severidade: 'BAIXA' | 'MEDIA' | 'ALTA' | 'CRITICA';
  justificativa: string;
  criadoEm: string;
}

export interface TriagemResponse {
  id: number;
  pacienteId: number;
  pacienteNome: string;
  nomeSocial: string | null;
  prioridade: PrioridadeManchester;
  sintomas: string;
  observacoes: string | null;
  status: StatusTriagem;
  medicoDestino: string | null;
  medicoNome: string | null;
  salaConsultorio: string | null;
  pressaoReferencia: string | null;
  temperaturaReferencia: number | null;
  saturacaoReferencia: number | null;
  dorEscala: number | null;
  registradoPor: string;
  criadoEm: string;
  chamadoEm: string | null;
  quantidadeChamadas: number;
}

export interface PainelItem {
  id: number;
  nomeExibicao: string;
  prioridade: PrioridadeManchester;
  status: StatusTriagem;
  medicoNome: string | null;
  salaConsultorio: string | null;
  chamadoEm: string | null;
  quantidadeChamadas: number;
}

export interface PainelChamadaResponse {
  ultimaChamada: PainelItem | null;
  chamadasRecentes: PainelItem[];
  filaEspera: PainelItem[];
}

export interface Notificacao {
  id: number;
  destinatarioLogin: string;
  titulo: string;
  mensagem: string;
  categoria: string;
  rotaDestino: string | null;
  lida: boolean;
  criadaEm: string;
}

export interface UsuarioAdminResponse {
  id: number;
  login: string;
  perfil: PerfilUsuario;
  nomeExibicao: string | null;
  email: string | null;
  telefone: string | null;
  registroProfissional: string | null;
  especialidade: string | null;
  cpf: string | null;
  ativo: boolean;
  precisaTrocarSenha: boolean;
  pacienteId: number | null;
}

export interface LogAuditoria {
  id: number;
  usuarioLogin: string;
  acao: string;
  detalhe: string;
  ocorridoEm: string;
}

export interface AdminDashboardResponse {
  totalUsuarios: number;
  totalPacientes: number;
  totalMedicos: number;
  totalAgendamentosAtivos: number;
  totalAlertas: number;
  totalRegistrosClinicos: number;
}

export interface SerieDiaItem {
  dataIso: string;
  rotuloDia: string;
  total: number;
  concluidas: number;
}

export interface AlertaResumoItem {
  id: number;
  pacienteId: number;
  pacienteNome: string;
  regra: string;
  severidade: string;
  justificativa: string;
  criadoEm: string;
}

export interface AniversarianteItem {
  id: number;
  nome: string;
  dia: number;
  idade: number;
}

export interface DashboardResumoResponse {
  consultasHoje: number;
  concluidasHoje: number;
  canceladasTotal: number;
  pacientesNaFila: number;
  totalPacientes: number;
  alertasAtivos: number;
  consultasDoDia: AgendamentoResponse[];
  proximosSeteDias: AgendamentoResponse[];
  filaEspera: TriagemResponse[];
  manchesterPorPrioridade: Record<string, number>;
  agendaSemanal: SerieDiaItem[];
  alertasRecentes: AlertaResumoItem[];
  aniversariantesMes: AniversarianteItem[];
}
