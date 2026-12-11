import type { PrioridadeManchester } from '../types';

/** Converte data ISO (AAAA-MM-DD) para formato brasileiro (DD/MM/AAAA). */
export function formatarData(iso?: string | null): string {
  if (!iso) return '—';
  const partes = iso.split('T')[0].split('-');
  if (partes.length === 3) {
    return `${partes[2]}/${partes[1]}/${partes[0]}`;
  }
  return iso;
}

/** Converte data/hora ISO para exibição amigável em português (DD/MM/AAAA HH:mm). */
export function formatarDataHora(iso?: string | null): string {
  if (!iso) return '—';
  const d = new Date(iso);
  if (Number.isNaN(d.getTime())) return iso;
  return d.toLocaleString('pt-BR', {
    day: '2-digit',
    month: '2-digit',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
  });
}

/** Calcula a idade em anos completos a partir da data de nascimento. */
export function calcularIdade(dataNascimento?: string | null): number | null {
  if (!dataNascimento) return null;
  const hoje = new Date();
  const nasc = new Date(`${dataNascimento}T00:00:00`);
  if (Number.isNaN(nasc.getTime())) return null;
  let idade = hoje.getFullYear() - nasc.getFullYear();
  const m = hoje.getMonth() - nasc.getMonth();
  if (m < 0 || (m === 0 && hoje.getDate() < nasc.getDate())) {
    idade -= 1;
  }
  return idade;
}

/** Verifica os requisitos mínimos de segurança definidos pelo backend para senhas. */
export function validarForcaSenha(login: string, senha: string): string[] {
  const erros: string[] = [];
  if (senha.length < 8) erros.push('Mínimo de 8 caracteres');
  if (!/[A-Z]/.test(senha)) erros.push('Ao menos 1 letra maiúscula');
  if (!/[a-z]/.test(senha)) erros.push('Ao menos 1 letra minúscula');
  if (!/[0-9]/.test(senha)) erros.push('Ao menos 1 número');
  if (!/[^A-Za-z0-9\s]/.test(senha)) erros.push('Ao menos 1 símbolo (ex: @ # ! $)');
  if (login.trim().length >= 3 && senha.toLowerCase().includes(login.trim().toLowerCase())) {
    erros.push('Não pode conter seu login');
  }
  return erros;
}

export const MANCHESTER_META: Record<
  PrioridadeManchester,
  { nome: string; tempo: string; badgeClass: string; borderClass: string }
> = {
  VERMELHO: {
    nome: 'Emergência',
    tempo: 'Imediato',
    badgeClass: 'bg-red-600 text-white',
    borderClass: 'border-l-4 border-l-red-600',
  },
  LARANJA: {
    nome: 'Muito Urgente',
    tempo: 'Até 10 min',
    badgeClass: 'bg-orange-500 text-white',
    borderClass: 'border-l-4 border-l-orange-500',
  },
  AMARELO: {
    nome: 'Urgente',
    tempo: 'Até 60 min',
    badgeClass: 'bg-amber-400 text-slate-900',
    borderClass: 'border-l-4 border-l-amber-400',
  },
  VERDE: {
    nome: 'Pouco Urgente',
    tempo: 'Até 120 min',
    badgeClass: 'bg-emerald-600 text-white',
    borderClass: 'border-l-4 border-l-emerald-600',
  },
  AZUL: {
    nome: 'Não Urgente',
    tempo: 'Até 240 min',
    badgeClass: 'bg-sky-600 text-white',
    borderClass: 'border-l-4 border-l-sky-600',
  },
};

/**
 * Extrai até duas iniciais do nome ignorando pronomes de tratamento (Dr., Dra., Sr., Sra.)
 * para evitar iniciais genéricas como "DS" em "Dr. Arthur Silva".
 */
export function iniciaisNome(nome?: string | null): string {
  if (!nome || !nome.trim()) return 'US';
  const ignorar = new Set(['dr', 'dr.', 'dra', 'dra.', 'sr', 'sr.', 'sra', 'sra.']);
  const partesBrutas = nome.trim().split(/\s+/);
  const partes = partesBrutas.filter((p) => !ignorar.has(p.toLowerCase()));
  const base = partes.length > 0 ? partes : partesBrutas;
  if (base.length === 1) return base[0].slice(0, 2).toUpperCase();
  return `${base[0][0]}${base[base.length - 1][0]}`.toUpperCase();
}

export function formatarResponsavelSinal(autor?: string | null): string {
  if (!autor || !autor.trim()) return 'Equipe Clínica';
  if (autor.trim().toLowerCase() === 'simulador') return 'Monitor Multiparamétrico';
  return autor;
}

/** Fallback genérico que transforma códigos como EXEMPLO_TECNICO em "Exemplo tecnico". */
function capitalizarFallback(codigo?: string | null): string {
  if (!codigo) return '—';
  return codigo
    .toLowerCase()
    .split('_')
    .map((p) => (p ? p.charAt(0).toUpperCase() + p.slice(1) : ''))
    .join(' ');
}

const REGRAS_ALERTA: Record<string, string> = {
  LIMITES_VITAIS: 'Alteração nos Sinais Vitais',
  FEBRE_COM_TAQUICARDIA: 'Febre Associada a Taquicardia',
  PRESSAO_ARTERIAL: 'Alteração de Pressão Arterial',
};

