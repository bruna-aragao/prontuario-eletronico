import React, { useState } from 'react';
import { ShieldCheck } from 'lucide-react';
import { useNavigate } from 'react-router-dom';
import { api, ApiError } from '../services/api';
import { useAuth } from '../contexts/AuthContext';
import { Button } from '../components/atoms/Button';
import { PasswordStrengthMeter } from '../components/atoms/PasswordStrengthMeter';
import { validarForcaSenha } from '../utils/formatters';
import { rotaInicialPerfil } from './LoginPage';

export const TrocarSenhaPage: React.FC = () => {
  const { user, refreshMe, logout } = useAuth();
  const navigate = useNavigate();

  const [senhaAtual, setSenhaAtual] = useState('');
  const [novaSenha, setNovaSenha] = useState('');
  const [confirma, setConfirma] = useState('');
  const [erro, setErro] = useState<string | null>(null);
  const [salvando, setSalvando] = useState(false);

  if (!user) return null;

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setErro(null);
    const erros = validarForcaSenha(user.login, novaSenha);
    if (erros.length > 0) {
      setErro(`Senha fora da política de segurança: ${erros.join(', ')}.`);
      return;
    }
    if (novaSenha !== confirma) {
      setErro('A confirmação de senha não confere.');
      return;
    }
    setSalvando(true);
    try {
      await api.alterarSenha(senhaAtual, novaSenha);
      const atualizado = await refreshMe();
      navigate(rotaInicialPerfil(atualizado?.perfil ?? user.perfil));
    } catch (err) {
      setErro(err instanceof ApiError ? err.message : 'Erro ao redefinir a senha inicial.');
    } finally {
      setSalvando(false);
    }
  };

  return (
    <div className="flex min-h-screen items-center justify-center bg-[#F4F7F6] p-4">
      <div className="w-full max-w-md rounded-3xl border border-slate-200 bg-white p-7 shadow-xl">
        <div className="mb-5 flex items-center gap-3">
          <div className="flex h-11 w-11 items-center justify-center rounded-2xl bg-[#D4EE8B] text-[#08474D]">
            <ShieldCheck className="h-6 w-6" />
          </div>
          <div>
            <h1 className="text-lg font-bold text-[#08474D]">Troca Obrigatória de Senha</h1>
            <p className="text-xs text-slate-500">
              Primeiro acesso detectado para <strong>{user.login}</strong>. Crie uma senha pessoal.
            </p>
          </div>
        </div>

        {erro && <div className="mb-4 rounded-xl bg-red-50 p-3 text-xs font-medium text-red-700">{erro}</div>}

        <form onSubmit={handleSubmit} className="space-y-3.5">
          <div>
            <label className="mb-1 block text-xs font-medium text-slate-700">Senha provisória atual *</label>
            <input
              type="password"
              required
              value={senhaAtual}
              onChange={(e) => setSenhaAtual(e.target.value)}
              className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
            />
          </div>
          <div>
            <label className="mb-1 block text-xs font-medium text-slate-700">Nova senha pessoal *</label>
            <input
              type="password"
              required
              value={novaSenha}
              onChange={(e) => setNovaSenha(e.target.value)}
              className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
            />
          </div>
          <PasswordStrengthMeter login={user.login} senha={novaSenha} />
          <div>
            <label className="mb-1 block text-xs font-medium text-slate-700">Confirmar nova senha *</label>
            <input
              type="password"
              required
              value={confirma}
              onChange={(e) => setConfirma(e.target.value)}
              className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
            />
          </div>
          <div className="flex items-center justify-between pt-2">
            <button
              type="button"
              onClick={() => {
                logout();
                navigate('/login');
              }}
              className="text-xs font-medium text-slate-500 hover:underline"
            >
              Voltar ao login
            </button>
            <Button type="submit" loading={salvando}>
              Salvar nova senha e continuar
            </Button>
          </div>
        </form>
      </div>
    </div>
  );
};
