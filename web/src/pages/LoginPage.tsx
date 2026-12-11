import React, { useState } from 'react';
import { ArrowRightLeft, BriefcaseMedical, KeyRound, LogIn, UserCircle2, UserPlus } from 'lucide-react';
import { useNavigate } from 'react-router-dom';
import { api, ApiError } from '../services/api';
import { useAuth } from '../contexts/AuthContext';
import type { PerfilUsuario, TipoAcesso } from '../types';
import { Button } from '../components/atoms/Button';
import { PasswordStrengthMeter } from '../components/atoms/PasswordStrengthMeter';
import { Modal } from '../components/molecules/Modal';
import { AuthLayout } from '../components/templates/AuthLayout';
import { validarForcaSenha } from '../utils/formatters';

/** Opções principais da tela de login: apenas acesso de Paciente ou Funcionário. */
const PORTAIS_ACESSO: Array<{
  tipo: TipoAcesso;
  titulo: string;
  subtitulo: string;
  icon: React.ReactNode;
}> = [
  {
    tipo: 'PACIENTE',
    titulo: 'Paciente',
    subtitulo: 'Consultas, exames e receitas',
    icon: <UserCircle2 className="h-4 w-4" />,
  },
  {
    tipo: 'FUNCIONARIO',
    titulo: 'Funcionário',
    subtitulo: 'Médico, recepção e admin',
    icon: <BriefcaseMedical className="h-4 w-4" />,
  },
];

/** Retorna a rota inicial do sistema de acordo com o perfil autenticado pela API. */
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

/**
 * Tela inicial de autenticação do sistema +saúde.
 * Separa o acesso entre Paciente e Funcionário, exibindo mensagem orientativa caso
 * um perfil tente acessar pelo botão incompatível.
 */