export function formatarRegraAlerta(regra: string): string {
  return REGRAS_ALERTA[regra] ?? capitalizarFallback(regra);
}

const SEVERIDADES: Record<string, string> = {
  CRITICA: 'Crítica',
  ALTA: 'Alta',
  MEDIA: 'Moderada',
  BAIXA: 'Baixa',
};

export function formatarSeveridade(sev: string): string {
  return SEVERIDADES[sev] ?? capitalizarFallback(sev);
}

const TIPOS_REGISTRO: Record<string, string> = {
  ATENDIMENTO: 'Evolução Clínica',
  RECEITA: 'Receita Médica',
  EXAME: 'Exame / Laudo',
};

export function formatarTipoRegistro(tipo: string): string {
  return TIPOS_REGISTRO[tipo] ?? capitalizarFallback(tipo);
}

const STATUS_TRIAGEM: Record<string, string> = {
  AGUARDANDO: 'Aguardando Chamada',
  CHAMADO: 'Chamado no Painel',
  EM_ATENDIMENTO: 'Em Atendimento',
  FINALIZADO: 'Concluído',
  CANCELADO: 'Cancelado',
};

export function formatarStatusTriagem(status: string): string {
  return STATUS_TRIAGEM[status] ?? capitalizarFallback(status);
}

const TIPOS_AGENDAMENTO: Record<string, string> = {
  CONSULTA: 'Consulta Médica',
  EXAME: 'Exame',
};

export function formatarTipoAgendamento(tipo: string): string {
  return TIPOS_AGENDAMENTO[tipo] ?? capitalizarFallback(tipo);
}

const STATUS_AGENDAMENTO: Record<string, string> = {
  AGENDADO: 'Agendado',
  CONCLUIDO: 'Concluído',
  CANCELADO: 'Cancelado',
};

export function formatarStatusAgendamento(status: string): string {
  return STATUS_AGENDAMENTO[status] ?? capitalizarFallback(status);
}

const PERFIS: Record<string, string> = {
  ADMIN: 'Administração',
  RECEPCAO: 'Recepção',
  MEDICO: 'Médico(a)',
  PACIENTE: 'Paciente',
};

export function formatarPerfil(perfil: string): string {
  return PERFIS[perfil] ?? capitalizarFallback(perfil);
}

const CATEGORIAS_NOTIFICACAO: Record<string, string> = {
  SEGURANCA: 'Segurança',
  PRONTUARIO: 'Prontuário',
  TRIAGEM: 'Fila e Triagem',
  AGENDAMENTO: 'Agendamento',
  ALERTA: 'Alerta Clínico',
  CONTA: 'Minha Conta',
};

export function formatarCategoriaNotificacao(cat: string): string {
  return CATEGORIAS_NOTIFICACAO[cat] ?? capitalizarFallback(cat);
}

const ACOES_AUDITORIA: Record<string, string> = {
  CRIACAO_ACESSO_PACIENTE: 'Liberação de Acesso ao Paciente',
  AUTOCADASTRO: 'Autocadastro de Paciente',
  ACEITE_TERMO_LGPD: 'Aceite do Termo LGPD',
  ATUALIZACAO_PERFIL: 'Atualização de Perfil',
  ALTERACAO_SENHA: 'Alteração de Senha',
  SOLICITACAO_RECUPERACAO_SENHA: 'Solicitação de Recuperação de Senha',
  REDEFINICAO_SENHA_TOKEN: 'Redefinição de Senha por Código',
  ADMIN_CRIOU_USUARIO: 'Criação de Usuário pelo Administrador',
  ADMIN_STATUS_USUARIO: 'Alteração de Situação da Conta',
  ADMIN_RESET_SENHA: 'Redefinição Administrativa de Senha',
  CRIACAO_PACIENTE: 'Cadastro de Paciente',
  EDICAO_PACIENTE: 'Atualização Cadastral de Paciente',
  VISUALIZACAO_PACIENTE: 'Consulta a Cadastro de Paciente',
  PRE_TRIAGEM: 'Registro de Pré-Triagem',
  CHAMADA_PAINEL: 'Chamada no Painel',
  STATUS_TRIAGEM: 'Atualização na Fila de Triagem',
  NOVO_REGISTRO_ATENDIMENTO: 'Registro de Evolução Clínica',
  NOVO_REGISTRO_RECEITA: 'Emissão de Receita Médica',
  NOVO_REGISTRO_EXAME: 'Inclusão de Exame no Prontuário',
  LEITURA_HISTORICO: 'Leitura de Histórico Clínico',
  DOWNLOAD_EXAME: 'Download de Anexo de Exame',
};

export function formatarAcaoAuditoria(acao: string): string {
  return ACOES_AUDITORIA[acao] ?? capitalizarFallback(acao);
}

/** Calcula o tempo decorrido em texto amigável (ex.: "12 min" ou "1h 15min") para a fila de espera. */
export function formatarTempoEspera(iso?: string | null): string {
  if (!iso) return 'Agora';
  const inicio = new Date(iso).getTime();
  if (Number.isNaN(inicio)) return '—';
  const diffMin = Math.max(0, Math.floor((Date.now() - inicio) / 60000));
  if (diffMin < 1) return 'Agora';
  if (diffMin < 60) return `${diffMin} min`;
  const h = Math.floor(diffMin / 60);
  const m = diffMin % 60;
  return m > 0 ? `${h}h ${m}min` : `${h}h`;
}
