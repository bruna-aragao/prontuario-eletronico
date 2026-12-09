import React, { useState } from 'react';
import { KeyRound, LogIn, Shield, Stethoscope, UserCircle2, UserPlus, ClipboardList } from 'lucide-react';
import { useNavigate } from 'react-router-dom';
import { api, ApiError } from '../services/api';
import { useAuth } from '../contexts/AuthContext';
import type { PerfilUsuario } from '../types';
import { Button } from '../components/atoms/Button';
import { PasswordStrengthMeter } from '../components/atoms/PasswordStrengthMeter';
import { EcgHeroAnimation } from '../components/molecules/EcgHeroAnimation';
import { Modal } from '../components/molecules/Modal';
import { validarForcaSenha } from '../utils/formatters';

const PERFIS: Array<{
  perfil: PerfilUsuario;
  titulo: string;
  sub: string;
  exemplo: string;
  icon: React.ReactNode;
}> = [
  {
    perfil: 'PACIENTE',
    titulo: 'Paciente',
    sub: 'Exames, receitas e agenda',
    exemplo: 'felipe',
    icon: <UserCircle2 className="h-5 w-5" />,
  },
  {
    perfil: 'RECEPCAO',
    titulo: 'Recepção',
    sub: 'Cadastros SUS e pré-triagem',
    exemplo: 'bruna',
    icon: <ClipboardList className="h-5 w-5" />,
  },
  {
    perfil: 'MEDICO',
    titulo: 'Médico(a)',
    sub: 'Prontuário e prescrições',
    exemplo: 'arthur',
    icon: <Stethoscope className="h-5 w-5" />,
  },
  {
    perfil: 'ADMIN',
    titulo: 'Admin',
    sub: 'Gestão, usuários e LGPD',
    exemplo: 'admin',
    icon: <Shield className="h-5 w-5" />,
  },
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
      setRecMsg(
        `${r.mensagem} Caso esteja em demonstração, o administrador também recebe o código na central de notificações.`,
      );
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
    <div className="min-h-screen bg-[#F4F7F6] p-4 sm:p-6 lg:p-10 flex items-center justify-center">
      <div className="mx-auto grid w-full max-w-6xl grid-cols-1 gap-6 lg:grid-cols-12">
        <div className="lg:col-span-6">
          <EcgHeroAnimation />
        </div>

        <div className="lg:col-span-6 flex flex-col justify-center rounded-3xl border border-slate-200 bg-white p-6 sm:p-8 shadow-xl">
          <div className="mb-6">
            <h2 className="text-2xl font-bold text-[#08474D]">Acessar o Sistema</h2>
            <p className="mt-1 text-sm text-slate-500">
              Selecione seu perfil ou preencha suas credenciais abaixo
            </p>
          </div>

          <div className="mb-5 grid grid-cols-2 gap-2.5 sm:grid-cols-4">
            {PERFIS.map((item) => {
              const ativo = perfilSelecionado === item.perfil;
              return (
                <button
                  key={item.perfil}
                  type="button"
                  onClick={() => {
                    setPerfilSelecionado(item.perfil);
                    setUsername(item.exemplo);
                  }}
                  className={`flex flex-col items-start rounded-xl border p-3 text-left transition ${
                    ativo
                      ? 'border-[#0D5C63] bg-[#E6F2F3] text-[#08474D] shadow-sm'
                      : 'border-slate-200 bg-white text-slate-600 hover:border-slate-300 hover:bg-slate-50'
                  }`}
                >
                  <div className={`mb-1.5 ${ativo ? 'text-[#0D5C63]' : 'text-slate-400'}`}>{item.icon}</div>
                  <span className="text-xs font-bold">{item.titulo}</span>
                  <span className="mt-0.5 text-[10px] leading-tight text-slate-500">{item.sub}</span>
                </button>
              );
            })}
          </div>

          {erro && (
            <div className="mb-4 rounded-xl border border-red-200 bg-red-50 p-3 text-xs font-medium text-red-700">
              {erro}
            </div>
          )}

          <form onSubmit={handleLogin} className="space-y-4">
            <div>
              <label className="mb-1 block text-xs font-semibold text-slate-700">Login de acesso</label>
              <input
                required
                value={username}
                onChange={(e) => setUsername(e.target.value)}
                placeholder="Ex: bruna, arthur, dra.helena, felipe ou admin"
                className="w-full rounded-xl border border-slate-300 px-3.5 py-2.5 text-sm focus:border-[#0D5C63] focus:outline-none focus:ring-2 focus:ring-[#0D5C63]/20"
              />
            </div>

            <div>
              <div className="mb-1 flex items-center justify-between">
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
                value={senha}
                onChange={(e) => setSenha(e.target.value)}
                placeholder="Digite sua senha"
                className="w-full rounded-xl border border-slate-300 px-3.5 py-2.5 text-sm focus:border-[#0D5C63] focus:outline-none focus:ring-2 focus:ring-[#0D5C63]/20"
              />
            </div>

            <Button type="submit" size="lg" className="w-full" loading={entrando}>
              <LogIn className="h-4 w-4" />
              Entrar como {PERFIS.find((p) => p.perfil === perfilSelecionado)?.titulo}
            </Button>
          </form>

          <div className="mt-5 flex flex-wrap items-center justify-between gap-2 border-t border-slate-100 pt-4">
            <span className="text-xs text-slate-500">Ainda não tem acesso de paciente?</span>
            <Button type="button" variant="lime" size="sm" onClick={() => setCadastroOpen(true)}>
              <UserPlus className="h-4 w-4" />
              Criar conta de paciente
            </Button>
          </div>

          <div className="mt-4 rounded-xl bg-slate-50 p-3 text-[11px] text-slate-600">
            <strong className="text-[#08474D]">Ambiente de demonstração (perfil dev):</strong> senha inicial{' '}
            <code className="rounded bg-white px-1.5 py-0.5 font-mono text-[#0D5C63]">senha123</code> · Médicos:{' '}
            <code className="font-mono">arthur</code>, <code className="font-mono">dra.helena</code>,{' '}
            <code className="font-mono">dr.carlos</code> · Recepção: <code className="font-mono">bruna</code> · Admin:{' '}
            <code className="font-mono">admin</code> · Paciente: <code className="font-mono">felipe</code>
          </div>
        </div>
      </div>

      {/* Modal Autocadastro Paciente */}
      <Modal
        open={cadastroOpen}
        onClose={() => setCadastroOpen(false)}
        title="Criar Conta no Portal do Paciente"
        subtitle="Exclusivo para pacientes. Contas da equipe são criadas pelo Administrador."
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
                placeholder="(79) 99999-0000"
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
              placeholder="ex: maria.silva"
              className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
            />
          </div>
          <div>
            <label className="mb-1 block text-xs font-medium text-slate-700">Senha forte *</label>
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
        subtitle="Solicite um código de verificação temporário usando seu e-mail ou CPF"
        maxWidth="max-w-md"
      >
        {recErro && <div className="mb-3 rounded-lg bg-red-50 p-3 text-xs font-medium text-red-700">{recErro}</div>}
        {recMsg && <div className="mb-3 rounded-lg bg-emerald-50 p-3 text-xs font-medium text-emerald-700">{recMsg}</div>}

        {recEtapa === 'SOLICITAR' ? (
          <form onSubmit={handleSolicitarCodigo} className="space-y-3">
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">Seu login</label>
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
                placeholder="ex: email@dominio.com ou 123.456.789-01"
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
            <div className="flex justify-between pt-2">
              <button
                type="button"
                onClick={() => setRecEtapa('REDEFINIR')}
                className="text-xs font-semibold text-[#0D5C63] hover:underline"
              >
                Já tenho um código
              </button>
              <Button type="submit" loading={recLoading}>
                Enviar código
              </Button>
            </div>
          </form>
        ) : (
          <form onSubmit={handleRedefinir} className="space-y-3">
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">Login</label>
              <input
                required
                value={recLogin}
                onChange={(e) => setRecLogin(e.target.value)}
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">Código de 8 caracteres</label>
              <input
                required
                value={recCodigo}
                onChange={(e) => setRecCodigo(e.target.value.toUpperCase())}
                placeholder="ABCD2345"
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