export const LoginPage: React.FC = () => {
  const { login } = useAuth();
  const navigate = useNavigate();

  const [tipoAcesso, setTipoAcesso] = useState<TipoAcesso>('PACIENTE');
  const [username, setUsername] = useState('');
  const [senha, setSenha] = useState('');
  const [erro, setErro] = useState<string | null>(null);
  const [entrando, setEntrando] = useState(false);

  // Estado do modal de autocadastro exclusivo para pacientes
  const [cadastroOpen, setCadastroOpen] = useState(false);
  const [cadNome, setCadNome] = useState('');
  const [cadNasc, setCadNasc] = useState('');
  const [cadEmail, setCadEmail] = useState('');
  const [cadTel, setCadTel] = useState('');
  const [cadLogin, setCadLogin] = useState('');
  const [cadSenha, setCadSenha] = useState('');
  const [cadConfirmaSenha, setCadConfirmaSenha] = useState('');
  const [cadErro, setCadErro] = useState<string | null>(null);
  const [cadSalvando, setCadSalvando] = useState(false);

  // Estado do modal de recuperação de senha em duas etapas
  const [recOpen, setRecOpen] = useState(false);
  const [recLogin, setRecLogin] = useState('');
  const [recDado, setRecDado] = useState('');
  const [recCodigo, setRecCodigo] = useState('');
  const [recNovaSenha, setRecNovaSenha] = useState('');
  const [recConfirmaSenha, setRecConfirmaSenha] = useState('');
  const [recEtapa, setRecEtapa] = useState<'SOLICITAR' | 'REDEFINIR'>('SOLICITAR');
  const [recMsg, setRecMsg] = useState<string | null>(null);
  const [recErro, setRecErro] = useState<string | null>(null);
  const [recLoading, setRecLoading] = useState(false);

  /** Alterna o botão de acesso (Paciente/Funcionário) e limpa avisos anteriores. */
  const selecionarPortal = (tipo: TipoAcesso) => {
    setTipoAcesso(tipo);
    setErro(null);
  };

  /** Envia as credenciais junto ao portal selecionado para validação no backend. */
  const handleLogin = async (e: React.FormEvent) => {
    e.preventDefault();
    setErro(null);
    setEntrando(true);
    try {
      const me = await login(username.trim(), senha, tipoAcesso);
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

  /** Cria uma conta nova apenas com perfil de paciente e autentica em seguida. */
  const handleAutocadastro = async (e: React.FormEvent) => {
    e.preventDefault();
    setCadErro(null);
    const erros = validarForcaSenha(cadLogin, cadSenha);
    if (erros.length > 0) {
      setCadErro(`Senha fora dos requisitos: ${erros.join(', ')}.`);
      return;
    }
    if (cadSenha !== cadConfirmaSenha) {
      setCadErro('As senhas digitadas não coincidem. Verifique e tente novamente.');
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
      const me = await login(cadLogin, cadSenha, 'PACIENTE');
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
    if (recNovaSenha !== recConfirmaSenha) {
      setRecErro('As senhas digitadas não coincidem. Confira os dois campos.');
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

  const portalSugeridoPorErro: TipoAcesso | null = erro?.includes('botão "Funcionário"')
    ? 'FUNCIONARIO'
    : erro?.includes('botão "Paciente"')
      ? 'PACIENTE'
      : null;

  return (
    <AuthLayout>
      <div className="animate-fadeInUp w-full max-w-md rounded-xl border border-slate-200 bg-white p-7 shadow-xl sm:p-8">
        {/* Marca tipográfica +saúde */}
        <div className="mb-6 border-b border-slate-100 pb-5">
          <div className="flex items-center gap-1.5">
            <svg viewBox="0 0 24 24" className="h-6 w-6 shrink-0" aria-hidden="true">
              <rect x="9.5" y="2" width="5" height="20" rx="1.2" fill="#0D5C63" />
              <rect x="2" y="9.5" width="20" height="5" rx="1.2" fill="#0D5C63" />
            </svg>
            <h1 className="text-[26px] font-bold leading-none tracking-[-0.03em] text-[#08474D]">
              saúde
            </h1>
          </div>
          <p className="mt-1.5 text-xs text-slate-500">
            Sistema Integrado de Prontuário Eletrônico
          </p>
        </div>

        {/* Seletor exclusivo de dois modos: Paciente ou Funcionário */}
        <div className="mb-5">
          <span className="mb-2 block text-[11px] font-semibold uppercase tracking-wide text-slate-500">
            Tipo de acesso
          </span>
          <div className="grid grid-cols-2 gap-2 rounded-xl bg-slate-100 p-1.5" role="tablist">
            {PORTAIS_ACESSO.map((item) => {
              const ativo = tipoAcesso === item.tipo;
              return (
                <button
                  key={item.tipo}
                  type="button"
                  role="tab"
                  aria-selected={ativo}
                  onClick={() => selecionarPortal(item.tipo)}
                  className={`tap-feedback flex flex-col items-start rounded-lg px-3 py-2.5 text-left ${
                    ativo
                      ? 'bg-[#0D5C63] text-white shadow-sm'
                      : 'text-slate-600 hover:bg-white/80 hover:text-slate-900'
                  }`}
                >
                  <span className="flex items-center gap-1.5 text-xs font-semibold">
                    {item.icon}
                    {item.titulo}
                  </span>
                  <span
                    className={`mt-0.5 text-[10px] ${
                      ativo ? 'text-teal-100' : 'text-slate-400'
                    }`}
                  >
                    {item.subtitulo}
                  </span>
                </button>
              );
            })}
          </div>
        </div>

        {erro && (
          <div
            role="alert"
            className="animate-popIn mb-4 rounded-lg border border-red-200 bg-red-50 p-3 text-xs font-medium text-red-700"
          >
            <p>{erro}</p>
            {portalSugeridoPorErro && (
              <button
                type="button"
                onClick={() => selecionarPortal(portalSugeridoPorErro)}
                className="tap-feedback mt-2 inline-flex items-center gap-1 rounded-md border border-red-300 bg-white px-2.5 py-1 text-[11px] font-semibold text-[#08474D] hover:bg-slate-50"
              >
                <ArrowRightLeft className="h-3 w-3" />
                Trocar para {portalSugeridoPorErro === 'FUNCIONARIO' ? 'Funcionário' : 'Paciente'}
              </button>
            )}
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
              className="w-full rounded-lg border border-slate-300 px-3.5 py-2.5 text-sm text-slate-800 transition-colors focus:border-[#0D5C63] focus:outline-none focus:ring-2 focus:ring-[#0D5C63]/20"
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
                className="tap-feedback inline-flex items-center gap-1 text-xs font-semibold text-[#0D5C63] hover:underline"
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
              className="w-full rounded-lg border border-slate-300 px-3.5 py-2.5 text-sm text-slate-800 transition-colors focus:border-[#0D5C63] focus:outline-none focus:ring-2 focus:ring-[#0D5C63]/20"
            />
          </div>

          <Button type="submit" size="lg" className="w-full" loading={entrando}>
            <LogIn className="h-4 w-4" />
            {tipoAcesso === 'PACIENTE' ? 'Entrar como Paciente' : 'Entrar como Funcionário'}
          </Button>
        </form>

        <div className="mt-5 flex flex-wrap items-center justify-between gap-2 border-t border-slate-100 pt-4">
          {tipoAcesso === 'PACIENTE' ? (
            <>
              <span className="text-xs text-slate-500">Primeiro acesso do paciente?</span>
              <Button type="button" variant="lime" size="sm" onClick={() => setCadastroOpen(true)}>
                <UserPlus className="h-4 w-4" />
                Criar conta de paciente
              </Button>
            </>
          ) : (
            <p className="w-full text-center text-[11px] text-slate-500">
              Acesso exclusivo para médicos, recepção e administração da unidade.
            </p>
          )}
        </div>
      </div>

      {/* Modal Autocadastro Paciente */}
      <Modal
        open={cadastroOpen}
        onClose={() => setCadastroOpen(false)}
        title="Criar Conta no Portal do Paciente"
        subtitle="Cadastro exclusivo para pacientes. Contas de funcionários são criadas pela administração."
        maxWidth="max-w-lg"
      >
        {cadErro && (
          <div className="animate-popIn mb-3 rounded-lg bg-red-50 p-3 text-xs font-medium text-red-700">
            {cadErro}
          </div>
        )}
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
          <div>
            <label className="mb-1 block text-xs font-medium text-slate-700">Confirmar senha *</label>
            <input
              type="password"
              required
              value={cadConfirmaSenha}
              onChange={(e) => setCadConfirmaSenha(e.target.value)}
              placeholder="Repita a senha digitada acima"
              className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
            />
            {cadConfirmaSenha.length > 0 && (
              <p
                className={`mt-1 flex items-center gap-1 text-[11px] font-medium ${
                  cadSenha === cadConfirmaSenha ? 'text-emerald-700' : 'text-red-600'
                }`}
              >
                <i
                  className={`bi ${
                    cadSenha === cadConfirmaSenha ? 'bi-check-circle-fill' : 'bi-x-circle-fill'
                  }`}
                  aria-hidden="true"
                />
                {cadSenha === cadConfirmaSenha ? 'As senhas coincidem' : 'As senhas não coincidem'}
              </p>
            )}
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
        {recErro && (
          <div className="animate-popIn mb-3 rounded-lg bg-red-50 p-3 text-xs font-medium text-red-700">
            {recErro}
          </div>
        )}
        {recMsg && (
          <div className="animate-popIn mb-3 rounded-lg bg-emerald-50 p-3 text-xs font-medium text-emerald-700">
            {recMsg}
          </div>
        )}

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
                className="tap-feedback text-xs font-semibold text-[#0D5C63] hover:underline"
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
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">Confirmar nova senha</label>
              <input
                type="password"
                required
                value={recConfirmaSenha}
                onChange={(e) => setRecConfirmaSenha(e.target.value)}
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
            <PasswordStrengthMeter login={recLogin} senha={recNovaSenha} />
            <div className="flex justify-between pt-2">
              <button
                type="button"
                onClick={() => setRecEtapa('SOLICITAR')}
                className="tap-feedback text-xs font-semibold text-slate-600 hover:underline"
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
    </AuthLayout>
  );
};
