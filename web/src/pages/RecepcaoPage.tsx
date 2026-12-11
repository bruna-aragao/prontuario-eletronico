import React, { useCallback, useEffect, useState } from 'react';
import {
  CalendarPlus,
  Edit3,
  FileSpreadsheet,
  KeyRound,
  Megaphone,
  MonitorPlay,
  Printer,
  Search,
  Stethoscope,
  UserPlus,
} from 'lucide-react';
import { Link, useSearchParams } from 'react-router-dom';
import { api, ApiError } from '../services/api';
import { useAuth } from '../contexts/AuthContext';
import type {
  AgendamentoResponse,
  PacienteResponse,
  PrioridadeManchester,
  StatusAgendamento,
  TipoAgendamento,
  TriagemResponse,
} from '../types';
import { AppShell } from '../components/templates/AppShell';
import { Button } from '../components/atoms/Button';
import { Badge, ManchesterBadge } from '../components/atoms/Badge';
import { Modal } from '../components/molecules/Modal';
import { HeartbeatLoader } from '../components/molecules/HeartbeatLoader';
import { PasswordStrengthMeter } from '../components/atoms/PasswordStrengthMeter';
import { PacienteSusModal } from '../components/organisms/PacienteSusModal';
import { PrintableDocumentModal } from '../components/organisms/PrintableDocumentModal';
import {
  calcularIdade,
  formatarData,
  formatarDataHora,
  formatarStatusAgendamento,
  formatarStatusTriagem,
  formatarTempoEspera,
  formatarTipoAgendamento,
  iniciaisNome,
  validarForcaSenha,
} from '../utils/formatters';

/**
 * Painel da Recepção e Pré-Triagem (+saúde).
 * Centraliza o cadastro completo de pacientes (padrão SUS), criação de acesso Web com troca
 * obrigatória de senha, classificação de risco de Manchester, chamada no painel e gestão de agenda.
 */
