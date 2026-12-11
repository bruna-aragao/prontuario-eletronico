import type { PrioridadeManchester } from '../types';

export function formatarData(iso?: string | null): string {
  if (!iso) return '—';
  const partes = iso.split('T')[0].split('-');
  if (partes.length === 3) {
    return `${partes[2]}/${partes[1]}/${partes[0]}`;
  }
  return iso;
}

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

export function iniciaisNome(nome?: string | null): string {
  if (!nome || !nome.trim()) return 'US';
  const partes = nome.trim().split(/\s+/);
  if (partes.length === 1) return partes[0].slice(0, 2).toUpperCase();
  return `${partes[0][0]}${partes[partes.length - 1][0]}`.toUpperCase();
}

export function formatarResponsavelSinal(autor?: string | null): string {
  if (!autor || !autor.trim()) return 'Equipe Clínica';
  if (autor.trim().toLowerCase() === 'simulador') return 'Monitor Multiparamétrico';
  return autor;
}
