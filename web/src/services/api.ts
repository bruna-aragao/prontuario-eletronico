import type {
  AdminDashboardResponse,
  AgendamentoResponse,
  AlertaResponse,
  DashboardResumoResponse,
  LogAuditoria,
  LoginResponse,
  MeResponse,
  MedicoResumo,
  Notificacao,
  PacientePayload,
  PacienteResponse,
  PainelChamadaResponse,
  PerfilUsuario,
  PrioridadeManchester,
  RegistroResponse,
  SinalHistoricoResponse,
  StatusAgendamento,
  StatusTriagem,
  TipoAcesso,
  TipoAgendamento,
  TipoRegistro,
  TriagemResponse,
  UsuarioAdminResponse,
} from '../types';

/** Chave usada no armazenamento local do navegador para guardar o token JWT da sessão atual. */
const TOKEN_KEY = 'maissaude_jwt_token';
const BASE_URL = '/api';

export class ApiError extends Error {
  status: number;
  constructor(status: number, message: string) {
    super(message);
    this.status = status;
  }
}

export function getToken(): string | null {
  return localStorage.getItem(TOKEN_KEY);
}

export function setToken(token: string | null): void {
  if (token) {
    localStorage.setItem(TOKEN_KEY, token);
  } else {
    localStorage.removeItem(TOKEN_KEY);
  }
}

async function request<T>(path: string, options: RequestInit = {}): Promise<T> {
  const token = getToken();
  const headers = new Headers(options.headers);
  if (token && !headers.has('Authorization')) {
    headers.set('Authorization', `Bearer ${token}`);
  }
  if (!(options.body instanceof FormData) && options.body && !headers.has('Content-Type')) {
    headers.set('Content-Type', 'application/json');
  }

  const response = await fetch(`${BASE_URL}${path}`, {
    ...options,
    headers,
  });

  if (!response.ok) {
    if (response.status === 401 && !path.startsWith('/auth/')) {
      setToken(null);
    }
    let message = `Erro na comunicação com o servidor (${response.status}).`;
    try {
      const json = (await response.json()) as { mensagem?: string; message?: string };
      if (json.mensagem) message = json.mensagem;
      else if (json.message) message = json.message;
    } catch {
      // mantém fallback amigável
    }
    throw new ApiError(response.status, message);
  }

  if (response.status === 204) {
    return undefined as T;
  }
  const text = await response.text();
  return text ? (JSON.parse(text) as T) : (undefined as T);
}

