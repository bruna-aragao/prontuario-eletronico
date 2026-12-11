import React, { useState } from 'react';
import { KeyRound, LogIn, Shield, Stethoscope, UserCircle2, UserPlus, ClipboardList } from 'lucide-react';
import { useNavigate } from 'react-router-dom';
import { api, ApiError } from '../services/api';
import { useAuth } from '../contexts/AuthContext';
import type { PerfilUsuario } from '../types';
import { Button } from '../components/atoms/Button';
import { PasswordStrengthMeter } from '../components/atoms/PasswordStrengthMeter';
import { Modal } from '../components/molecules/Modal';
import { validarForcaSenha } from '../utils/formatters';

const PERFIS: Array<{
  perfil: PerfilUsuario;
  titulo: string;
  icon: React.ReactNode;
}> = [
  { perfil: 'PACIENTE', titulo: 'Paciente', icon: <UserCircle2 className="h-4 w-4" /> },
  { perfil: 'RECEPCAO', titulo: 'Recepção', icon: <ClipboardList className="h-4 w-4" /> },
  { perfil: 'MEDICO', titulo: 'Médico(a)', icon: <Stethoscope className="h-4 w-4" /> },
  { perfil: 'ADMIN', titulo: 'Admin', icon: <Shield className="h-4 w-4" /> },
];

export function rotaInicialPerfil(perfil: PerfilUsuario): string {
  switch (perfil) {
    case 'ADMIN':
      return '/admin';
    case 'RECEPCAO':
      return '/recepcao';
    case 'MEDICO':
      return '/medico';
    default:
      return '/paciente';
  }
}