export const RecepcaoPage: React.FC = () => {
  const { user, medicos } = useAuth();
  const [searchParams] = useSearchParams();
  const [aba, setAba] = useState<'PACIENTES' | 'TRIAGEM' | 'AGENDA'>('PACIENTES');
  const [erro, setErro] = useState<string | null>(null);
  const [sucesso, setSucesso] = useState<string | null>(null);

  // Pacientes
  const [busca, setBusca] = useState('');
  const [pacientes, setPacientes] = useState<PacienteResponse[]>([]);
  const [pacModalOpen, setPacModalOpen] = useState(false);
  const [pacEdicao, setPacEdicao] = useState<PacienteResponse | null>(null);

  // Criar acesso portal
  const [acessoPaciente, setAcessoPaciente] = useState<PacienteResponse | null>(null);
  const [acessoLogin, setAcessoLogin] = useState('');
  const [acessoSenha, setAcessoSenha] = useState('');
  const [acessoConfirmaSenha, setAcessoConfirmaSenha] = useState('');
  const [acessoErro, setAcessoErro] = useState<string | null>(null);
  const [carregando, setCarregando] = useState(true);

  // Importação CSV
  const [csvOpen, setCsvOpen] = useState(false);
  const [csvTexto, setCsvTexto] = useState('');
  const [importando, setImportando] = useState(false);

  // Pré-triagem
  const [triagens, setTriagens] = useState<TriagemResponse[]>([]);
  const [triPacId, setTriPacId] = useState<number | ''>('');
  const [triPrioridade, setTriPrioridade] = useState<PrioridadeManchester>('AMARELO');
  const [triSintomas, setTriSintomas] = useState('');
  const [triObs, setTriObs] = useState('');
  const [triMedico, setTriMedico] = useState('');
  const [triSala, setTriSala] = useState('');
  const [triPa, setTriPa] = useState('');
  const [triTemp, setTriTemp] = useState('');
  const [triSpo2, setTriSpo2] = useState('');
  const [triDor, setTriDor] = useState('4');

  // Agenda e filtros
  const [agenda, setAgenda] = useState<AgendamentoResponse[]>([]);
  const [agPacId, setAgPacId] = useState<number | ''>('');
  const [agTipo, setAgTipo] = useState<TipoAgendamento>('CONSULTA');
  const [agMedico, setAgMedico] = useState('');
  const [agEsp, setAgEsp] = useState('');
  const [agDesc, setAgDesc] = useState('');
  const [agDataHora, setAgDataHora] = useState('');

  const [filtroMed, setFiltroMed] = useState('');
  const [filtroEsp, setFiltroEsp] = useState('');
  const [filtroDataIni, setFiltroDataIni] = useState('');
  const [filtroDataFim, setFiltroDataFim] = useState('');
  const [filtroStatus, setFiltroStatus] = useState<StatusAgendamento | ''>('');
  const [filtroTipo, setFiltroTipo] = useState<TipoAgendamento | ''>('');

  const [printOpen, setPrintOpen] = useState(false);

  const carregarPacientes = useCallback(async (termo?: string) => {
    const lista = await api.listarPacientes(termo);
    setPacientes(lista);
  }, []);

  const carregarTriagens = useCallback(async () => {
    setTriagens(await api.listarTriagens());
  }, []);

  const carregarAgenda = useCallback(async () => {
    const lista = await api.listarAgendamentos({
      medicoLogin: filtroMed || undefined,
      especialidade: filtroEsp || undefined,
      dataInicio: filtroDataIni || undefined,
      dataFim: filtroDataFim || undefined,
      status: filtroStatus || undefined,
      tipo: filtroTipo || undefined,
    });
    setAgenda(lista);
  }, [filtroMed, filtroEsp, filtroDataIni, filtroDataFim, filtroStatus, filtroTipo]);

  useEffect(() => {
    void Promise.all([carregarPacientes(), carregarTriagens(), carregarAgenda()]).finally(() =>
      setCarregando(false),
    );
  }, [carregarPacientes, carregarTriagens, carregarAgenda]);

  useEffect(() => {
    const abaParam = searchParams.get('aba');
    const acaoParam = searchParams.get('acao');
    const checkinId = searchParams.get('checkinPacienteId');
    if (abaParam === 'TRIAGEM' || abaParam === 'AGENDA' || abaParam === 'PACIENTES') {
      setAba(abaParam);
    }
    if (acaoParam === 'novo-paciente') {
      setPacEdicao(null);
      setPacModalOpen(true);
    }
    if (checkinId) {
      setTriPacId(Number(checkinId));
      setAba('TRIAGEM');
    }
  }, [searchParams]);

  const handleBuscarPacientes = async (e: React.FormEvent) => {
    e.preventDefault();
    await carregarPacientes(busca);
  };

  const handleCriarAcesso = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!acessoPaciente) return;
    setAcessoErro(null);
    setErro(null);
    const erros = validarForcaSenha(acessoLogin, acessoSenha);
    if (erros.length > 0) {
      setAcessoErro(`Senha fora dos requisitos: ${erros.join(', ')}.`);
      return;
    }
    if (acessoSenha !== acessoConfirmaSenha) {
      setAcessoErro('As senhas digitadas não coincidem. Confira os campos.');
      return;
    }
    try {
      await api.criarAcessoPaciente(acessoLogin, acessoSenha, acessoPaciente.id);
      setSucesso(
        `Acesso "${acessoLogin}" criado para ${acessoPaciente.nome}. A troca de senha será exigida no 1º login.`,
      );
      setAcessoPaciente(null);
      setAcessoLogin('');
      setAcessoSenha('');
      setAcessoConfirmaSenha('');
      await carregarPacientes(busca);
    } catch (err) {
      setAcessoErro(err instanceof ApiError ? err.message : 'Erro ao criar acesso.');
    }
  };

  const handleImportarCsv = async () => {
    setErro(null);
    setImportando(true);
    const linhas = csvTexto
      .split(/\r?\n/)
      .map((l) => l.trim())
      .filter(Boolean);
    if (linhas.length < 2) {
      setErro('Informe o cabeçalho e ao menos uma linha de paciente.');
      setImportando(false);
      return;
    }
    const sep = linhas[0].includes(';') ? ';' : ',';
    const headers = linhas[0].split(sep).map((h) => h.trim().toLowerCase());
    let criados = 0;
    try {
      for (const linha of linhas.slice(1)) {
        const cols = linha.split(sep).map((c) => c.trim());
        const getCol = (nome: string) => {
          const i = headers.indexOf(nome.toLowerCase());
          return i >= 0 ? cols[i] || undefined : undefined;
        };
        const nome = getCol('nome');
        const dataNascimento = getCol('datanascimento') || getCol('nascimento');
        if (!nome || !dataNascimento) continue;
        await api.criarPaciente({
          nome,
          dataNascimento,
          cpf: getCol('cpf'),
          cns: getCol('cns'),
          telefone: getCol('telefone'),
          email: getCol('email'),
          municipio: getCol('municipio'),
          uf: getCol('uf'),
          alergias: getCol('alergias'),
          comorbidades: getCol('comorbidades'),
        });
        criados++;
      }
      setSucesso(`${criados} paciente(s) importado(s) do CSV com sucesso.`);
      setCsvOpen(false);
      await carregarPacientes(busca);
    } catch (err) {
      setErro(err instanceof ApiError ? err.message : 'Erro ao importar CSV. Verifique o formato da data (AAAA-MM-DD).');
    } finally {
      setImportando(false);
    }
  };

  const handleRegistrarTriagem = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!triPacId) return;
    setErro(null);
    try {
      await api.registrarTriagem({
        pacienteId: Number(triPacId),
        prioridade: triPrioridade,
        sintomas: triSintomas,
        observacoes: triObs || undefined,
        medicoDestino: triMedico || undefined,
        salaConsultorio: triSala || undefined,
        pressaoReferencia: triPa || undefined,
        temperaturaReferencia: triTemp ? Number(triTemp) : null,
        saturacaoReferencia: triSpo2 ? Number(triSpo2) : null,
        dorEscala: triDor ? Number(triDor) : null,
      });
      setSucesso('Pré-triagem registrada na fila de atendimento.');
      setTriSintomas('');
      setTriObs('');
      setTriPa('');
      setTriTemp('');
      setTriSpo2('');
      await carregarTriagens();
    } catch (err) {
      setErro(err instanceof ApiError ? err.message : 'Erro ao registrar pré-triagem.');
    }
  };

  const handleChamarPainel = async (t: TriagemResponse) => {
    setErro(null);
    try {
      await api.chamarTriagem(t.id, t.salaConsultorio ?? undefined);
      setSucesso(`Chamado "${t.nomeSocial || t.pacienteNome}" no painel de espera.`);
      await carregarTriagens();
    } catch (err) {
      setErro(err instanceof ApiError ? err.message : 'Erro ao chamar paciente.');
    }
  };

  const handleCriarAgendamento = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!agPacId || !agDataHora) return;
    setErro(null);
    try {
      await api.criarAgendamento({
        pacienteId: Number(agPacId),
        tipo: agTipo,
        descricao: agDesc,
        dataHora: agDataHora.length === 16 ? `${agDataHora}:00` : agDataHora,
        medicoLogin: agMedico || null,
        especialidade: agEsp || null,
      });
      setSucesso('Agendamento registrado com sucesso.');
      setAgDesc('');
      await carregarAgenda();
    } catch (err) {
      setErro(err instanceof ApiError ? err.message : 'Erro ao agendar.');
    }
  };

  if (!user) return null;

  return (
    <AppShell>
      <div className="mb-6 flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-[#08474D]">Central da Recepção & Pré-Triagem</h1>
          <p className="text-sm text-slate-500">
            Cadastros completos padrão SUS, acolhimento Manchester, painel de voz e agenda por médico
          </p>
        </div>
        <div className="flex flex-wrap gap-2">
          <Link to="/painel-chamada">
            <Button variant="lime" size="sm">
              <MonitorPlay className="h-4 w-4" />
              Abrir Painel de Chamada
            </Button>
          </Link>
          <Button
            variant="secondary"
            size="sm"
            onClick={() => {
              setPacEdicao(null);
              setPacModalOpen(true);
            }}
          >
            <UserPlus className="h-4 w-4" />
            Novo Paciente
          </Button>
        </div>
      </div>

      {erro && (
        <div className="animate-popIn mb-4 flex items-center justify-between rounded-xl border border-red-200 bg-red-50 px-4 py-3 text-xs font-medium text-red-700">
          <span>{erro}</span>
          <button type="button" onClick={() => setErro(null)} className="tap-feedback font-bold">✕</button>
        </div>
      )}
      {sucesso && (
        <div className="animate-popIn mb-4 flex items-center justify-between rounded-xl border border-emerald-200 bg-emerald-50 px-4 py-3 text-xs font-medium text-emerald-700">
          <span>{sucesso}</span>
          <button type="button" onClick={() => setSucesso(null)} className="tap-feedback font-bold">✕</button>
        </div>
      )}

      {/* Tabs */}
      {carregando ? (
        <HeartbeatLoader label="Carregando..." sublabel="Buscando cadastros, fila de triagem e agenda" />
      ) : (
        <>
          <div className="mb-5 flex flex-wrap gap-2" role="tablist">
            {(
              [
                ['PACIENTES', `Pacientes Cadastrados (${pacientes.length})`, 'bi-people-fill'],
                ['TRIAGEM', `Pré-Triagem & Fila (${triagens.filter((t) => t.status === 'AGUARDANDO' || t.status === 'CHAMADO').length})`, 'bi-clipboard2-pulse'],
                ['AGENDA', `Agenda & Filtros (${agenda.length})`, 'bi-calendar2-week'],
              ] as const
            ).map(([key, label, icone]) => (
              <button
                key={key}
                type="button"
                role="tab"
                aria-selected={aba === key}
                onClick={() => setAba(key)}
                className={`tap-feedback inline-flex items-center gap-1.5 rounded-xl px-4 py-2 text-xs font-bold ${
                  aba === key
                    ? 'bg-[#0D5C63] text-white shadow-sm'
                    : 'border border-slate-200 bg-white text-slate-600 hover:bg-slate-50'
                }`}
              >
                <i className={`bi ${icone}`} aria-hidden="true" />
                {label}
              </button>
            ))}
          </div>

      {/* ABA PACIENTES */}
      {aba === 'PACIENTES' && (
        <div key="aba-pacientes" className="animate-tabEnter rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
          <div className="mb-4 flex flex-wrap items-center justify-between gap-3">
            <form onSubmit={handleBuscarPacientes} className="flex flex-1 gap-2 min-w-[260px]">
              <div className="relative flex-1">
                <Search className="absolute left-3 top-2.5 h-4 w-4 text-slate-400" />
                <input
                  value={busca}
                  onChange={(e) => setBusca(e.target.value)}
                  placeholder="Buscar por nome, nome social, CPF, CNS ou telefone..."
                  className="w-full rounded-xl border border-slate-300 pl-9 pr-3 py-2 text-sm"
                />
              </div>
              <Button type="submit" variant="secondary">Filtrar</Button>
            </form>
            <Button variant="secondary" size="sm" onClick={() => setCsvOpen(true)}>
              <FileSpreadsheet className="h-4 w-4" />
              Importar CSV
            </Button>
          </div>

          <div className="overflow-x-auto">
            <table className="w-full text-left text-xs">
              <thead>
                <tr className="border-b border-slate-200 bg-slate-50 text-slate-600">
                  <th className="px-3 py-2.5 font-semibold">Paciente</th>
                  <th className="px-3 py-2.5 font-semibold">Nasc. / Idade</th>
                  <th className="px-3 py-2.5 font-semibold">CPF / CNS</th>
                  <th className="px-3 py-2.5 font-semibold">Contato / Município</th>
                  <th className="px-3 py-2.5 font-semibold">Alergias</th>
                  <th className="px-3 py-2.5 font-semibold">Acesso Web</th>
                  <th className="px-3 py-2.5 font-semibold text-right">Ações</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {pacientes.map((p) => (
                  <tr key={p.id} className="hover:bg-slate-50/70">
                    <td className="px-3 py-2.5">
                      <div className="flex items-center gap-2.5">
                        <span className="flex h-8 w-8 shrink-0 items-center justify-center rounded-full bg-[#E6F2F3] text-[11px] font-bold text-[#08474D]">
                          {iniciaisNome(p.nomeSocial || p.nome)}
                        </span>
                        <div>
                          <p className="font-bold text-slate-800">{p.nome}</p>
                          {p.nomeSocial && <p className="text-[11px] text-[#0D5C63]">Social: {p.nomeSocial}</p>}
                        </div>
                      </div>
                    </td>
                    <td className="px-3 py-2.5">
                      {formatarData(p.dataNascimento)}
                      <span className="ml-1 text-slate-400">({calcularIdade(p.dataNascimento)}a)</span>
                    </td>
                    <td className="px-3 py-2.5 font-mono text-[11px]">
                      <div>{p.cpf || '—'}</div>
                      <div className="text-slate-400">{p.cns ? `CNS ${p.cns}` : 'Sem CNS'}</div>
                    </td>
                    <td className="px-3 py-2.5">
                      <div>{p.telefone || '—'}</div>
                      <div className="text-slate-400">
                        {p.municipio ? `${p.municipio}/${p.uf ?? ''}` : p.endereco || '—'}
                      </div>
                    </td>
                    <td className="px-3 py-2.5">
                      {p.alergias ? (
                        <Badge tone="red">{p.alergias}</Badge>
                      ) : (
                        <span className="text-slate-400">Nenhuma</span>
                      )}
                    </td>
                    <td className="px-3 py-2.5">
                      {p.usuario ? (
                        <Badge tone="emerald">@{p.usuario}</Badge>
                      ) : (
                        <button
                          type="button"
                          onClick={() => {
                            setAcessoPaciente(p);
                            setAcessoLogin(p.nome.toLowerCase().split(' ')[0].replace(/[^a-z0-9]/g, ''));
                          }}
                          className="inline-flex items-center gap-1 rounded-lg bg-[#E6F2F3] px-2 py-1 text-[11px] font-semibold text-[#08474D] hover:bg-[#d2eaec]"
                        >
                          <KeyRound className="h-3 w-3" /> Criar acesso
                        </button>
                      )}
                    </td>
                    <td className="px-3 py-2.5 text-right">
                      <div className="inline-flex gap-1">
                        <button
                          type="button"
                          onClick={() => {
                            setPacEdicao(p);
                            setPacModalOpen(true);
                          }}
                          title="Editar ficha SUS"
                          className="rounded-lg border border-slate-200 p-1.5 text-slate-600 hover:bg-slate-100"
                        >
                          <Edit3 className="h-3.5 w-3.5" />
                        </button>
                        <button
                          type="button"
                          onClick={() => {
                            setTriPacId(p.id);
                            setAba('TRIAGEM');
                          }}
                          title="Enviar para pré-triagem"
                          className="rounded-lg border border-slate-200 p-1.5 text-[#0D5C63] hover:bg-[#E6F2F3]"
                        >
                          <Stethoscope className="h-3.5 w-3.5" />
                        </button>
                        <button
                          type="button"
                          onClick={() => {
                            setAgPacId(p.id);
                            setAba('AGENDA');
                          }}
                          title="Agendar consulta/exame"
                          className="rounded-lg border border-slate-200 p-1.5 text-[#0D5C63] hover:bg-[#E6F2F3]"
                        >
                          <CalendarPlus className="h-3.5 w-3.5" />
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {/* ABA PRÉ-TRIAGEM & CHAMADA */}
      {aba === 'TRIAGEM' && (
        <div key="aba-triagem" className="animate-tabEnter grid grid-cols-1 gap-6 lg:grid-cols-12">
          <form
            onSubmit={handleRegistrarTriagem}
            className="lg:col-span-5 space-y-3 rounded-2xl border border-slate-200 bg-white p-5 shadow-sm"
          >
            <h2 className="text-base font-bold text-[#08474D]">Nova Pré-Triagem (Manchester)</h2>
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">Paciente *</label>
              <select
                required
                value={triPacId}
                onChange={(e) => setTriPacId(e.target.value ? Number(e.target.value) : '')}
                className="w-full rounded-xl border border-slate-300 bg-white px-3 py-2 text-sm"
              >
                <option value="">Selecione o paciente...</option>
                {pacientes.map((p) => (
                  <option key={p.id} value={p.id}>
                    {p.nome} {p.cpf ? `(${p.cpf})` : ''}
                  </option>
                ))}
              </select>
            </div>

            <div className="grid grid-cols-2 gap-3">
              <div>
                <label className="mb-1 block text-xs font-medium text-slate-700">Prioridade *</label>
                <select
                  value={triPrioridade}
                  onChange={(e) => setTriPrioridade(e.target.value as PrioridadeManchester)}
                  className="w-full rounded-xl border border-slate-300 bg-white px-3 py-2 text-sm"
                >
                  <option value="VERMELHO">Vermelho — Emergência</option>
                  <option value="LARANJA">Laranja — Muito Urgente</option>
                  <option value="AMARELO">Amarelo — Urgente</option>
                  <option value="VERDE">Verde — Pouco Urgente</option>
                  <option value="AZUL">Azul — Não Urgente</option>
                </select>
              </div>
              <div>
                <label className="mb-1 block text-xs font-medium text-slate-700">Médico de destino</label>
                <select
                  value={triMedico}
                  onChange={(e) => setTriMedico(e.target.value)}
                  className="w-full rounded-xl border border-slate-300 bg-white px-3 py-2 text-sm"
                >
                  <option value="">Qualquer disponível</option>
                  {medicos.map((m) => (
                    <option key={m.login} value={m.login}>
                      {m.nomeExibicao} ({m.especialidade || 'Clínico'})
                    </option>
                  ))}
                </select>
              </div>
            </div>

            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">Sintomas e Queixa Principal *</label>
              <textarea
                required
                rows={2}
                value={triSintomas}
                onChange={(e) => setTriSintomas(e.target.value)}
                placeholder="Ex: Dor torácica leve há 2 horas, tontura..."
                className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
              />
            </div>

            <div className="grid grid-cols-2 gap-2 sm:grid-cols-4">
              <div>
                <label className="mb-1 block text-[11px] font-medium text-slate-600">PA (mmHg)</label>
                <input
                  value={triPa}
                  onChange={(e) => setTriPa(e.target.value)}
                  placeholder="120/80"
                  className="w-full rounded-lg border border-slate-300 px-2.5 py-1.5 text-xs"
                />
              </div>
              <div>
                <label className="mb-1 block text-[11px] font-medium text-slate-600">Temp (°C)</label>
                <input
                  type="number"
                  step="0.1"
                  value={triTemp}
                  onChange={(e) => setTriTemp(e.target.value)}
                  placeholder="36.5"
                  className="w-full rounded-lg border border-slate-300 px-2.5 py-1.5 text-xs"
                />
              </div>
              <div>
                <label className="mb-1 block text-[11px] font-medium text-slate-600">SpO₂ (%)</label>
                <input
                  type="number"
                  value={triSpo2}
                  onChange={(e) => setTriSpo2(e.target.value)}
                  placeholder="98"
                  className="w-full rounded-lg border border-slate-300 px-2.5 py-1.5 text-xs"
                />
              </div>
              <div>
                <label className="mb-1 block text-[11px] font-medium text-slate-600">Dor (0-10)</label>
                <input
                  type="number"
                  min={0}
                  max={10}
                  value={triDor}
                  onChange={(e) => setTriDor(e.target.value)}
                  className="w-full rounded-lg border border-slate-300 px-2.5 py-1.5 text-xs"
                />
              </div>
            </div>

            <div className="grid grid-cols-1 gap-2 sm:grid-cols-2">
              <div>
                <label className="mb-1 block text-xs font-medium text-slate-700">Sala / Consultório</label>
                <input
                  value={triSala}
                  onChange={(e) => setTriSala(e.target.value)}
                  placeholder="Ex: Consultório 01"
                  className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
                />
              </div>
              <div>
                <label className="mb-1 block text-xs font-medium text-slate-700">Observações</label>
                <input
                  value={triObs}
                  onChange={(e) => setTriObs(e.target.value)}
                  placeholder="Alergias / prioridades"
                  className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
                />
              </div>
            </div>

            <Button type="submit" className="w-full">Inserir na Fila de Atendimento</Button>
          </form>

          <div className="lg:col-span-7 space-y-3 rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
            <div className="flex items-center justify-between">
              <h2 className="text-base font-bold text-[#08474D]">Fila Ordenada por Risco</h2>
              <Link to="/painel-chamada" className="text-xs font-semibold text-[#0D5C63] hover:underline">
                Abrir Painel de Chamada →
              </Link>
            </div>
            <div className="space-y-2.5 max-h-[540px] overflow-y-auto pr-1">
              {triagens.map((t) => (
                <div key={t.id} className="rounded-xl border border-slate-200 p-3.5 hover:bg-slate-50">
                  <div className="flex flex-wrap items-start justify-between gap-2">
                    <div>
                      <div className="flex flex-wrap items-center gap-2">
                        <ManchesterBadge prioridade={t.prioridade} />
                        <span className="font-bold text-slate-800">{t.nomeSocial || t.pacienteNome}</span>
                        <Badge tone="slate">{formatarStatusTriagem(t.status)}</Badge>
                        <span className="text-[11px] font-semibold text-[#0D5C63]">
                          <i className="bi bi-clock mr-1" aria-hidden="true" />
                          {formatarTempoEspera(t.criadoEm)}
                        </span>
                      </div>
                      <p className="mt-1 text-xs text-slate-600">{t.sintomas}</p>
                      <p className="mt-1 text-[11px] text-slate-500">
                        Médico: <strong>{t.medicoNome || 'Geral'}</strong> · Sala:{' '}
                        <strong>{t.salaConsultorio || 'A definir'}</strong>
                        {t.pressaoReferencia ? ` · PA ${t.pressaoReferencia}` : ''}
                        {t.saturacaoReferencia ? ` · SpO₂ ${t.saturacaoReferencia}%` : ''}
                      </p>
                    </div>
                    <div className="flex flex-wrap gap-1.5">
                      {(t.status === 'AGUARDANDO' || t.status === 'CHAMADO') && (
                        <Button size="sm" variant="lime" onClick={() => void handleChamarPainel(t)}>
                          <Megaphone className="h-3.5 w-3.5" />
                          {t.status === 'CHAMADO' ? `Rechamar (${t.quantidadeChamadas})` : 'Chamar Paciente'}
                        </Button>
                      )}
                      {t.status !== 'FINALIZADO' && t.status !== 'CANCELADO' && (
                        <Button
                          size="sm"
                          variant="ghost"
                          onClick={() => void api.alterarStatusTriagem(t.id, 'FINALIZADO').then(carregarTriagens)}
                        >
                          Finalizar
                        </Button>
                      )}
                    </div>
                  </div>
                </div>
              ))}
            </div>
          </div>
        </div>
      )}

      {/* ABA AGENDA */}
      {aba === 'AGENDA' && (
        <div key="aba-agenda" className="animate-tabEnter space-y-5">
          <form
            onSubmit={handleCriarAgendamento}
            className="grid grid-cols-1 gap-3 rounded-2xl border border-slate-200 bg-white p-5 shadow-sm sm:grid-cols-6"
          >
            <div className="sm:col-span-2">
              <label className="mb-1 block text-xs font-medium text-slate-700">Paciente *</label>
              <select
                required
                value={agPacId}
                onChange={(e) => setAgPacId(e.target.value ? Number(e.target.value) : '')}
                className="w-full rounded-xl border border-slate-300 bg-white px-3 py-2 text-sm"
              >
                <option value="">Selecione...</option>
                {pacientes.map((p) => (
                  <option key={p.id} value={p.id}>{p.nome}</option>
                ))}
              </select>
            </div>
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">Tipo *</label>
              <select
                value={agTipo}
                onChange={(e) => setAgTipo(e.target.value as TipoAgendamento)}
                className="w-full rounded-xl border border-slate-300 bg-white px-3 py-2 text-sm"
              >
                <option value="CONSULTA">Consulta</option>
                <option value="EXAME">Exame</option>
              </select>
            </div>
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">Médico</label>
              <select
                value={agMedico}
                onChange={(e) => {
                  const login = e.target.value;
                  setAgMedico(login);
                  const med = medicos.find((m) => m.login === login);
                  if (med?.especialidade) setAgEsp(med.especialidade);
                }}
                className="w-full rounded-xl border border-slate-300 bg-white px-3 py-2 text-sm"
              >
                <option value="">Sem vínculo específico</option>
                {medicos.map((m) => (
                  <option key={m.login} value={m.login}>
                    {m.nomeExibicao} ({m.especialidade || 'Geral'})
                  </option>
                ))}
              </select>
            </div>
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-700">Data e Hora *</label>
              <input
                type="datetime-local"
                required
                value={agDataHora}
                onChange={(e) => setAgDataHora(e.target.value)}
                className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
            <div className="flex items-end">
              <Button type="submit" className="w-full">Agendar</Button>
            </div>
            <div className="sm:col-span-3">
              <label className="mb-1 block text-xs font-medium text-slate-700">Descrição / Motivo *</label>
              <input
                required
                value={agDesc}
                onChange={(e) => setAgDesc(e.target.value)}
                placeholder="Ex: Cardiologia — Avaliação anual ou Hemograma"
                className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
            <div className="sm:col-span-3">
              <label className="mb-1 block text-xs font-medium text-slate-700">Especialidade</label>
              <input
                value={agEsp}
                onChange={(e) => setAgEsp(e.target.value)}
                placeholder="Cardiologia, Pneumologia, Endocrinologia..."
                className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
          </form>

          {/* Filtros */}
          <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
            <div className="mb-4 flex flex-wrap items-end gap-2.5">
              <div>
                <label className="mb-1 block text-[11px] font-medium text-slate-600">Médico</label>
                <select
                  value={filtroMed}
                  onChange={(e) => setFiltroMed(e.target.value)}
                  className="rounded-lg border border-slate-300 bg-white px-2.5 py-1.5 text-xs"
                >
                  <option value="">Todos</option>
                  {medicos.map((m) => (
                    <option key={m.login} value={m.login}>{m.nomeExibicao}</option>
                  ))}
                </select>
              </div>
              <div>
                <label className="mb-1 block text-[11px] font-medium text-slate-600">Especialidade</label>
                <input
                  value={filtroEsp}
                  onChange={(e) => setFiltroEsp(e.target.value)}
                  placeholder="Ex: Cardiologia"
                  className="w-36 rounded-lg border border-slate-300 px-2.5 py-1.5 text-xs"
                />
              </div>
              <div>
                <label className="mb-1 block text-[11px] font-medium text-slate-600">De</label>
                <input
                  type="date"
                  value={filtroDataIni}
                  onChange={(e) => setFiltroDataIni(e.target.value)}
                  className="rounded-lg border border-slate-300 px-2.5 py-1.5 text-xs"
                />
              </div>
              <div>
                <label className="mb-1 block text-[11px] font-medium text-slate-600">Até</label>
                <input
                  type="date"
                  value={filtroDataFim}
                  onChange={(e) => setFiltroDataFim(e.target.value)}
                  className="rounded-lg border border-slate-300 px-2.5 py-1.5 text-xs"
                />
              </div>
              <div>
                <label className="mb-1 block text-[11px] font-medium text-slate-600">Tipo</label>
                <select
                  value={filtroTipo}
                  onChange={(e) => setFiltroTipo(e.target.value as TipoAgendamento | '')}
                  className="rounded-lg border border-slate-300 bg-white px-2.5 py-1.5 text-xs"
                >
                  <option value="">Todos</option>
                  <option value="CONSULTA">Consulta</option>
                  <option value="EXAME">Exame</option>
                </select>
              </div>
              <div>
                <label className="mb-1 block text-[11px] font-medium text-slate-600">Status</label>
                <select
                  value={filtroStatus}
                  onChange={(e) => setFiltroStatus(e.target.value as StatusAgendamento | '')}
                  className="rounded-lg border border-slate-300 bg-white px-2.5 py-1.5 text-xs"
                >
                  <option value="">Futuros Agendados</option>
                  <option value="AGENDADO">Agendado</option>
                  <option value="CONCLUIDO">Concluído</option>
                  <option value="CANCELADO">Cancelado</option>
                </select>
              </div>
              <Button variant="secondary" size="sm" onClick={() => setPrintOpen(true)}>
                <Printer className="h-3.5 w-3.5" />
                Imprimir Lista
              </Button>
            </div>

            <div className="overflow-x-auto">
              <table className="w-full text-left text-xs">
                <thead>
                  <tr className="border-b border-slate-200 bg-slate-50 text-slate-600">
                    <th className="px-3 py-2 font-semibold">Data / Hora</th>
                    <th className="px-3 py-2 font-semibold">Paciente</th>
                    <th className="px-3 py-2 font-semibold">Tipo / Descrição</th>
                    <th className="px-3 py-2 font-semibold">Médico / Especialidade</th>
                    <th className="px-3 py-2 font-semibold">Status</th>
                    <th className="px-3 py-2 font-semibold text-right">Ações</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {agenda.map((a) => (
                    <tr key={a.id} className="hover:bg-slate-50">
                      <td className="px-3 py-2.5 font-medium">{formatarDataHora(a.dataHora)}</td>
                      <td className="px-3 py-2.5 font-semibold text-slate-800">{a.pacienteNome}</td>
                      <td className="px-3 py-2.5">
                        <Badge tone={a.tipo === 'CONSULTA' ? 'teal' : 'sky'}>{formatarTipoAgendamento(a.tipo)}</Badge>{' '}
                        <span className="ml-1">{a.descricao}</span>
                      </td>
                      <td className="px-3 py-2.5">
                        {a.medicoNome || a.medicoLogin || 'Não atribuído'}
                        {a.especialidade ? <span className="text-slate-400"> · {a.especialidade}</span> : null}
                      </td>
                      <td className="px-3 py-2.5">
                        <Badge
                          tone={
                            a.status === 'AGENDADO' ? 'amber' : a.status === 'CONCLUIDO' ? 'emerald' : 'red'
                          }
                        >
                          {formatarStatusAgendamento(a.status)}
                        </Badge>
                      </td>
                      <td className="px-3 py-2.5 text-right space-x-1">
                        {a.status === 'AGENDADO' && (
                          <>
                            <Button
                              size="sm"
                              variant="lime"
                              onClick={() => {
                                setTriPacId(a.pacienteId);
                                if (a.medicoLogin) setTriMedico(a.medicoLogin);
                                setTriSintomas(a.descricao);
                                setAba('TRIAGEM');
                              }}
                              title="Enviar paciente agendado para pré-triagem"
                            >
                              <i className="bi bi-box-arrow-in-right" aria-hidden="true" />
                              Check-in
                            </Button>
                            <Button
                              size="sm"
                              variant="secondary"
                              onClick={() => void api.concluirAgendamento(a.id).then(carregarAgenda)}
                            >
                              Concluir
                            </Button>
                            <Button
                              size="sm"
                              variant="ghost"
                              onClick={() => void api.cancelarAgendamento(a.id).then(carregarAgenda)}
                            >
                              Cancelar
                            </Button>
                          </>
                        )}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        </div>
      )}
        </>
      )}

      <PacienteSusModal
        open={pacModalOpen}
        onClose={() => setPacModalOpen(false)}
        pacienteEdicao={pacEdicao}
        onSaved={() => void carregarPacientes(busca)}
      />

      {/* Modal Criar Acesso Portal */}
      <Modal
        open={Boolean(acessoPaciente)}
        onClose={() => {
          setAcessoPaciente(null);
          setAcessoErro(null);
          setAcessoConfirmaSenha('');
        }}
        title={`Criar Acesso — ${acessoPaciente?.nome ?? ''}`}
        subtitle="O sistema exigirá troca obrigatória desta senha provisória no primeiro login do paciente."
        maxWidth="max-w-md"
      >
        {acessoErro && (
          <div className="animate-popIn mb-3 rounded-lg border border-red-200 bg-red-50 p-3 text-xs font-medium text-red-700">
            {acessoErro}
          </div>
        )}
        <form onSubmit={handleCriarAcesso} className="space-y-3">
          <div>
            <label className="mb-1 block text-xs font-medium text-slate-700">Login do paciente *</label>
            <input
              required
              value={acessoLogin}
              onChange={(e) => setAcessoLogin(e.target.value)}
              className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
            />
          </div>
          <div>
            <label className="mb-1 block text-xs font-medium text-slate-700">Senha provisória *</label>
            <input
              type="password"
              required
              value={acessoSenha}
              onChange={(e) => setAcessoSenha(e.target.value)}
              className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
            />
          </div>
          <div>
            <label className="mb-1 block text-xs font-medium text-slate-700">Confirmar senha provisória *</label>
            <input
              type="password"
              required
              value={acessoConfirmaSenha}
              onChange={(e) => setAcessoConfirmaSenha(e.target.value)}
              placeholder="Repita a senha provisória"
              className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
            />
          </div>
          <PasswordStrengthMeter login={acessoLogin} senha={acessoSenha} />
          <div className="flex justify-end gap-2 pt-2">
            <Button
              type="button"
              variant="ghost"
              onClick={() => {
                setAcessoPaciente(null);
                setAcessoErro(null);
                setAcessoConfirmaSenha('');
              }}
            >
              Cancelar
            </Button>
            <Button type="submit">Liberar Acesso</Button>
          </div>
        </form>
      </Modal>

      {/* Modal CSV */}
      <Modal
        open={csvOpen}
        onClose={() => setCsvOpen(false)}
        title="Importar Pacientes via CSV"
        subtitle="Selecione um arquivo .csv do computador ou cole linhas separadas por ; ou ,"
        maxWidth="max-w-2xl"
      >
        <div className="mb-3">
          <label className="inline-flex cursor-pointer items-center gap-2 rounded-lg border border-[#0D5C63]/30 bg-[#E6F2F3] px-3 py-2 text-xs font-semibold text-[#08474D] hover:bg-[#d2eaec]">
            <FileSpreadsheet className="h-4 w-4" />
            Selecionar arquivo CSV do computador
            <input
              type="file"
              accept=".csv,.txt"
              onChange={(e) => {
                const file = e.target.files?.[0];
                if (!file) return;
                void file.text().then((txt) => setCsvTexto(txt));
              }}
              className="hidden"
            />
          </label>
        </div>
        <textarea
          rows={7}
          value={csvTexto}
          onChange={(e) => setCsvTexto(e.target.value)}
          placeholder={'nome;dataNascimento;cpf;cns;telefone;email;municipio;uf\nNome do Paciente;1990-01-15;000.000.000-00;700000000000000;(79) 99999-0000;email@dominio.com;Aracaju;SE'}
          className="w-full rounded-lg border border-slate-300 p-3 font-mono text-xs"
        />
        <div className="mt-4 flex justify-end gap-2">
          <Button type="button" variant="ghost" onClick={() => setCsvOpen(false)}>Cancelar</Button>
          <Button type="button" loading={importando} onClick={() => void handleImportarCsv()}>
            Importar Lote
          </Button>
        </div>
      </Modal>

      <PrintableDocumentModal
        open={printOpen}
        onClose={() => setPrintOpen(false)}
        tipoInicial="RELATORIO_UNIDADE"
        profissional={user}
        resumoUnidadeTexto={agenda
          .map(
            (a) =>
              `${formatarDataHora(a.dataHora)} | ${a.pacienteNome} | ${a.tipo} - ${a.descricao} | Médico: ${
                a.medicoNome || 'Geral'
              } | Status: ${a.status}`,
          )
          .join('\n')}
      />
    </AppShell>
  );
};