export const api = {
  // Autenticação e perfil do usuário logado
  login: (login: string, senha: string, tipoAcesso?: TipoAcesso) =>
    request<LoginResponse>('/auth/login', {
      method: 'POST',
      body: JSON.stringify({ login, senha, tipoAcesso }),
    }),

  autocadastrarPaciente: (payload: {
    nome: string;
    dataNascimento: string;
    email?: string;
    telefone?: string;
    login: string;
    senha: string;
  }) =>
    request('/auth/registrar-paciente', {
      method: 'POST',
      body: JSON.stringify(payload),
    }),

  solicitarRecuperacao: (login: string, emailOuCpf: string) =>
    request<{ mensagem: string }>('/auth/esqueci-senha', {
      method: 'POST',
      body: JSON.stringify({ login, emailOuCpf }),
    }),

  redefinirSenhaToken: (login: string, codigo: string, novaSenha: string) =>
    request<{ mensagem: string }>('/auth/redefinir-senha', {
      method: 'POST',
      body: JSON.stringify({ login, codigo, novaSenha }),
    }),

  me: () => request<MeResponse>('/me'),

  atualizarPerfil: (payload: {
    nomeExibicao: string;
    email?: string | null;
    telefone?: string | null;
    registroProfissional?: string | null;
    contatoEmergencia?: string | null;
    endereco?: string | null;
  }) =>
    request<MeResponse>('/me', {
      method: 'PUT',
      body: JSON.stringify(payload),
    }),

  aceitarTermoLgpd: () =>
    request<MeResponse>('/me/aceitar-lgpd', {
      method: 'POST',
    }),

  alterarSenha: (senhaAtual: string, novaSenha: string) =>
    request<void>('/me/senha', {
      method: 'PUT',
      body: JSON.stringify({ senhaAtual, novaSenha }),
    }),

  listarMedicos: () => request<MedicoResumo[]>('/medicos'),

  // Pacientes
  listarPacientes: (busca?: string) => {
    const qs = busca?.trim() ? `?busca=${encodeURIComponent(busca.trim())}` : '';
    return request<PacienteResponse[]>(`/pacientes${qs}`);
  },

  buscarPaciente: (id: number) => request<PacienteResponse>(`/pacientes/${id}`),

  criarPaciente: (payload: PacientePayload) =>
    request<PacienteResponse>('/pacientes', {
      method: 'POST',
      body: JSON.stringify(payload),
    }),

  atualizarPaciente: (id: number, payload: PacientePayload) =>
    request<PacienteResponse>(`/pacientes/${id}`, {
      method: 'PUT',
      body: JSON.stringify(payload),
    }),

  atualizarDadosClinicos: (
    id: number,
    payload: { tipoSanguineo?: string; alergias?: string; comorbidades?: string },
  ) =>
    request<PacienteResponse>(`/pacientes/${id}/dados-clinicos`, {
      method: 'PUT',
      body: JSON.stringify(payload),
    }),

  criarAcessoPaciente: (login: string, senha: string, pacienteId: number) =>
    request('/usuarios', {
      method: 'POST',
      body: JSON.stringify({ login, senha, pacienteId }),
    }),

  // Prontuário / Sinais / Alertas
  historicoPaciente: (id: number) => request<RegistroResponse[]>(`/pacientes/${id}/historico`),

  criarRegistro: (
    id: number,
    payload: { tipo: TipoRegistro; titulo: string; detalhe: string; unidade?: string; nota?: string },
    anexo?: File | null,
  ) => {
    if (anexo) {
      const form = new FormData();
      form.append(
        'registro',
        new Blob([JSON.stringify(payload)], { type: 'application/json' }),
      );
      form.append('anexo', anexo);
      return request<RegistroResponse>(`/pacientes/${id}/registros`, {
        method: 'POST',
        body: form,
      });
    }
    return request<RegistroResponse>(`/pacientes/${id}/registros`, {
      method: 'POST',
      body: JSON.stringify(payload),
    });
  },

  baixarAnexoBlob: async (pacienteId: number, registroId: number): Promise<Blob> => {
    const token = getToken();
    const res = await fetch(`${BASE_URL}/pacientes/${pacienteId}/registros/${registroId}/anexo`, {
      headers: token ? { Authorization: `Bearer ${token}` } : {},
    });
    if (!res.ok) {
      throw new ApiError(res.status, 'Não foi possível carregar o arquivo do exame.');
    }
    return res.blob();
  },

  sinaisPaciente: (id: number) => request<SinalHistoricoResponse[]>(`/pacientes/${id}/sinais`),

  registrarSinais: (
    id: number,
    payload: {
      frequenciaCardiaca?: number | null;
      saturacaoO2?: number | null;
      temperaturaC?: number | null;
      pressaoSistolica?: number | null;
      pressaoDiastolica?: number | null;
      pesoKg?: number | null;
      alturaCm?: number | null;
    },
  ) =>
    request<{ id: number; alertas: AlertaResponse[] }>(`/pacientes/${id}/sinais`, {
      method: 'POST',
      body: JSON.stringify(payload),
    }),

  listarAlertas: (pacienteId?: number) =>
    request<AlertaResponse[]>(pacienteId ? `/alertas?pacienteId=${pacienteId}` : '/alertas'),

  // Agendamentos
  listarAgendamentos: (filtros?: {
    pacienteId?: number;
    medicoLogin?: string;
    especialidade?: string;
    dataInicio?: string;
    dataFim?: string;
    status?: StatusAgendamento | '';
    tipo?: TipoAgendamento | '';
    incluirTodos?: boolean;
  }) => {
    const params = new URLSearchParams();
    if (filtros?.pacienteId) params.set('pacienteId', String(filtros.pacienteId));
    if (filtros?.medicoLogin) params.set('medicoLogin', filtros.medicoLogin);
    if (filtros?.especialidade) params.set('especialidade', filtros.especialidade);
    if (filtros?.dataInicio) params.set('dataInicio', filtros.dataInicio);
    if (filtros?.dataFim) params.set('dataFim', filtros.dataFim);
    if (filtros?.status) params.set('status', filtros.status);
    if (filtros?.tipo) params.set('tipo', filtros.tipo);
    if (filtros?.incluirTodos) params.set('incluirTodos', 'true');
    const qs = params.toString();
    return request<AgendamentoResponse[]>(`/agendamentos${qs ? `?${qs}` : ''}`);
  },

  dashboardResumo: () => request<DashboardResumoResponse>('/dashboard/resumo'),

  criarAgendamento: (payload: {
    pacienteId: number;
    tipo: TipoAgendamento;
    descricao: string;
    dataHora: string;
    medicoLogin?: string | null;
    especialidade?: string | null;
  }) =>
    request<AgendamentoResponse>('/agendamentos', {
      method: 'POST',
      body: JSON.stringify(payload),
    }),

  cancelarAgendamento: (id: number) =>
    request<AgendamentoResponse>(`/agendamentos/${id}/cancelar`, { method: 'PATCH' }),

  concluirAgendamento: (id: number) =>
    request<AgendamentoResponse>(`/agendamentos/${id}/concluir`, { method: 'PATCH' }),

  // Pré-triagem e Painel
  listarTriagens: (filtros?: {
    prioridade?: PrioridadeManchester | '';
    status?: StatusTriagem | '';
    medicoDestino?: string;
  }) => {
    const params = new URLSearchParams();
    if (filtros?.prioridade) params.set('prioridade', filtros.prioridade);
    if (filtros?.status) params.set('status', filtros.status);
    if (filtros?.medicoDestino) params.set('medicoDestino', filtros.medicoDestino);
    const qs = params.toString();
    return request<TriagemResponse[]>(`/triagens${qs ? `?${qs}` : ''}`);
  },

  registrarTriagem: (payload: {
    pacienteId: number;
    prioridade: PrioridadeManchester;
    sintomas: string;
    observacoes?: string;
    medicoDestino?: string;
    salaConsultorio?: string;
    pressaoReferencia?: string;
    temperaturaReferencia?: number | null;
    saturacaoReferencia?: number | null;
    dorEscala?: number | null;
  }) =>
    request<TriagemResponse>('/triagens', {
      method: 'POST',
      body: JSON.stringify(payload),
    }),

  chamarTriagem: (id: number, salaConsultorio?: string) =>
    request<TriagemResponse>(`/triagens/${id}/chamar`, {
      method: 'PATCH',
      body: JSON.stringify({ salaConsultorio: salaConsultorio ?? null }),
    }),

  alterarStatusTriagem: (id: number, status: StatusTriagem) =>
    request<TriagemResponse>(`/triagens/${id}/status`, {
      method: 'PATCH',
      body: JSON.stringify({ status }),
    }),

  painelChamada: () => request<PainelChamadaResponse>('/triagens/painel'),

  // Notificações
  listarNotificacoes: () => request<Notificacao[]>('/notificacoes'),
  contarNaoLidas: () => request<{ total: number }>('/notificacoes/nao-lidas'),
  marcarLida: (id: number) => request<void>(`/notificacoes/${id}/ler`, { method: 'PATCH' }),
  marcarTodasLidas: () => request<void>('/notificacoes/ler-todas', { method: 'PATCH' }),

  // Admin
  adminDashboard: () => request<AdminDashboardResponse>('/admin/dashboard'),
  adminUsuarios: () => request<UsuarioAdminResponse[]>('/admin/usuarios'),
  adminCriarUsuario: (payload: {
    login: string;
    senha: string;
    perfil: PerfilUsuario;
    nomeExibicao?: string;
    email?: string;
    telefone?: string;
    registroProfissional?: string;
    especialidade?: string;
    cpf?: string;
    pacienteId?: number | null;
  }) =>
    request<UsuarioAdminResponse>('/admin/usuarios', {
      method: 'POST',
      body: JSON.stringify(payload),
    }),
  adminAlterarAtivo: (id: number, ativo: boolean) =>
    request<UsuarioAdminResponse>(`/admin/usuarios/${id}/ativo`, {
      method: 'PATCH',
      body: JSON.stringify({ ativo }),
    }),
  adminResetarSenha: (id: number) =>
    request<{ senhaTemporaria: string; mensagem: string }>(`/admin/usuarios/${id}/reset-senha`, {
      method: 'POST',
    }),
  adminAuditoria: () => request<LogAuditoria[]>('/admin/auditoria'),
};

export async function buscarEnderecoPorCep(cep: string): Promise<{
  logradouro?: string;
  bairro?: string;
  localidade?: string;
  uf?: string;
} | null> {
  const limpo = cep.replace(/\D/g, '');
  if (limpo.length !== 8) return null;
  try {
    const res = await fetch(`https://viacep.com.br/ws/${limpo}/json/`);
    if (!res.ok) return null;
    const data = (await res.json()) as {
      erro?: boolean;
      logradouro?: string;
      bairro?: string;
      localidade?: string;
      uf?: string;
    };
    return data.erro ? null : data;
  } catch {
    return null;
  }
}