export const LoginPage: React.FC = () => {
  const { login } = useAuth();
  const navigate = useNavigate();

  const [perfilSelecionado, setPerfilSelecionado] = useState<PerfilUsuario>('PACIENTE');
  const [username, setUsername] = useState('');
  const [senha, setSenha] = useState('');
  const [erro, setErro] = useState<string | null>(null);
  const [entrando, setEntrando] = useState(false);

  // Modal autocadastro paciente
  const [cadastroOpen, setCadastroOpen] = useState(false);
  const [cadNome, setCadNome] = useState('');
  const [cadNasc, setCadNasc] = useState('');
  const [cadEmail, setCadEmail] = useState('');
  const [cadTel, setCadTel] = useState('');
  const [cadLogin, setCadLogin] = useState('');
  const [cadSenha, setCadSenha] = useState('');
  const [cadErro, setCadErro] = useState<string | null>(null);
  const [cadSalvando, setCadSalvando] = useState(false);

  // Modal esqueci senha
  const [recOpen, setRecOpen] = useState(false);
  const [recLogin, setRecLogin] = useState('');
  const [recDado, setRecDado] = useState('');
  const [recCodigo, setRecCodigo] = useState('');
  const [recNovaSenha, setRecNovaSenha] = useState('');
  const [recEtapa, setRecEtapa] = useState<'SOLICITAR' | 'REDEFINIR'>('SOLICITAR');
  const [recMsg, setRecMsg] = useState<string | null>(null);
  const [recErro, setRecErro] = useState<string | null>(null);
  const [recLoading, setRecLoading] = useState(false);

  const handleLogin = async (e: React.FormEvent) => {
    e.preventDefault();
    setErro(null);
    setEntrando(true);
    try {
      const me = await login(username.trim(), senha);
      if (me.precisaTrocarSenha) {
        navigate('/trocar-senha');
      } else {
        navigate(rotaInicialPerfil(me.perfil));
      }
    } catch (err) {
      setErro(err instanceof ApiError ? err.message : 'Usuário ou senha inválidos.');
    } finally {
      setEntrando(false);
    }
  };

  const handleAutocadastro = async (e: React.FormEvent) => {
    e.preventDefault();
    setCadErro(null);
    const erros = validarForcaSenha(cadLogin, cadSenha);
    if (erros.length > 0) {
      setCadErro(`Senha fora dos requisitos: ${erros.join(', ')}.`);
      return;
    }
    setCadSalvando(true);
    try {
      await api.autocadastrarPaciente({
        nome: cadNome,
        dataNascimento: cadNasc,
        email: cadEmail || undefined,
        telefone: cadTel || undefined,
        login: cadLogin,
        senha: cadSenha,
      });
      const me = await login(cadLogin, cadSenha);
      setCadastroOpen(false);
      navigate(rotaInicialPerfil(me.perfil));
    } catch (err) {
      setCadErro(err instanceof ApiError ? err.message : 'Não foi possível concluir o cadastro.');
    } finally {
      setCadSalvando(false);
    }
  };

  const handleSolicitarCodigo = async (e: React.FormEvent) => {
    e.preventDefault();
    setRecErro(null);
    setRecMsg(null);
    setRecLoading(true);
    try {
      const r = await api.solicitarRecuperacao(recLogin, recDado);
      setRecMsg(r.mensagem);
      setRecEtapa('REDEFINIR');
    } catch (err) {
      setRecErro(err instanceof ApiError ? err.message : 'Erro ao solicitar código.');
    } finally {
      setRecLoading(false);
    }
  };

  const handleRedefinir = async (e: React.FormEvent) => {
    e.preventDefault();
    setRecErro(null);
    setRecMsg(null);
    const erros = validarForcaSenha(recLogin, recNovaSenha);
    if (erros.length > 0) {
      setRecErro(`Nova senha inválida: ${erros.join(', ')}.`);
      return;
    }
    setRecLoading(true);
    try {
      const r = await api.redefinirSenhaToken(recLogin, recCodigo, recNovaSenha);
      setRecMsg(r.mensagem);
      setUsername(recLogin);
      setTimeout(() => setRecOpen(false), 1200);
    } catch (err) {
      setRecErro(err instanceof ApiError ? err.message : 'Código inválido ou expirado.');
    } finally {
      setRecLoading(false);
    }
  };

  return (
    <div className="relative flex min-h-screen flex-col justify-between overflow-hidden bg-gradient-to-br from-[#063A3F] via-[#08474D] to-[#0D5C63]">
      <div className="h-1.5 w-full bg-[#D4EE8B]" />

      {/* Traçado ECG institucional sutil ao fundo */}
      <svg
        viewBox="0 0 1200 180"
        preserveAspectRatio="none"
        className="pointer-events-none absolute inset-x-0 top-1/2 -translate-y-1/2 h-44 w-full opacity-[0.09]"
      >
        <path
          d="M 0 95 L 180 95 L 210 68 L 235 95 L 285 95 L 305 128 L 330 22 L 355 152 L 380 95 L 540 95 L 570 68 L 595 95 L 645 95 L 665 128 L 690 22 L 715 152 L 740 95 L 920 95 L 950 68 L 975 95 L 1025 95 L 1045 128 L 1070 22 L 1095 152 L 1120 95 L 1200 95"
          fill="none"
          stroke="#D4EE8B"
          strokeWidth="3"
          strokeLinecap="round"
          strokeLinejoin="round"
        />
      </svg>

      <main className="relative z-10 flex flex-1 items-center justify-center px-4 py-8">
        <div className="w-full max-w-md rounded-xl border border-slate-200 bg-white p-7 shadow-lg sm:p-8">
          <div className="mb-6 flex items-center gap-3.5 border-b border-slate-100 pb-5">
            <div className="flex h-11 w-11 shrink-0 items-center justify-center rounded-xl bg-[#0D5C63] shadow-sm">
              <svg viewBox="0 0 32 32" className="h-6 w-6">
                <rect x="13" y="5" width="6" height="22" rx="1.5" fill="#D4EE8B" />
                <rect x="5" y="13" width="22" height="6" rx="1.5" fill="#D4EE8B" />
              </svg>
            </div>
            <div>
              <h1 className="text-xl font-bold tracking-tight text-[#08474D]">VidaPlus Saúde</h1>
              <p className="text-xs text-slate-500">Sistema Integrado de Prontuário Eletrônico</p>
            </div>
          </div>

          <div className="mb-5">
            <span className="mb-2 block text-[11px] font-semibold uppercase tracking-wide text-slate-500">
              Perfil de acesso
            </span>
            <div className="grid grid-cols-4 gap-1.5 rounded-lg bg-slate-100 p-1">
              {PERFIS.map((item) => {
                const ativo = perfilSelecionado === item.perfil;
                return (
                  <button
                    key={item.perfil}
                    type="button"
                    onClick={() => setPerfilSelecionado(item.perfil)}
                    className={`flex flex-col items-center justify-center gap-1 rounded-md px-2 py-2 text-[11px] font-semibold transition ${
                      ativo
                        ? 'bg-[#0D5C63] text-white shadow-sm'
                        : 'text-slate-600 hover:bg-white/70 hover:text-slate-900'
                    }`}
                  >
                    {item.icon}
                    <span>{item.titulo}</span>
                  </button>
                );
              })}
            </div>
          </div>

          {erro && (
            <div className="mb-4 rounded-lg border border-red-200 bg-red-50 p-3 text-xs font-medium text-red-700">
              {erro}
            </div>
          )}

          <form onSubmit={handleLogin} className="space-y-4">
            <div>
              <label className="mb-1.5 block text-xs font-semibold text-slate-700">Usuário</label>
              <input
                required
                autoComplete="username"
                value={username}
                onChange={(e) => setUsername(e.target.value)}
                placeholder="Informe seu usuário ou matrícula"
                className="w-full rounded-lg border border-slate-300 px-3.5 py-2.5 text-sm text-slate-800 focus:border-[#0D5C63] focus:outline-none focus:ring-2 focus:ring-[#0D5C63]/20"
              />
            </div>

            <div>
              <div className="mb-1.5 flex items-center justify-between">
                <label className="text-xs font-semibold text-slate-700">Senha</label>
                <button
                  type="button"
                  onClick={() => {
                    setRecOpen(true);
                    setRecEtapa('SOLICITAR');
                    setRecLogin(username);
                    setRecErro(null);
                    setRecMsg(null);
                  }}
                  className="inline-flex items-center gap-1 text-xs font-semibold text-[#0D5C63] hover:underline"
                >
                  <KeyRound className="h-3.5 w-3.5" />
                  Esqueci minha senha
                </button>
              </div>
              <input
                type="password"
                required
                autoComplete="current-password"
                value={senha}
                onChange={(e) => setSenha(e.target.value)}
                placeholder="Digite sua senha"
                className="w-full rounded-lg border border-slate-300 px-3.5 py-2.5 text-sm text-slate-800 focus:border-[#0D5C63] focus:outline-none focus:ring-2 focus:ring-[#0D5C63]/20"
              />
            </div>

            <Button type="submit" size="lg" className="w-full" loading={entrando}>
              <LogIn className="h-4 w-4" />
              Entrar como {PERFIS.find((p) => p.perfil === perfilSelecionado)?.titulo}
            </Button>
          </form>

          <div className="mt-5 flex flex-wrap items-center justify-between gap-2 border-t border-slate-100 pt-4">
            <span className="text-xs text-slate-500">Primeiro acesso do paciente?</span>
            <Button type="button" variant="lime" size="sm" onClick={() => setCadastroOpen(true)}>
              <UserPlus className="h-4 w-4" />
              Criar conta de paciente
            </Button>
          </div>
        </div>
      </main>

      <footer className="relative z-10 pb-4 text-center text-[11px] text-teal-100/80">
        VidaPlus Saúde · Atendimento Clínico Integrado
      </footer>

      {/* Modal Autocadastro Paciente */}
      <Modal
        open={cadastroOpen}
        onClose={() => setCadastroOpen(false)}
        title="Criar Conta no Portal do Paciente"
        subtitle="Cadastro exclusivo para pacientes. Acessos profissionais são liberados pela administração."
        maxWidth="max-w-lg"
      >
        {cadErro && <div className="mb-3 rounded-lg bg-red-50 p-3 text-xs font-medium text-red-700">{cadErro}</div>}
        <form onSubmit={handleAutocadastro} className="space-y-3">
          <div>
            <label className="mb-1 block text-xs font-medium text-slate-700">Nome completo *</label>
            <input
              required
              value={cadNome}
              onChange={(e) => setCadNome(e.target.value)}
              className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
            />
          </div>
          <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">Data de nascimento *</label>
              <input
                type="date"
                required
                value={cadNasc}
                onChange={(e) => setCadNasc(e.target.value)}
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">Telefone</label>
              <input
                value={cadTel}
                onChange={(e) => setCadTel(e.target.value)}
                placeholder="(00) 00000-0000"
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
          </div>
          <div>
            <label className="mb-1 block text-xs font-medium text-slate-700">E-mail</label>
            <input
              type="email"
              value={cadEmail}
              onChange={(e) => setCadEmail(e.target.value)}
              className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
            />
          </div>
          <div>
            <label className="mb-1 block text-xs font-medium text-slate-700">Login desejado *</label>
            <input
              required
              value={cadLogin}
              onChange={(e) => setCadLogin(e.target.value)}
              placeholder="nome.sobrenome"
              className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
            />
          </div>
          <div>
            <label className="mb-1 block text-xs font-medium text-slate-700">Senha *</label>
            <input
              type="password"
              required
              value={cadSenha}
              onChange={(e) => setCadSenha(e.target.value)}
              className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
            />
          </div>
          <PasswordStrengthMeter login={cadLogin} senha={cadSenha} />
          <div className="flex justify-end gap-2 pt-2">
            <Button type="button" variant="ghost" onClick={() => setCadastroOpen(false)}>
              Cancelar
            </Button>
            <Button type="submit" loading={cadSalvando}>
              Concluir cadastro e entrar
            </Button>
          </div>
        </form>
      </Modal>

      {/* Modal Esqueci minha senha */}
      <Modal
        open={recOpen}
        onClose={() => setRecOpen(false)}
        title="Recuperação de Senha"
        subtitle="Informe seu usuário e confirme seu e-mail ou CPF cadastrado para receber um código de verificação."
        maxWidth="max-w-md"
      >
        {recErro && <div className="mb-3 rounded-lg bg-red-50 p-3 text-xs font-medium text-red-700">{recErro}</div>}
        {recMsg && <div className="mb-3 rounded-lg bg-emerald-50 p-3 text-xs font-medium text-emerald-700">{recMsg}</div>}

        {recEtapa === 'SOLICITAR' ? (
          <form onSubmit={handleSolicitarCodigo} className="space-y-3">
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">Usuário</label>
              <input
                required
                value={recLogin}
                onChange={(e) => setRecLogin(e.target.value)}
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">E-mail ou CPF cadastrado</label>
              <input
                required
                value={recDado}
                onChange={(e) => setRecDado(e.target.value)}
                placeholder="nome@dominio.com ou 000.000.000-00"
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
            <div className="flex justify-between pt-2">
              <button
                type="button"
                onClick={() => setRecEtapa('REDEFINIR')}
                className="text-xs font-semibold text-[#0D5C63] hover:underline"
              >
                Já possuo um código
              </button>
              <Button type="submit" loading={recLoading}>
                Solicitar código
              </Button>
            </div>
          </form>
        ) : (
          <form onSubmit={handleRedefinir} className="space-y-3">
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">Usuário</label>
              <input
                required
                value={recLogin}
                onChange={(e) => setRecLogin(e.target.value)}
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">Código de verificação (8 caracteres)</label>
              <input
                required
                value={recCodigo}
                onChange={(e) => setRecCodigo(e.target.value.toUpperCase())}
                placeholder="XXXXXXXX"
                className="w-full rounded-lg border border-slate-300 px-3 py-2 font-mono text-sm uppercase"
              />
            </div>
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">Nova senha</label>
              <input
                type="password"
                required
                value={recNovaSenha}
                onChange={(e) => setRecNovaSenha(e.target.value)}
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
            <PasswordStrengthMeter login={recLogin} senha={recNovaSenha} />
            <div className="flex justify-between pt-2">
              <button
                type="button"
                onClick={() => setRecEtapa('SOLICITAR')}
                className="text-xs font-semibold text-slate-600 hover:underline"
              >
                Voltar
              </button>
              <Button type="submit" loading={recLoading}>
                Redefinir senha
              </Button>
            </div>
          </form>
        )}
      </Modal>
    </div>
  );
};
