import React, { useCallback, useEffect, useMemo, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import {
  Activity,
  AlertTriangle,
  CheckCircle2,
  Download,
  FileText,
  Home,
  Megaphone,
  Phone,
  Printer,
  ShieldAlert,
  Stethoscope,
  Upload,
  UserRound,
} from 'lucide-react';
import { api, ApiError } from '../services/api';
import { useAuth } from '../contexts/AuthContext';
import type {
  AgendamentoResponse,
  AlertaResponse,
  PacienteResponse,
  RegistroResponse,
  SinalHistoricoResponse,
  TipoRegistro,
  TriagemResponse,
} from '../types';
import { AppShell } from '../components/templates/AppShell';
import { Button } from '../components/atoms/Button';
import { Badge, ManchesterBadge } from '../components/atoms/Badge';
import { HeartbeatLoader } from '../components/molecules/HeartbeatLoader';
import { SparklineChart } from '../components/molecules/SparklineChart';
import {
  PrintableDocumentModal,
  type TipoDocumentoImpresso,
} from '../components/organisms/PrintableDocumentModal';
import { detectarConflitoAlergia } from '../utils/alergias';
import {
  calcularIdade,
  formatarData,
  formatarDataHora,
  formatarRegraAlerta,
  formatarResponsavelSinal,
  formatarSeveridade,
  formatarTipoRegistro,
  iniciaisNome,
} from '../utils/formatters';

/** Subcomponente auxiliar para exibir pares rótulo/valor na ficha do paciente sem repetir marcação. */
const InfoCampo: React.FC<{ label: string; valor?: string | null }> = ({ label, valor }) => (
  <div>
    <dt className="text-[11px] font-semibold uppercase tracking-wide text-slate-400">{label}</dt>
    <dd className="mt-0.5 text-sm font-medium text-slate-800">{valor && valor.trim() ? valor : 'Não informado'}</dd>
  </div>
);

/**
 * Painel de atendimento do corpo clínico.
 * Exibe a fila exclusiva do médico logado, a ficha cadastral completa (SUS) do paciente,
 * registro de evolução/receitas/exames com alerta de alergia, sinais vitais e geração de documentos.
 */
export const MedicoPage: React.FC = () => {
  const { user } = useAuth();
  const [searchParams] = useSearchParams();
  const pacienteIdUrl = searchParams.get('pacienteId');
  const [modoLista, setModoLista] = useState<'MINHA_FILA' | 'TODOS'>('MINHA_FILA');
  const [pacientes, setPacientes] = useState<PacienteResponse[]>([]);
  const [triagens, setTriagens] = useState<TriagemResponse[]>([]);
  const [agendamentos, setAgendamentos] = useState<AgendamentoResponse[]>([]);
  const [pacienteSel, setPacienteSel] = useState<PacienteResponse | null>(null);

  const [abaClinica, setAbaClinica] = useState<'PRONTUARIO' | 'DADOS' | 'SINAIS' | 'ALERTAS'>('PRONTUARIO');
  const [buscaPaciente, setBuscaPaciente] = useState('');
  const [filtroHistorico, setFiltroHistorico] = useState<'TODOS' | TipoRegistro>('TODOS');
  const [carregando, setCarregando] = useState(true);
  const [historico, setHistorico] = useState<RegistroResponse[]>([]);
  const [sinais, setSinais] = useState<SinalHistoricoResponse[]>([]);
  const [alertas, setAlertas] = useState<AlertaResponse[]>([]);

  const [erro, setErro] = useState<string | null>(null);
  const [sucesso, setSucesso] = useState<string | null>(null);

  // Dados clínicos rápidos
  const [tipoSang, setTipoSang] = useState('');
  const [alergias, setAlergias] = useState('');
  const [comorbidades, setComorbidades] = useState('');

  // Novo registro clínico
  const [regTipo, setRegTipo] = useState<TipoRegistro>('ATENDIMENTO');
  const [regTitulo, setRegTitulo] = useState('');
  const [regDetalhe, setRegDetalhe] = useState('');
  const [regUnidade, setRegUnidade] = useState('');
  const [regNota, setRegNota] = useState('');
  const [regAnexo, setRegAnexo] = useState<File | null>(null);
  const [salvandoReg, setSalvandoReg] = useState(false);

  // Sinais vitais
  const [fc, setFc] = useState('');
  const [spo2, setSpo2] = useState('');
  const [temp, setTemp] = useState('');
  const [paSis, setPaSis] = useState('');
  const [paDia, setPaDia] = useState('');
  const [peso, setPeso] = useState('');
  const [altura, setAltura] = useState('');

  // Modal impressão
  const [printOpen, setPrintOpen] = useState(false);
  const [printTipo, setPrintTipo] = useState<TipoDocumentoImpresso>('RECEITA');
  const [printTitulo, setPrintTitulo] = useState('');
  const [printDetalhe, setPrintDetalhe] = useState('');

  const carregarFilaEAgenda = useCallback(async () => {
    try {
      const [pacs, tris, ags] = await Promise.all([
        api.listarPacientes(),
        api.listarTriagens(),
        api.listarAgendamentos(),
      ]);
      setPacientes(pacs);
      setTriagens(tris);
      setAgendamentos(ags);
      if (pacienteIdUrl) {
        const alvoUrl = pacs.find((p) => p.id === Number(pacienteIdUrl));
        if (alvoUrl) {
          setPacienteSel(alvoUrl);
          return;
        }
      }
      if (!pacienteSel && pacs.length > 0) {
        const primeiroDaFila = tris.find((t) => t.status !== 'FINALIZADO' && t.status !== 'CANCELADO');
        const alvo = primeiroDaFila
          ? pacs.find((p) => p.id === primeiroDaFila.pacienteId) ?? pacs[0]
          : pacs[0];
        setPacienteSel(alvo);
      }
    } finally {
      setCarregando(false);
    }
  }, [pacienteSel, pacienteIdUrl]);

  const carregarDadosPaciente = useCallback(async (pac: PacienteResponse) => {
    setTipoSang(pac.tipoSanguineo ?? '');
    setAlergias(pac.alergias ?? '');
    setComorbidades(pac.comorbidades ?? '');
    const [hist, sin, al] = await Promise.all([
      api.historicoPaciente(pac.id),
      api.sinaisPaciente(pac.id),
      api.listarAlertas(pac.id),
    ]);
    setHistorico(hist);
    setSinais(sin);
    setAlertas(al);
  }, []);

  useEffect(() => {
    void carregarFilaEAgenda();
  }, [carregarFilaEAgenda]);

  useEffect(() => {
    if (pacienteSel) {
      void carregarDadosPaciente(pacienteSel);
    }
  }, [pacienteSel, carregarDadosPaciente]);

  // Pacientes separados para o médico logado (fila de triagem + agenda)
  const meusPacientes = useMemo(() => {
    const ids = new Set<number>();
    triagens.filter((t) => t.status !== 'FINALIZADO' && t.status !== 'CANCELADO').forEach((t) => ids.add(t.pacienteId));
    agendamentos.filter((a) => a.status === 'AGENDADO').forEach((a) => ids.add(a.pacienteId));
    const filtrados = pacientes.filter((p) => ids.has(p.id));
    return filtrados.length > 0 ? filtrados : pacientes;
  }, [pacientes, triagens, agendamentos]);

  const listaBase = modoLista === 'MINHA_FILA' ? meusPacientes : pacientes;
  const listaExibida = useMemo(() => {
    const termo = buscaPaciente.trim().toLowerCase();
    if (!termo) return listaBase;
    return listaBase.filter(
      (p) =>
        p.nome.toLowerCase().includes(termo) ||
        (p.nomeSocial ?? '').toLowerCase().includes(termo) ||
        (p.cpf ?? '').includes(termo),
    );
  }, [listaBase, buscaPaciente]);

  const historicoFiltrado = useMemo(
    () => (filtroHistorico === 'TODOS' ? historico : historico.filter((r) => r.tipo === filtroHistorico)),
    [historico, filtroHistorico],
  );

  const ultimoSinal = sinais[0] ?? null;

  const avisosAlergia = useMemo(() => {
    if (regTipo !== 'RECEITA') return [];
    return detectarConflitoAlergia(pacienteSel?.alergias, regTitulo, regDetalhe);
  }, [regTipo, pacienteSel?.alergias, regTitulo, regDetalhe]);

  const handleSalvarDadosClinicos = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!pacienteSel) return;
    setErro(null);
    try {
      const atualizado = await api.atualizarDadosClinicos(pacienteSel.id, {
        tipoSanguineo: tipoSang || undefined,
        alergias: alergias || undefined,
        comorbidades: comorbidades || undefined,
      });
      setPacienteSel(atualizado);
      setSucesso('Alergias, tipo sanguíneo e comorbidades atualizados.');
    } catch (err) {
      setErro(err instanceof ApiError ? err.message : 'Erro ao atualizar dados clínicos.');
    }
  };

  const handleCriarRegistro = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!pacienteSel) return;
    setErro(null);
    setSalvandoReg(true);
    try {
      await api.criarRegistro(
        pacienteSel.id,
        {
          tipo: regTipo,
          titulo: regTitulo,
          detalhe: regDetalhe,
          unidade: regTipo === 'EXAME' ? regUnidade : undefined,
          nota: regNota || undefined,
        },
        regTipo === 'EXAME' ? regAnexo : null,
      );
      setRegTitulo('');
      setRegDetalhe('');
      setRegUnidade('');
      setRegNota('');
      setRegAnexo(null);
      setSucesso(`${regTipo} registrado no prontuário com sucesso.`);
      await carregarDadosPaciente(pacienteSel);
    } catch (err) {
      setErro(err instanceof ApiError ? err.message : 'Erro ao gravar registro no prontuário.');
    } finally {
      setSalvandoReg(false);
    }
  };

  const handleRegistrarSinais = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!pacienteSel) return;
    setErro(null);
    try {
      const resp = await api.registrarSinais(pacienteSel.id, {
        frequenciaCardiaca: fc ? Number(fc) : null,
        saturacaoO2: spo2 ? Number(spo2) : null,
        temperaturaC: temp ? Number(temp) : null,
        pressaoSistolica: paSis ? Number(paSis) : null,
        pressaoDiastolica: paDia ? Number(paDia) : null,
        pesoKg: peso ? Number(peso) : null,
        alturaCm: altura ? Number(altura) : null,
      });
      setFc('');
      setSpo2('');
      setTemp('');
      setPaSis('');
      setPaDia('');
      setPeso('');
      setAltura('');
      setSucesso(
        resp.alertas.length > 0
          ? `Sinais gravados com ${resp.alertas.length} alerta(s) clínico(s) gerado(s)!`
          : 'Sinais vitais registrados.',
      );
      await carregarDadosPaciente(pacienteSel);
    } catch (err) {
      setErro(err instanceof ApiError ? err.message : 'Erro ao registrar sinais vitais.');
    }
  };

  const handleDownloadAnexo = async (registroId: number, nomeArquivo?: string | null) => {
    if (!pacienteSel) return;
    try {
      const blob = await api.baixarAnexoBlob(pacienteSel.id, registroId);
      const url = URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = nomeArquivo || `exame-${registroId}.pdf`;
      a.click();
      URL.revokeObjectURL(url);
    } catch (err) {
      setErro(err instanceof ApiError ? err.message : 'Erro ao baixar anexo.');
    }
  };

  if (!user) return null;

  return (
    <AppShell>
      <div className="mb-6 flex flex-wrap items-end justify-between gap-3 border-b border-slate-200 pb-4">
        <div>
          <h1 className="text-xl font-semibold tracking-tight text-slate-900 sm:text-2xl">Consultório Médico</h1>
          <p className="mt-1 text-xs text-slate-500">
            Atendimentos exclusivos para {user.nomeExibicao || user.login}
            {user.especialidade ? ` · ${user.especialidade}` : ''}
          </p>
        </div>
        {pacienteSel && (
          <div className="flex flex-wrap gap-2">
            <Button
              variant="primary"
              size="sm"
              onClick={() => {
                setPrintTipo('RECEITA');
                setPrintTitulo('');
                setPrintDetalhe('');
                setPrintOpen(true);
              }}
            >
              <Printer className="h-4 w-4" />
              Receita / Atestado / Relatório
            </Button>
          </div>
        )}
      </div>

      {erro && (
        <div className="animate-popIn mb-4 flex items-center justify-between rounded-md border border-red-200 bg-red-50 px-4 py-3 text-xs font-medium text-red-700">
          <span>{erro}</span>
          <button type="button" onClick={() => setErro(null)} className="tap-feedback px-1">✕</button>
        </div>
      )}
      {sucesso && (
        <div className="animate-popIn mb-4 flex items-center justify-between rounded-md border border-emerald-200 bg-emerald-50 px-4 py-3 text-xs font-medium text-emerald-700">
          <span>{sucesso}</span>
          <button type="button" onClick={() => setSucesso(null)} className="tap-feedback px-1">✕</button>
        </div>
      )}

      {carregando ? (
        <HeartbeatLoader label="Carregando..." sublabel="Carregando agenda e prontuários do consultório" />
      ) : (
        <div className="grid grid-cols-1 gap-6 lg:grid-cols-12">
        {/* Sidebar de pacientes do médico */}
        <aside className="lg:col-span-4 space-y-4">
          <div className="rounded-lg border border-slate-200 bg-white p-4">
            <div className="mb-3 flex gap-1 rounded-md border border-slate-200 bg-slate-50 p-0.5">
              <button
                type="button"
                onClick={() => setModoLista('MINHA_FILA')}
                className={`tap-feedback flex-1 rounded py-1.5 text-xs font-medium ${
                  modoLista === 'MINHA_FILA'
                    ? 'bg-white font-semibold text-[#0D5C63] shadow-sm'
                    : 'text-slate-600 hover:text-slate-900'
                }`}
              >
                Minha Fila/Agenda ({meusPacientes.length})
              </button>
              <button
                type="button"
                onClick={() => setModoLista('TODOS')}
                className={`tap-feedback flex-1 rounded py-1.5 text-xs font-medium ${
                  modoLista === 'TODOS'
                    ? 'bg-white font-semibold text-[#0D5C63] shadow-sm'
                    : 'text-slate-600 hover:text-slate-900'
                }`}
              >
                Todos ({pacientes.length})
              </button>
            </div>

            <div className="relative mb-3">
              <i className="bi bi-search pointer-events-none absolute left-3 top-2.5 text-xs text-slate-400" aria-hidden="true" />
              <input
                value={buscaPaciente}
                onChange={(e) => setBuscaPaciente(e.target.value)}
                placeholder="Buscar paciente por nome ou CPF..."
                className="w-full rounded-md border border-slate-200 bg-slate-50 pl-8 pr-3 py-1.5 text-xs text-slate-700 focus:border-[#0D5C63] focus:bg-white focus:outline-none"
              />
            </div>

            <div className="max-h-[420px] space-y-2 overflow-y-auto pr-1">
              {listaExibida.map((p) => {
                const tri = triagens.find(
                  (t) => t.pacienteId === p.id && t.status !== 'FINALIZADO' && t.status !== 'CANCELADO',
                );
                const ag = agendamentos.find((a) => a.pacienteId === p.id && a.status === 'AGENDADO');
                const ativo = pacienteSel?.id === p.id;
                return (
                  <button
                    key={p.id}
                    type="button"
                    onClick={() => setPacienteSel(p)}
                    className={`tap-feedback w-full rounded-md border p-3 text-left ${
                      ativo
                        ? 'border-[#0D5C63] bg-[#E6F2F3]'
                        : 'border-slate-200 bg-white hover:bg-slate-50'
                    }`}
                  >
                    <div className="flex items-start justify-between gap-2">
                      <span className="text-sm font-semibold text-slate-900">{p.nome}</span>
                      {tri && <ManchesterBadge prioridade={tri.prioridade} />}
                    </div>
                    <p className="mt-1 text-[11px] text-slate-500">
                      {calcularIdade(p.dataNascimento)} anos · {p.tipoSanguineo || 'TS n/i'}
                      {ag ? ` · ${formatarDataHora(ag.dataHora)}` : ''}
                    </p>
                    {p.alergias && (
                      <p className="mt-1 text-[11px] font-semibold text-red-600">Alergias: {p.alergias}</p>
                    )}
                  </button>
                );
              })}
            </div>
          </div>

          {/* Fila de chamada direta do consultório */}
          <div className="rounded-lg border border-slate-200 bg-white p-4">
            <h3 className="mb-3 border-b border-slate-100 pb-2 text-xs font-semibold uppercase tracking-wider text-slate-600">
              Minha Fila de Pré-Triagem
            </h3>
            <div className="space-y-2">
              {triagens
                .filter((t) => t.status !== 'FINALIZADO' && t.status !== 'CANCELADO')
                .map((t) => (
                  <div key={t.id} className="rounded-md border border-slate-200 p-2.5 text-xs">
                    <div className="flex items-center justify-between gap-2">
                      <span className="font-bold text-slate-800">{t.nomeSocial || t.pacienteNome}</span>
                      <ManchesterBadge prioridade={t.prioridade} />
                    </div>
                    <p className="mt-1 text-slate-600">{t.sintomas}</p>
                    <div className="mt-2 flex flex-wrap gap-1.5">
                      <Button
                        size="sm"
                        variant="lime"
                        onClick={() =>
                          void api
                            .chamarTriagem(t.id, t.salaConsultorio ?? undefined)
                            .then(() => {
                              setSucesso(`Paciente ${t.pacienteNome} chamado no painel!`);
                              return carregarFilaEAgenda();
                            })
                        }
                      >
                        <Megaphone className="h-3 w-3" /> Chamar
                      </Button>
                      <Button
                        size="sm"
                        variant="secondary"
                        onClick={() =>
                          void api.alterarStatusTriagem(t.id, 'FINALIZADO').then(carregarFilaEAgenda)
                        }
                      >
                        <CheckCircle2 className="h-3 w-3" /> Finalizar
                      </Button>
                    </div>
                  </div>
                ))}
            </div>
          </div>
        </aside>

        {/* Área principal do prontuário */}
        <section className="lg:col-span-8 space-y-5">
          {pacienteSel ? (
            <>
              {/* Banner SUS + Alertas de Alergia */}
              <div className="rounded-lg border border-slate-200 bg-white p-5">
                <div className="flex flex-wrap items-start justify-between gap-3">
                  <div className="flex items-center gap-3">
                    <span className="flex h-10 w-10 shrink-0 items-center justify-center rounded-md bg-[#0D5C63] text-sm font-semibold text-[#D4EE8B]">
                      {iniciaisNome(pacienteSel.nomeSocial || pacienteSel.nome)}
                    </span>
                    <div>
                      <h2 className="text-lg font-semibold text-slate-900">
                        {pacienteSel.nomeSocial || pacienteSel.nome}
                      </h2>
                      <p className="clinical-num text-xs text-slate-500">
                        Nasc: {formatarData(pacienteSel.dataNascimento)} ({calcularIdade(pacienteSel.dataNascimento)} anos) ·
                        CPF: {pacienteSel.cpf || '—'} · CNS: {pacienteSel.cns || '—'}
                      </p>
                    </div>
                  </div>
                  <Badge tone="teal">Tipo Sanguíneo: {pacienteSel.tipoSanguineo || 'Não inf.'}</Badge>
                </div>

                {pacienteSel.alergias && (
                  <div className="mt-3 flex items-center gap-2 rounded-md border border-red-200 bg-red-50 px-3.5 py-2.5 text-xs font-semibold text-red-800">
                    <ShieldAlert className="h-4 w-4 shrink-0 text-red-600" />
                    ALERTA DE ALERGIA: {pacienteSel.alergias}
                  </div>
                )}

                {ultimoSinal && (
                  <div className="clinical-num mt-3 flex flex-wrap items-center gap-2 rounded-md border border-slate-200/80 bg-slate-50 px-3.5 py-2 text-[11px] text-slate-600">
                    <span className="font-semibold uppercase tracking-wide text-slate-600">Últimos Sinais:</span>
                    <span className="inline-flex items-center gap-1 rounded border border-slate-200 bg-white px-2 py-0.5 font-mono">
                      FC {ultimoSinal.frequenciaCardiaca ?? '—'} bpm
                    </span>
                    <span className="inline-flex items-center gap-1 rounded border border-slate-200 bg-white px-2 py-0.5 font-mono">
                      SpO₂ {ultimoSinal.saturacaoO2 ?? '—'}%
                    </span>
                    <span className="inline-flex items-center gap-1 rounded border border-slate-200 bg-white px-2 py-0.5 font-mono">
                      Temp {ultimoSinal.temperaturaC ?? '—'} °C
                    </span>
                    <span className="inline-flex items-center gap-1 rounded border border-slate-200 bg-white px-2 py-0.5 font-mono">
                      PA{' '}
                      {ultimoSinal.pressaoSistolica && ultimoSinal.pressaoDiastolica
                        ? `${ultimoSinal.pressaoSistolica}/${ultimoSinal.pressaoDiastolica}`
                        : '—'}
                    </span>
                  </div>
                )}

                <form onSubmit={handleSalvarDadosClinicos} className="mt-4 grid grid-cols-1 gap-2 sm:grid-cols-4">
                  <input
                    value={tipoSang}
                    onChange={(e) => setTipoSang(e.target.value)}
                    placeholder="Tipo Sanguíneo (ex: O+)"
                    className="rounded-md border border-slate-300 px-2.5 py-1.5 text-xs"
                  />
                  <input
                    value={alergias}
                    onChange={(e) => setAlergias(e.target.value)}
                    placeholder="Alergias..."
                    className="rounded-md border border-slate-300 px-2.5 py-1.5 text-xs"
                  />
                  <input
                    value={comorbidades}
                    onChange={(e) => setComorbidades(e.target.value)}
                    placeholder="Comorbidades..."
                    className="rounded-md border border-slate-300 px-2.5 py-1.5 text-xs"
                  />
                  <Button type="submit" size="sm" variant="secondary">Atualizar Base Clínica</Button>
                </form>
              </div>

              {/* Abas clínicas */}
              <div className="flex flex-wrap gap-6 border-b border-slate-200" role="tablist">
                {(
                  [
                    ['PRONTUARIO', `Evolução, Receitas & Exames (${historico.length})`],
                    ['DADOS', 'Dados do Paciente'],
                    ['SINAIS', `Sinais Vitais & IMC (${sinais.length})`],
                    ['ALERTAS', `Alertas Clínicos (${alertas.length})`],
                  ] as const
                ).map(([k, lbl]) => (
                  <button
                    key={k}
                    type="button"
                    role="tab"
                    aria-selected={abaClinica === k}
                    onClick={() => setAbaClinica(k)}
                    className={`border-b-2 pb-2.5 text-xs font-semibold transition-colors ${
                      abaClinica === k
                        ? 'border-[#0D5C63] text-[#0D5C63]'
                        : 'border-transparent text-slate-500 hover:text-slate-800'
                    }`}
                  >
                    {lbl}
                  </button>
                ))}
              </div>

              {abaClinica === 'DADOS' && (
                <div
                  key={`${pacienteSel.id}-dados`}
                  className="animate-tabEnter grid grid-cols-1 gap-4 md:grid-cols-2"
                >
                  <div className="rounded-lg border border-slate-200 bg-white p-5">
                    <h3 className="mb-4 flex items-center gap-2 border-b border-slate-100 pb-2.5 text-sm font-semibold text-slate-900">
                      <UserRound className="h-4 w-4 text-slate-500" />
                      Identificação Civil e Cartão SUS
                    </h3>
                    <dl className="grid grid-cols-1 gap-3 sm:grid-cols-2">
                      <InfoCampo label="Nome completo" valor={pacienteSel.nome} />
                      <InfoCampo label="Nome social" valor={pacienteSel.nomeSocial} />
                      <InfoCampo label="CPF" valor={pacienteSel.cpf} />
                      <InfoCampo label="Cartão Nacional de Saúde (CNS)" valor={pacienteSel.cns} />
                      <InfoCampo
                        label="Nascimento / Idade"
                        valor={`${formatarData(pacienteSel.dataNascimento)} (${calcularIdade(pacienteSel.dataNascimento) ?? '—'} anos)`}
                      />
                      <InfoCampo label="Sexo biológico" valor={pacienteSel.sexoBiologico} />
                      <InfoCampo label="Identidade de gênero" valor={pacienteSel.identidadeGenero} />
                      <InfoCampo label="Raça / Cor" valor={pacienteSel.racaCor} />
                      <InfoCampo label="Nacionalidade" valor={pacienteSel.nacionalidade} />
                      <InfoCampo label="Naturalidade" valor={pacienteSel.naturalidade} />
                    </dl>
                  </div>

                  <div className="space-y-4">
                    <div className="rounded-lg border border-slate-200 bg-white p-5">
                      <h3 className="mb-4 flex items-center gap-2 border-b border-slate-100 pb-2.5 text-sm font-semibold text-slate-900">
                        <Phone className="h-4 w-4 text-slate-500" />
                        Filiação e Contatos
                      </h3>
                      <dl className="grid grid-cols-1 gap-3 sm:grid-cols-2">
                        <InfoCampo label="Nome da mãe" valor={pacienteSel.nomeMae} />
                        <InfoCampo label="Nome do pai" valor={pacienteSel.nomePai} />
                        <InfoCampo label="Telefone" valor={pacienteSel.telefone} />
                        <InfoCampo label="E-mail" valor={pacienteSel.email} />
                        <InfoCampo label="Contato de emergência" valor={pacienteSel.contatoEmergencia} />
                        <InfoCampo label="Acesso no portal" valor={pacienteSel.usuario || 'Sem conta vinculada'} />
                      </dl>
                    </div>

                    <div className="rounded-lg border border-slate-200 bg-white p-5">
                      <h3 className="mb-4 flex items-center gap-2 border-b border-slate-100 pb-2.5 text-sm font-semibold text-slate-900">
                        <Home className="h-4 w-4 text-slate-500" />
                        Endereço Residencial
                      </h3>
                      <dl className="grid grid-cols-1 gap-3 sm:grid-cols-2">
                        <InfoCampo
                          label="Logradouro e número"
                          valor={
                            pacienteSel.logradouro
                              ? `${pacienteSel.logradouro}${pacienteSel.numero ? `, nº ${pacienteSel.numero}` : ''}`
                              : pacienteSel.endereco
                          }
                        />
                        <InfoCampo label="Complemento" valor={pacienteSel.complemento} />
                        <InfoCampo label="Bairro" valor={pacienteSel.bairro} />
                        <InfoCampo
                          label="Município / UF"
                          valor={
                            pacienteSel.municipio
                              ? `${pacienteSel.municipio}${pacienteSel.uf ? ` - ${pacienteSel.uf}` : ''}`
                              : null
                          }
                        />
                        <InfoCampo label="CEP" valor={pacienteSel.cep} />
                      </dl>
                    </div>
                  </div>

                  <div className="md:col-span-2 rounded-lg border border-slate-200 bg-white p-5">
                    <h3 className="mb-4 flex items-center gap-2 border-b border-slate-100 pb-2.5 text-sm font-semibold text-slate-900">
                      <Stethoscope className="h-4 w-4 text-slate-500" />
                      Resumo Clínico Cadastrado
                    </h3>
                    <dl className="grid grid-cols-1 gap-4 sm:grid-cols-3">
                      <InfoCampo label="Tipo sanguíneo" valor={pacienteSel.tipoSanguineo} />
                      <InfoCampo
                        label="Gestante"
                        valor={
                          pacienteSel.gestante === null
                            ? 'Não informado'
                            : pacienteSel.gestante
                              ? 'Sim'
                              : 'Não'
                        }
                      />
                      <InfoCampo label="Deficiência / Acessibilidade" valor={pacienteSel.deficiencia} />
                      <InfoCampo label="Alergias declaradas" valor={pacienteSel.alergias} />
                      <InfoCampo label="Comorbidades" valor={pacienteSel.comorbidades} />
                      <InfoCampo label="Medicamentos de uso contínuo" valor={pacienteSel.medicamentosUsoContinuo} />
                    </dl>
                  </div>
                </div>
              )}

              {abaClinica === 'PRONTUARIO' && (
                <div key={`${pacienteSel.id}-prontuario`} className="animate-tabEnter space-y-5">
                  <form
                    onSubmit={handleCriarRegistro}
                    className="space-y-3 rounded-lg border border-slate-200 bg-white p-5"
                  >
                    <div className="flex flex-wrap items-center justify-between gap-2">
                      <h3 className="text-sm font-bold text-[#08474D]">Novo Registro no Prontuário</h3>
                      <div className="flex flex-wrap gap-1.5">
                        {(['ATENDIMENTO', 'RECEITA', 'EXAME'] as const).map((tp) => (
                          <button
                            key={tp}
                            type="button"
                            onClick={() => setRegTipo(tp)}
                            className={`tap-feedback rounded-lg px-3 py-1 text-xs font-bold ${
                              regTipo === tp
                                ? 'bg-[#D4EE8B] text-[#08474D]'
                                : 'bg-slate-100 text-slate-600 hover:bg-slate-200'
                            }`}
                          >
                            {formatarTipoRegistro(tp)}
                          </button>
                        ))}
                      </div>
                    </div>

                    {/* Atalhos clínicos de produtividade (SOAP e modelos rápidos) */}
                    <div className="flex flex-wrap items-center gap-1.5 rounded-xl bg-slate-50 px-3 py-2 text-[11px]">
                      <span className="font-semibold text-slate-500">Atalhos:</span>
                      <button
                        type="button"
                        onClick={() => {
                          setRegTipo('ATENDIMENTO');
                          setRegTitulo((t) => t || 'Evolução Ambulatorial (SOAP)');
                          setRegDetalhe(
                            'S (Subjetivo - Queixa): \nO (Objetivo - Exame físico): \nA (Avaliação - Hipótese diagnóstica): \nP (Plano - Conduta e orientações): ',
                          );
                        }}
                        className="rounded-md border border-slate-200 bg-white px-2.5 py-1 font-semibold text-[#0D5C63] hover:bg-[#E6F2F3]"
                      >
                        <i className="bi bi-journal-text mr-1" aria-hidden="true" />
                        Estrutura SOAP
                      </button>
                      <button
                        type="button"
                        onClick={() => {
                          setRegTipo('RECEITA');
                          setRegTitulo('Dipirona Sódica 500mg');
                          setRegDetalhe('Tomar 1 comprimido por via oral a cada 6 horas em caso de dor ou febre, por até 5 dias.');
                        }}
                        className="rounded-md border border-slate-200 bg-white px-2.5 py-1 font-semibold text-slate-700 hover:bg-slate-100"
                      >
                        <i className="bi bi-prescription2 mr-1" aria-hidden="true" />
                        Modelo Sintomático
                      </button>
                      <button
                        type="button"
                        onClick={() => {
                          setPrintTipo('SOLICITACAO_EXAMES');
                          setPrintTitulo('Hemograma Completo, Glicemia de Jejum, HbA1c, Perfil Lipídico, Creatinina');
                          setPrintDetalhe('Jejum de 8 a 12 horas. Avaliação clínica de rotina.');
                          setPrintOpen(true);
                        }}
                        className="rounded-md border border-slate-200 bg-white px-2.5 py-1 font-semibold text-slate-700 hover:bg-slate-100"
                      >
                        <i className="bi bi-file-earmark-medical mr-1" aria-hidden="true" />
                        Guia de Exames (PDF)
                      </button>
                    </div>

                    {avisosAlergia.length > 0 && (
                      <div className="rounded-xl border-2 border-red-400 bg-red-50 p-3 text-xs text-red-800">
                        <div className="flex items-center gap-2 font-bold">
                          <AlertTriangle className="h-4 w-4 text-red-600" />
                          ATENÇÃO PRESCRIÇÃO — CONFLITO COM ALERGIA DETECTADO!
                        </div>
                        <ul className="mt-1 list-disc pl-5">
                          {avisosAlergia.map((av) => (
                            <li key={av}>{av}</li>
                          ))}
                        </ul>
                      </div>
                    )}

                    <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
                      <div>
                        <label className="mb-1 block text-xs font-medium text-slate-700">
                          {regTipo === 'RECEITA' ? 'Medicamento prescrito *' : 'Título / Procedimento *'}
                        </label>
                        <input
                          required
                          value={regTitulo}
                          onChange={(e) => setRegTitulo(e.target.value)}
                          placeholder={
                            regTipo === 'RECEITA'
                              ? 'Ex: Amoxicilina 500mg ou Paracetamol 750mg'
                              : 'Ex: Hemograma Completo / Evolução'
                          }
                          className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
                        />
                      </div>
                      {regTipo === 'EXAME' && (
                        <div>
                          <label className="mb-1 block text-xs font-medium text-slate-700">Unidade do resultado *</label>
                          <input
                            required
                            value={regUnidade}
                            onChange={(e) => setRegUnidade(e.target.value)}
                            placeholder="mg/dL, %, imagem..."
                            className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
                          />
                        </div>
                      )}
                    </div>

                    <div>
                      <label className="mb-1 block text-xs font-medium text-slate-700">
                        {regTipo === 'RECEITA' ? 'Posologia e duração *' : 'Descrição / Conduta *'}
                      </label>
                      <textarea
                        required
                        rows={2}
                        value={regDetalhe}
                        onChange={(e) => setRegDetalhe(e.target.value)}
                        className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
                      />
                    </div>

                    <div>
                      <label className="mb-1 block text-xs font-medium text-slate-700">
                        Anotação Médica Restrita (uso exclusivo do corpo clínico)
                      </label>
                      <textarea
                        rows={2}
                        value={regNota}
                        onChange={(e) => setRegNota(e.target.value)}
                        placeholder="Observações sigilosas da equipe médica..."
                        className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
                      />
                    </div>

                    {regTipo === 'EXAME' && (
                      <div>
                        <label className="mb-1 block text-xs font-medium text-slate-700">
                          Arquivo do Exame (PDF, PNG ou JPG) *
                        </label>
                        <label className="flex cursor-pointer items-center gap-2 rounded-xl border border-dashed border-[#0D5C63]/40 bg-[#E6F2F3]/40 p-3 text-xs font-medium text-[#08474D]">
                          <Upload className="h-4 w-4" />
                          <span>{regAnexo ? regAnexo.name : 'Selecionar documento ou exame (PDF, PNG ou JPG)...'}</span>
                          <input
                            type="file"
                            accept=".pdf,.png,.jpg,.jpeg"
                            required
                            onChange={(e) => setRegAnexo(e.target.files?.[0] ?? null)}
                            className="hidden"
                          />
                        </label>
                      </div>
                    )}

                    <div className="flex justify-end gap-2">
                      {regTipo === 'RECEITA' && regTitulo && (
                        <Button
                          type="button"
                          variant="secondary"
                          onClick={() => {
                            setPrintTipo('RECEITA');
                            setPrintOpen(true);
                          }}
                        >
                          <Printer className="h-4 w-4" /> Pré-visualizar Receita
                        </Button>
                      )}
                      <Button type="submit" loading={salvandoReg}>Salvar no Prontuário</Button>
                    </div>
                  </form>

                  <div className="flex flex-wrap gap-2">
                    {(
                      [
                        ['TODOS', 'Todos', 'bi-grid'],
                        ['ATENDIMENTO', 'Evoluções Clínicas', 'bi-clipboard2-pulse'],
                        ['RECEITA', 'Receitas Médicas', 'bi-prescription2'],
                        ['EXAME', 'Exames / Laudos', 'bi-file-earmark-medical'],
                      ] as const
                    ).map(([chave, label, icone]) => (
                      <button
                        key={chave}
                        type="button"
                        onClick={() => setFiltroHistorico(chave)}
                        className={`tap-feedback inline-flex items-center gap-1.5 rounded-md px-3 py-1.5 text-xs font-medium ${
                          filtroHistorico === chave
                            ? 'bg-[#0D5C63] text-white'
                            : 'border border-slate-200 bg-white text-slate-600 hover:bg-slate-50'
                        }`}
                      >
                        <i className={`bi ${icone}`} aria-hidden="true" />
                        {label}
                      </button>
                    ))}
                  </div>

                  <div className="space-y-3">
                    {historicoFiltrado.map((r) => (
                      <div key={r.id} className="rounded-lg border border-slate-200 bg-white p-4">
                        <div className="flex flex-wrap items-center justify-between gap-2">
                          <div className="flex items-center gap-2">
                            <Badge tone={r.tipo === 'EXAME' ? 'sky' : r.tipo === 'RECEITA' ? 'lime' : 'teal'}>
                              {formatarTipoRegistro(r.tipo)}
                            </Badge>
                            <h4 className="font-bold text-slate-800">{r.titulo}</h4>
                          </div>
                          <span className="text-xs text-slate-400">
                            {formatarDataHora(r.criadoEm)} · Dr(a). {r.responsavel}
                          </span>
                        </div>
                        <p className="mt-2 text-sm text-slate-700">
                          {r.detalhe} {r.unidade ? `(${r.unidade})` : ''}
                        </p>
                        {r.nota && (
                          <div className="mt-2 rounded-lg bg-amber-50 px-3 py-2 text-xs text-amber-900 border border-amber-200">
                            <strong>Anotação Médica Restrita:</strong> {r.nota}
                          </div>
                        )}
                        <div className="mt-2 flex flex-wrap gap-2">
                          {r.anexoNome && (
                            <button
                              type="button"
                              onClick={() => void handleDownloadAnexo(r.id, r.anexoNome)}
                              className="inline-flex items-center gap-1.5 rounded-lg bg-[#E6F2F3] px-3 py-1.5 text-xs font-semibold text-[#08474D] hover:bg-[#d2eaec]"
                            >
                              <Download className="h-3.5 w-3.5" />
                              Baixar {r.anexoNome}
                            </button>
                          )}
                          {r.tipo === 'RECEITA' && (
                            <button
                              type="button"
                              onClick={() => {
                                setPrintTipo('RECEITA');
                                setPrintTitulo(r.titulo);
                                setPrintDetalhe(r.detalhe);
                                setPrintOpen(true);
                              }}
                              className="inline-flex items-center gap-1.5 rounded-lg border border-slate-200 bg-slate-50 px-3 py-1.5 text-xs font-semibold text-slate-700 hover:bg-slate-100"
                            >
                              <i className="bi bi-printer" aria-hidden="true" />
                              Imprimir Receita
                            </button>
                          )}
                        </div>
                      </div>
                    ))}
                  </div>
                </div>
              )}

              {abaClinica === 'SINAIS' && (
                <div key={`${pacienteSel.id}-sinais`} className="animate-tabEnter space-y-5">
                  <div className="grid grid-cols-1 gap-3 sm:grid-cols-2 lg:grid-cols-4">
                    <SparklineChart
                      titulo="Freq. Cardíaca"
                      unidade="bpm"
                      valores={sinais.map((s) => s.frequenciaCardiaca).filter((v): v is number => v !== null)}
                    />
                    <SparklineChart
                      titulo="Saturação O₂"
                      unidade="%"
                      cor="#0284c7"
                      valores={sinais.map((s) => s.saturacaoO2).filter((v): v is number => v !== null)}
                    />
                    <SparklineChart
                      titulo="Temperatura"
                      unidade="°C"
                      cor="#d97706"
                      valores={sinais.map((s) => s.temperaturaC).filter((v): v is number => v !== null)}
                    />
                    <SparklineChart
                      titulo="IMC"
                      unidade="kg/m²"
                      cor="#059669"
                      valores={sinais.map((s) => s.imc).filter((v): v is number => v !== null)}
                    />
                  </div>

                  <form
                    onSubmit={handleRegistrarSinais}
                    className="grid grid-cols-2 gap-3 rounded-lg border border-slate-200 bg-white p-5 sm:grid-cols-4"
                  >
                    <h3 className="col-span-full text-sm font-semibold text-slate-900">Nova Medição de Sinais Vitais</h3>
                    <input type="number" placeholder="FC (bpm)" value={fc} onChange={(e) => setFc(e.target.value)} className="rounded-md border border-slate-300 px-3 py-2 text-xs" />
                    <input type="number" placeholder="SpO2 (%)" value={spo2} onChange={(e) => setSpo2(e.target.value)} className="rounded-md border border-slate-300 px-3 py-2 text-xs" />
                    <input type="number" step="0.1" placeholder="Temp (°C)" value={temp} onChange={(e) => setTemp(e.target.value)} className="rounded-md border border-slate-300 px-3 py-2 text-xs" />
                    <input type="number" placeholder="PA Sistólica" value={paSis} onChange={(e) => setPaSis(e.target.value)} className="rounded-md border border-slate-300 px-3 py-2 text-xs" />
                    <input type="number" placeholder="PA Diastólica" value={paDia} onChange={(e) => setPaDia(e.target.value)} className="rounded-md border border-slate-300 px-3 py-2 text-xs" />
                    <input type="number" step="0.1" placeholder="Peso (kg)" value={peso} onChange={(e) => setPeso(e.target.value)} className="rounded-md border border-slate-300 px-3 py-2 text-xs" />
                    <input type="number" step="0.1" placeholder="Altura (cm)" value={altura} onChange={(e) => setAltura(e.target.value)} className="rounded-md border border-slate-300 px-3 py-2 text-xs" />
                    <Button type="submit" size="sm">Registrar Sinais</Button>
                  </form>

                  <div className="overflow-x-auto rounded-lg border border-slate-200 bg-white p-4">
                    <table className="w-full text-left text-xs">
                      <thead>
                        <tr className="border-b border-slate-200 text-[11px] uppercase tracking-wider text-slate-500">
                          <th className="py-2 font-medium">Data</th>
                          <th className="py-2 font-medium">FC</th>
                          <th className="py-2 font-medium">SpO₂</th>
                          <th className="py-2 font-medium">Temp</th>
                          <th className="py-2 font-medium">PA</th>
                          <th className="py-2 font-medium">IMC</th>
                          <th className="py-2 font-medium">Responsável</th>
                        </tr>
                      </thead>
                      <tbody className="clinical-num divide-y divide-slate-100">
                        {sinais.map((s) => (
                          <tr key={s.id}>
                            <td className="py-2">{formatarDataHora(s.medidoEm)}</td>
                            <td className="py-2 font-mono">{s.frequenciaCardiaca ?? '—'} bpm</td>
                            <td className="py-2 font-mono">{s.saturacaoO2 ?? '—'}%</td>
                            <td className="py-2 font-mono">{s.temperaturaC ?? '—'} °C</td>
                            <td className="py-2 font-mono">
                              {s.pressaoSistolica && s.pressaoDiastolica
                                ? `${s.pressaoSistolica}/${s.pressaoDiastolica}`
                                : '—'}
                            </td>
                            <td className="py-2 font-mono font-semibold">{s.imc ?? '—'}</td>
                            <td className="py-2 text-slate-500">{formatarResponsavelSinal(s.registradoPor)}</td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                </div>
              )}

              {abaClinica === 'ALERTAS' && (
                <div key={`${pacienteSel.id}-alertas`} className="animate-tabEnter space-y-3">
                  {alertas.length === 0 ? (
                    <div className="rounded-lg border border-slate-200 bg-white p-8 text-center text-sm text-slate-500">
                      <Activity className="mx-auto mb-2 h-6 w-6 text-emerald-600" />
                      Nenhum alerta clínico disparado para este paciente.
                    </div>
                  ) : (
                    alertas.map((a) => (
                      <div key={a.id} className="rounded-lg border border-red-200 bg-white p-4">
                        <div className="flex items-center justify-between gap-2">
                          <Badge tone={a.severidade === 'CRITICA' || a.severidade === 'ALTA' ? 'red' : 'amber'}>
                            {formatarSeveridade(a.severidade)} · {formatarRegraAlerta(a.regra)}
                          </Badge>
                          <span className="clinical-num text-xs text-slate-400">{formatarDataHora(a.criadoEm)}</span>
                        </div>
                        <p className="mt-2 text-sm font-medium text-slate-800">{a.justificativa}</p>
                      </div>
                    ))
                  )}
                </div>
              )}
            </>
          ) : (
            <div className="rounded-lg border border-slate-200 bg-white p-12 text-center text-sm text-slate-500">
              <FileText className="mx-auto mb-2 h-8 w-8 text-slate-400" />
              Selecione um paciente na barra lateral para abrir o prontuário eletrônico.
            </div>
          )}
        </section>
      </div>
      )}

      {pacienteSel && (
        <PrintableDocumentModal
          open={printOpen}
          onClose={() => setPrintOpen(false)}
          tipoInicial={printTipo}
          profissional={user}
          paciente={pacienteSel}
          registros={historico}
          sinais={sinais}
          tituloReceitaInicial={printTitulo || (regTipo === 'RECEITA' ? regTitulo : '')}
          detalheReceitaInicial={printDetalhe || (regTipo === 'RECEITA' ? regDetalhe : '')}
        />
      )}
    </AppShell>
  );
};
