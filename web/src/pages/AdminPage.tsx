import React, { useCallback, useEffect, useState } from 'react';
import { Activity, KeyRound, Printer, ShieldCheck, UserPlus, Users } from 'lucide-react';
import { api, ApiError } from '../services/api';
import { useAuth } from '../contexts/AuthContext';
import type {
  AdminDashboardResponse,
  LogAuditoria,
  PerfilUsuario,
  UsuarioAdminResponse,
} from '../types';
import { AppShell } from '../components/templates/AppShell';
import { Badge } from '../components/atoms/Badge';
import { Button } from '../components/atoms/Button';
import { Modal } from '../components/molecules/Modal';
import { PasswordStrengthMeter } from '../components/atoms/PasswordStrengthMeter';
import { PrintableDocumentModal } from '../components/organisms/PrintableDocumentModal';
import { formatarDataHora, validarForcaSenha } from '../utils/formatters';

/**
 * Painel do Administrador (+saúde).
 * Permite acompanhar indicadores em tempo real, gerenciar contas da equipe e pacientes,
 * redefinir senhas temporárias e consultar a trilha de auditoria do sistema.
 */
export const AdminPage: React.FC = () => {
  const { user } = useAuth();
  const [aba, setAba] = useState<'USUARIOS' | 'AUDITORIA'>('USUARIOS');
  const [dash, setDash] = useState<AdminDashboardResponse | null>(null);
  const [usuarios, setUsuarios] = useState<UsuarioAdminResponse[]>([]);
  const [auditoria, setAuditoria] = useState<LogAuditoria[]>([]);

  const [novoOpen, setNovoOpen] = useState(false);
  const [login, setLogin] = useState('');
  const [senha, setSenha] = useState('');
  const [perfil, setPerfil] = useState<PerfilUsuario>('MEDICO');
  const [nomeExibicao, setNomeExibicao] = useState('');
  const [especialidade, setEspecialidade] = useState('');
  const [crm, setCrm] = useState('');
  const [email, setEmail] = useState('');
  const [cpf, setCpf] = useState('');

  const [erro, setErro] = useState<string | null>(null);
  const [sucesso, setSucesso] = useState<string | null>(null);
  const [printOpen, setPrintOpen] = useState(false);

  const carregar = useCallback(async () => {
    const [d, u, a] = await Promise.all([
      api.adminDashboard(),
      api.adminUsuarios(),
      api.adminAuditoria(),
    ]);
    setDash(d);
    setUsuarios(u);
    setAuditoria(a);
  }, []);

  useEffect(() => {
    void carregar();
  }, [carregar]);

  const handleCriarUsuario = async (e: React.FormEvent) => {
    e.preventDefault();
    setErro(null);
    const erros = validarForcaSenha(login, senha);
    if (erros.length > 0) {
      setErro(`Senha fora dos requisitos: ${erros.join(', ')}.`);
      return;
    }
    try {
      await api.adminCriarUsuario({
        login,
        senha,
        perfil,
        nomeExibicao: nomeExibicao || undefined,
        especialidade: especialidade || undefined,
        registroProfissional: crm || undefined,
        email: email || undefined,
        cpf: cpf || undefined,
      });
      setSucesso(`Conta "${login}" (${perfil}) criada com troca de senha obrigatória no 1º acesso.`);
      setNovoOpen(false);
      setLogin('');
      setSenha('');
      setNomeExibicao('');
      setEspecialidade('');
      setCrm('');
      await carregar();
    } catch (err) {
      setErro(err instanceof ApiError ? err.message : 'Erro ao criar usuário.');
    }
  };

  const handleToggleAtivo = async (u: UsuarioAdminResponse) => {
    setErro(null);
    try {
      await api.adminAlterarAtivo(u.id, !u.ativo);
      setSucesso(`Usuário "${u.login}" ${!u.ativo ? 'reativado' : 'desativado'}.`);
      await carregar();
    } catch (err) {
      setErro(err instanceof ApiError ? err.message : 'Erro ao atualizar status.');
    }
  };

  const handleResetSenha = async (u: UsuarioAdminResponse) => {
    setErro(null);
    try {
      const resp = await api.adminResetarSenha(u.id);
      setSucesso(`Senha de "${u.login}" redefinida. Senha temporária: ${resp.senhaTemporaria}`);
      await carregar();
    } catch (err) {
      setErro(err instanceof ApiError ? err.message : 'Erro ao resetar senha.');
    }
  };

  if (!user) return null;

  return (
    <AppShell>
      <div className="mb-6 flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-[#08474D]">Painel do Administrador</h1>
          <p className="text-sm text-slate-500">
            Gestão de usuários, indicadores da unidade, auditoria de acessos e relatórios
          </p>
        </div>
        <div className="flex flex-wrap gap-2">
          <Button variant="secondary" size="sm" onClick={() => setPrintOpen(true)}>
            <Printer className="h-4 w-4" />
            Relatório Gerencial
          </Button>
          <Button variant="lime" size="sm" onClick={() => setNovoOpen(true)}>
            <UserPlus className="h-4 w-4" />
            Novo Usuário da Equipe
          </Button>
        </div>
      </div>

      {erro && <div className="animate-popIn mb-4 rounded-xl bg-red-50 p-3 text-xs font-medium text-red-700">{erro}</div>}
      {sucesso && <div className="animate-popIn mb-4 rounded-xl bg-emerald-50 p-3 text-xs font-medium text-emerald-700">{sucesso}</div>}

      {/* KPIs */}
      {dash && (
        <div className="mb-6 grid grid-cols-2 gap-3 sm:grid-cols-3 lg:grid-cols-6">
          {[
            ['Usuários', dash.totalUsuarios],
            ['Pacientes Cadastrados', dash.totalPacientes],
            ['Médicos Ativos', dash.totalMedicos],
            ['Agenda Ativa', dash.totalAgendamentosAtivos],
            ['Alertas Clínicos', dash.totalAlertas],
            ['Registros Clínicos', dash.totalRegistrosClinicos],
          ].map(([label, valor]) => (
            <div
              key={String(label)}
              className="rounded-xl border border-slate-200 border-l-4 border-l-[#0D5C63] bg-white p-4 shadow-sm"
            >
              <p className="text-[11px] font-semibold uppercase text-slate-500">{label}</p>
              <p className="mt-1 text-2xl font-extrabold text-[#08474D]">{valor}</p>
            </div>
          ))}
        </div>
      )}

      <div className="mb-4 flex gap-2">
        <button
          type="button"
          onClick={() => setAba('USUARIOS')}
          className={`tap-feedback inline-flex items-center gap-1.5 rounded-xl px-4 py-2 text-xs font-bold ${
            aba === 'USUARIOS' ? 'bg-[#0D5C63] text-white shadow-sm' : 'border border-slate-200 bg-white text-slate-600 hover:bg-slate-50'
          }`}
        >
          <Users className="h-4 w-4" /> Usuários ({usuarios.length})
        </button>
        <button
          type="button"
          onClick={() => setAba('AUDITORIA')}
          className={`tap-feedback inline-flex items-center gap-1.5 rounded-xl px-4 py-2 text-xs font-bold ${
            aba === 'AUDITORIA' ? 'bg-[#0D5C63] text-white shadow-sm' : 'border border-slate-200 bg-white text-slate-600 hover:bg-slate-50'
          }`}
        >
          <ShieldCheck className="h-4 w-4" /> Auditoria de Acessos ({auditoria.length})
        </button>
      </div>

      {aba === 'USUARIOS' && (
        <div key="aba-usuarios" className="animate-tabEnter overflow-x-auto rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
          <table className="w-full text-left text-xs">
            <thead>
              <tr className="border-b border-slate-200 bg-slate-50 text-slate-600">
                <th className="px-3 py-2.5">Login</th>
                <th className="px-3 py-2.5">Perfil</th>
                <th className="px-3 py-2.5">Nome / Especialidade</th>
                <th className="px-3 py-2.5">CRM / Registro</th>
                <th className="px-3 py-2.5">Status</th>
                <th className="px-3 py-2.5 text-right">Ações</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {usuarios.map((u) => (
                <tr key={u.id} className="hover:bg-slate-50">
                  <td className="px-3 py-2.5 font-mono font-bold text-[#08474D]">{u.login}</td>
                  <td className="px-3 py-2.5">
                    <Badge tone={u.perfil === 'ADMIN' ? 'lime' : u.perfil === 'MEDICO' ? 'teal' : 'slate'}>
                      {u.perfil}
                    </Badge>
                  </td>
                  <td className="px-3 py-2.5">
                    <div className="font-semibold text-slate-800">{u.nomeExibicao || '—'}</div>
                    {u.especialidade && <div className="text-[11px] text-slate-500">{u.especialidade}</div>}
                  </td>
                  <td className="px-3 py-2.5">{u.registroProfissional || '—'}</td>
                  <td className="px-3 py-2.5">
                    <Badge tone={u.ativo ? 'emerald' : 'red'}>{u.ativo ? 'Ativo' : 'Desativado'}</Badge>
                    {u.precisaTrocarSenha && <Badge tone="amber" className="ml-1">1º acesso pendente</Badge>}
                  </td>
                  <td className="px-3 py-2.5 text-right space-x-1.5">
                    <Button size="sm" variant="secondary" onClick={() => void handleResetSenha(u)}>
                      <KeyRound className="h-3.5 w-3.5" /> Resetar Senha
                    </Button>
                    <Button
                      size="sm"
                      variant={u.ativo ? 'ghost' : 'lime'}
                      onClick={() => void handleToggleAtivo(u)}
                    >
                      {u.ativo ? 'Desativar' : 'Reativar'}
                    </Button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {aba === 'AUDITORIA' && (
        <div key="aba-auditoria" className="animate-tabEnter overflow-x-auto rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
          <table className="w-full text-left text-xs">
            <thead>
              <tr className="border-b border-slate-200 bg-slate-50 text-slate-600">
                <th className="px-3 py-2.5">Data / Hora</th>
                <th className="px-3 py-2.5">Usuário</th>
                <th className="px-3 py-2.5">Evento</th>
                <th className="px-3 py-2.5">Detalhe</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {auditoria.map((l) => (
                <tr key={l.id} className="hover:bg-slate-50">
                  <td className="px-3 py-2 text-slate-500">{formatarDataHora(l.ocorridoEm)}</td>
                  <td className="px-3 py-2 font-mono font-bold text-[#08474D]">{l.usuarioLogin}</td>
                  <td className="px-3 py-2">
                    <Badge tone="teal">
                      <Activity className="h-3 w-3" /> {l.acao}
                    </Badge>
                  </td>
                  <td className="px-3 py-2 text-slate-700">{l.detalhe}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      <Modal
        open={novoOpen}
        onClose={() => setNovoOpen(false)}
        title="Criar Novo Usuário"
        subtitle="O usuário será obrigado a definir uma nova senha pessoal no primeiro login."
        maxWidth="max-w-lg"
      >
        <form onSubmit={handleCriarUsuario} className="space-y-3">
          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">Perfil *</label>
              <select
                value={perfil}
                onChange={(e) => setPerfil(e.target.value as PerfilUsuario)}
                className="w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm"
              >
                <option value="MEDICO">Médico(a)</option>
                <option value="RECEPCAO">Recepção</option>
                <option value="ADMIN">Administrador</option>
                <option value="PACIENTE">Paciente</option>
              </select>
            </div>
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">Login *</label>
              <input
                required
                value={login}
                onChange={(e) => setLogin(e.target.value)}
                placeholder="ex: dra.juliana"
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
          </div>
          <div>
            <label className="mb-1 block text-xs font-medium text-slate-700">Nome completo *</label>
            <input
              required
              value={nomeExibicao}
              onChange={(e) => setNomeExibicao(e.target.value)}
              className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
            />
          </div>
          {perfil === 'MEDICO' && (
            <div className="grid grid-cols-2 gap-3">
              <div>
                <label className="mb-1 block text-xs font-medium text-slate-700">CRM</label>
                <input
                  value={crm}
                  onChange={(e) => setCrm(e.target.value)}
                  placeholder="CRM-SE 6001"
                  className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                />
              </div>
              <div>
                <label className="mb-1 block text-xs font-medium text-slate-700">Especialidade</label>
                <input
                  value={especialidade}
                  onChange={(e) => setEspecialidade(e.target.value)}
                  placeholder="Cardiologia, Pediatria..."
                  className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                />
              </div>
            </div>
          )}
          <div className="grid grid-cols-2 gap-3">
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
              <label className="mb-1 block text-xs font-medium text-slate-700">CPF</label>
              <input
                value={cpf}
                onChange={(e) => setCpf(e.target.value)}
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
          </div>
          <div>
            <label className="mb-1 block text-xs font-medium text-slate-700">Senha inicial *</label>
            <input
              type="password"
              required
              value={senha}
              onChange={(e) => setSenha(e.target.value)}
              className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
            />
          </div>
          <PasswordStrengthMeter login={login} senha={senha} />
          <div className="flex justify-end gap-2 pt-2">
            <Button type="button" variant="ghost" onClick={() => setNovoOpen(false)}>Cancelar</Button>
            <Button type="submit">Criar Conta</Button>
          </div>
        </form>
      </Modal>

      <PrintableDocumentModal
        open={printOpen}
        onClose={() => setPrintOpen(false)}
        tipoInicial="RELATORIO_UNIDADE"
        profissional={user}
        resumoUnidadeTexto={
          dash
            ? `Indicadores Consolidados da Unidade:\n- Total de Usuários: ${dash.totalUsuarios}\n- Pacientes SUS cadastrados: ${dash.totalPacientes}\n- Médicos ativos: ${dash.totalMedicos}\n- Agendamentos futuros ativos: ${dash.totalAgendamentosAtivos}\n- Alertas clínicos disparados: ${dash.totalAlertas}\n- Registros clínicos cifrados: ${dash.totalRegistrosClinicos}`
            : ''
        }
      />
    </AppShell>
  );
};
