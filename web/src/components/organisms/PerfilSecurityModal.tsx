import React, { useState } from 'react';
import { KeyRound, ShieldAlert, UserCheck } from 'lucide-react';
import { api, ApiError } from '../../services/api';
import { useAuth } from '../../contexts/AuthContext';
import { Modal } from '../molecules/Modal';
import { Button } from '../atoms/Button';
import { PasswordStrengthMeter } from '../atoms/PasswordStrengthMeter';
import { formatarDataHora, formatarPerfil, validarForcaSenha } from '../../utils/formatters';

interface PerfilSecurityModalProps {
  open: boolean;
  onClose: () => void;
  initialTab?: 'PERFIL' | 'SENHA' | 'RECUPERAR';
}

/**
 * Modal "Minha Conta" acessível pelo menu do usuário no cabeçalho.
 * Permite atualizar dados cadastrais, alterar a senha atual
 * ou solicitar recuperação de senha sem sair da sessão.
 */
export const PerfilSecurityModal: React.FC<PerfilSecurityModalProps> = ({
  open,
  onClose,
  initialTab = 'PERFIL',
}) => {
  const { user, refreshMe } = useAuth();
  const [aba, setAba] = useState<'PERFIL' | 'SENHA' | 'RECUPERAR'>(initialTab);

  const [nome, setNome] = useState('');
  const [email, setEmail] = useState('');
  const [telefone, setTelefone] = useState('');
  const [registroProf, setRegistroProf] = useState('');
  const [contatoEmergencia, setContatoEmergencia] = useState('');
  const [endereco, setEndereco] = useState('');

  const [senhaAtual, setSenhaAtual] = useState('');
  const [novaSenha, setNovaSenha] = useState('');
  const [confirmaSenha, setConfirmaSenha] = useState('');

  const [dadoConfirma, setDadoConfirma] = useState('');
  const [codigo, setCodigo] = useState('');
  const [novaSenhaToken, setNovaSenhaToken] = useState('');
  const [confirmaSenhaToken, setConfirmaSenhaToken] = useState('');
  const [codigoSolicitado, setCodigoSolicitado] = useState(false);

  const [msg, setMsg] = useState<string | null>(null);
  const [erro, setErro] = useState<string | null>(null);
  const [salvando, setSalvando] = useState(false);

  React.useEffect(() => {
    if (user && open) {
      setAba(initialTab);
      setNome(user.nomeExibicao ?? '');
      setEmail(user.email ?? '');
      setTelefone(user.telefone ?? '');
      setRegistroProf(user.registroProfissional ?? '');
      setContatoEmergencia(user.contatoEmergencia ?? '');
      setEndereco(user.endereco ?? '');
      setConfirmaSenhaToken('');
      setMsg(null);
      setErro(null);
    }
  }, [user, open, initialTab]);

  if (!user) return null;

  const salvarPerfil = async (e: React.FormEvent) => {
    e.preventDefault();
    setErro(null);
    setMsg(null);
    setSalvando(true);
    try {
      await api.atualizarPerfil({
        nomeExibicao: nome.trim(),
        email: email || null,
        telefone: telefone || null,
        registroProfissional: registroProf || null,
        contatoEmergencia: contatoEmergencia || null,
        endereco: endereco || null,
      });
      await refreshMe();
      setMsg('Dados do perfil atualizados com sucesso.');
    } catch (err) {
      setErro(err instanceof ApiError ? err.message : 'Não foi possível salvar os dados.');
    } finally {
      setSalvando(false);
    }
  };

  const alterarSenha = async (e: React.FormEvent) => {
    e.preventDefault();
    setErro(null);
    setMsg(null);
    const erros = validarForcaSenha(user.login, novaSenha);
    if (erros.length > 0) {
      setErro(`Senha fora da política: ${erros.join(', ')}.`);
      return;
    }
    if (novaSenha !== confirmaSenha) {
      setErro('A confirmação da nova senha não confere.');
      return;
    }
    setSalvando(true);
    try {
      await api.alterarSenha(senhaAtual, novaSenha);
      setSenhaAtual('');
      setNovaSenha('');
      setConfirmaSenha('');
      setMsg('Senha alterada com sucesso!');
    } catch (err) {
      setErro(err instanceof ApiError ? err.message : 'Erro ao alterar senha.');
    } finally {
      setSalvando(false);
    }
  };

  const solicitarToken = async (e: React.FormEvent) => {
    e.preventDefault();
    setErro(null);
    setMsg(null);
    setSalvando(true);
    try {
      const resp = await api.solicitarRecuperacao(user.login, dadoConfirma);
      setCodigoSolicitado(true);
      setMsg(resp.mensagem);
    } catch (err) {
      setErro(err instanceof ApiError ? err.message : 'Erro ao solicitar código.');
    } finally {
      setSalvando(false);
    }
  };

  const aplicarToken = async (e: React.FormEvent) => {
    e.preventDefault();
    setErro(null);
    setMsg(null);
    const erros = validarForcaSenha(user.login, novaSenhaToken);
    if (erros.length > 0) {
      setErro(`Nova senha inválida: ${erros.join(', ')}.`);
      return;
    }
    if (novaSenhaToken !== confirmaSenhaToken) {
      setErro('As senhas digitadas não coincidem.');
      return;
    }
    setSalvando(true);
    try {
      const resp = await api.redefinirSenhaToken(user.login, codigo, novaSenhaToken);
      setCodigo('');
      setNovaSenhaToken('');
      setConfirmaSenhaToken('');
      setMsg(resp.mensagem);
    } catch (err) {
      setErro(err instanceof ApiError ? err.message : 'Código inválido ou expirado.');
    } finally {
      setSalvando(false);
    }
  };

  return (
    <Modal
      open={open}
      onClose={onClose}
      title="Meu Perfil e Segurança da Conta"
      subtitle={`Usuário: ${user.login} (${formatarPerfil(user.perfil)})`}
      maxWidth="max-w-xl"
    >
      <div className="mb-4 flex gap-2 border-b border-slate-200 pb-3">
        <button
          type="button"
          onClick={() => { setAba('PERFIL'); setErro(null); setMsg(null); }}
          className={`inline-flex items-center gap-1.5 rounded-lg px-3 py-1.5 text-xs font-semibold ${
            aba === 'PERFIL' ? 'bg-[#0D5C63] text-white' : 'bg-slate-100 text-slate-600'
          }`}
        >
          <UserCheck className="h-3.5 w-3.5" /> Dados Cadastrais
        </button>
        <button
          type="button"
          onClick={() => { setAba('SENHA'); setErro(null); setMsg(null); }}
          className={`inline-flex items-center gap-1.5 rounded-lg px-3 py-1.5 text-xs font-semibold ${
            aba === 'SENHA' ? 'bg-[#0D5C63] text-white' : 'bg-slate-100 text-slate-600'
          }`}
        >
          <KeyRound className="h-3.5 w-3.5" /> Alterar Senha
        </button>
        <button
          type="button"
          onClick={() => { setAba('RECUPERAR'); setErro(null); setMsg(null); }}
          className={`inline-flex items-center gap-1.5 rounded-lg px-3 py-1.5 text-xs font-semibold ${
            aba === 'RECUPERAR' ? 'bg-[#0D5C63] text-white' : 'bg-slate-100 text-slate-600'
          }`}
        >
          <ShieldAlert className="h-3.5 w-3.5" /> Esqueci minha senha
        </button>
      </div>

      {erro && <div className="mb-3 rounded-lg bg-red-50 p-3 text-xs font-medium text-red-700">{erro}</div>}
      {msg && <div className="mb-3 rounded-lg bg-emerald-50 p-3 text-xs font-medium text-emerald-700">{msg}</div>}

      {aba === 'PERFIL' && (
        <form onSubmit={salvarPerfil} className="space-y-3">
          <div>
            <label className="mb-1 block text-xs font-medium text-slate-700">Nome completo *</label>
            <input
              required
              value={nome}
              onChange={(e) => setNome(e.target.value)}
              className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
            />
          </div>
          <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">E-mail</label>
              <input
                type="email"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">Telefone / WhatsApp</label>
              <input
                value={telefone}
                onChange={(e) => setTelefone(e.target.value)}
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
          </div>
          {(user.perfil === 'MEDICO' || user.perfil === 'ADMIN') && (
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">Registro profissional (CRM / Matrícula)</label>
              <input
                value={registroProf}
                onChange={(e) => setRegistroProf(e.target.value)}
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
          )}
          {user.perfil === 'PACIENTE' && (
            <>
              <div>
                <label className="mb-1 block text-xs font-medium text-slate-700">Contato de emergência</label>
                <input
                  value={contatoEmergencia}
                  onChange={(e) => setContatoEmergencia(e.target.value)}
                  className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                />
              </div>
              <div>
                <label className="mb-1 block text-xs font-medium text-slate-700">Endereço</label>
                <input
                  value={endereco}
                  onChange={(e) => setEndereco(e.target.value)}
                  className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                />
              </div>
              {user.termoLgpdAceito && (
                <div className="flex items-center gap-2 rounded-lg border border-emerald-200 bg-emerald-50 px-3 py-2 text-xs text-emerald-800">
                  <i className="bi bi-shield-check text-sm" aria-hidden="true" />
                  <span>
                    Termo LGPD aceito{' '}
                    {user.termoLgpdAceitoEm ? `em ${formatarDataHora(user.termoLgpdAceitoEm)}` : ''}
                  </span>
                </div>
              )}
            </>
          )}
          <div className="flex justify-end pt-2">
            <Button type="submit" loading={salvando}>Salvar alterações</Button>
          </div>
        </form>
      )}

      {aba === 'SENHA' && (
        <form onSubmit={alterarSenha} className="space-y-3">
          <div>
            <label className="mb-1 block text-xs font-medium text-slate-700">Senha atual *</label>
            <input
              type="password"
              required
              value={senhaAtual}
              onChange={(e) => setSenhaAtual(e.target.value)}
              className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
            />
          </div>
          <div>
            <label className="mb-1 block text-xs font-medium text-slate-700">Nova senha *</label>
            <input
              type="password"
              required
              value={novaSenha}
              onChange={(e) => setNovaSenha(e.target.value)}
              className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
            />
          </div>
          <PasswordStrengthMeter login={user.login} senha={novaSenha} />
          <div>
            <label className="mb-1 block text-xs font-medium text-slate-700">Confirmar nova senha *</label>
            <input
              type="password"
              required
              value={confirmaSenha}
              onChange={(e) => setConfirmaSenha(e.target.value)}
              className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
            />
          </div>
          <div className="flex justify-end pt-2">
            <Button type="submit" loading={salvando}>Atualizar senha</Button>
          </div>
        </form>
      )}

      {aba === 'RECUPERAR' && (
        <div className="space-y-4">
          <p className="text-xs text-slate-600">
            Esqueceu sua senha atual ou precisa redefinir via código de verificação? Confirme seu e-mail ou CPF cadastrado para gerar um código temporário de 15 minutos.
          </p>
          <form onSubmit={solicitarToken} className="space-y-2.5">
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">E-mail ou CPF cadastrado</label>
              <input
                required
                value={dadoConfirma}
                onChange={(e) => setDadoConfirma(e.target.value)}
                placeholder="ex: nome@email.com ou 123.456.789-01"
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
            <Button type="submit" variant="secondary" loading={salvando}>
              Gerar código de verificação
            </Button>
          </form>

          {codigoSolicitado && (
            <form onSubmit={aplicarToken} className="space-y-3 border-t border-slate-200 pt-3">
              <div>
                <label className="mb-1 block text-xs font-medium text-slate-700">Código recebido (8 dígitos)</label>
                <input
                  required
                  value={codigo}
                  onChange={(e) => setCodigo(e.target.value.toUpperCase())}
                  placeholder="EX: ABCD2345"
                  className="w-full rounded-lg border border-slate-300 px-3 py-2 font-mono text-sm uppercase"
                />
              </div>
              <div>
                <label className="mb-1 block text-xs font-medium text-slate-700">Nova senha</label>
                <input
                  type="password"
                  required
                  value={novaSenhaToken}
                  onChange={(e) => setNovaSenhaToken(e.target.value)}
                  className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                />
              </div>
              <PasswordStrengthMeter login={user.login} senha={novaSenhaToken} />
              <div>
                <label className="mb-1 block text-xs font-medium text-slate-700">Confirmar nova senha *</label>
                <input
                  type="password"
                  required
                  value={confirmaSenhaToken}
                  onChange={(e) => setConfirmaSenhaToken(e.target.value)}
                  className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                />
              </div>
              <Button type="submit" loading={salvando}>Redefinir senha com código</Button>
            </form>
          )}
        </div>
      )}
    </Modal>
  );
};
