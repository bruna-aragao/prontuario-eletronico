import React, { useCallback, useEffect, useMemo, useState } from 'react';
import { CalendarPlus, Download, Printer } from 'lucide-react';
import { api, ApiError } from '../services/api';
import { useAuth } from '../contexts/AuthContext';
import type {
  AgendamentoResponse,
  PacienteResponse,
  RegistroResponse,
  SinalHistoricoResponse,
  StatusAgendamento,
  TipoAgendamento,
  TipoRegistro,
} from '../types';
import { AppShell } from '../components/templates/AppShell';
import { Badge } from '../components/atoms/Badge';
import { Button } from '../components/atoms/Button';
import { HeartbeatLoader } from '../components/molecules/HeartbeatLoader';
import { SparklineChart } from '../components/molecules/SparklineChart';
import { PrintableDocumentModal } from '../components/organisms/PrintableDocumentModal';
import {
  calcularIdade,
  formatarData,
  formatarDataHora,
  formatarStatusAgendamento,
  formatarTipoAgendamento,
  formatarTipoRegistro,
} from '../utils/formatters';

/**
 * Portal do Paciente (+saúde), organizado segundo boas práticas de portais de saúde (padrão Unimed):
 * cartão digital do paciente com máscara de privacidade, card de próximo compromisso em destaque,
 * filtros rápidos por receitas/exames/consultas e agendamento simplificado.
 */
export const PacientePage: React.FC = () => {
  const { user, medicos } = useAuth();
  const [aba, setAba] = useState<'HISTORICO' | 'SINAIS' | 'AGENDA'>('HISTORICO');
  const [filtroTipo, setFiltroTipo] = useState<'TODOS' | TipoRegistro>('TODOS');
  const [filtroAgenda, setFiltroAgenda] = useState<'TODOS' | StatusAgendamento>('TODOS');
  const [ocultarDados, setOcultarDados] = useState(false);

  const [paciente, setPaciente] = useState<PacienteResponse | null>(null);
  const [historico, setHistorico] = useState<RegistroResponse[]>([]);
  const [sinais, setSinais] = useState<SinalHistoricoResponse[]>([]);
  const [agenda, setAgenda] = useState<AgendamentoResponse[]>([]);
  const [carregando, setCarregando] = useState(true);

  const [agTipo, setAgTipo] = useState<TipoAgendamento>('CONSULTA');
  const [agMedico, setAgMedico] = useState('');
  const [agDesc, setAgDesc] = useState('');
  const [agDataHora, setAgDataHora] = useState('');

  const [erro, setErro] = useState<string | null>(null);
  const [sucesso, setSucesso] = useState<string | null>(null);
  const [printOpen, setPrintOpen] = useState(false);
  const [printTipoInicial, setPrintTipoInicial] = useState<'RELATORIO_CLINICO' | 'RECEITA'>('RELATORIO_CLINICO');
  const [printTituloReceita, setPrintTituloReceita] = useState('');
  const [printDetalheReceita, setPrintDetalheReceita] = useState('');

  const carregarTudo = useCallback(async () => {
    if (!user?.pacienteId) {
      setCarregando(false);
      return;
    }
    try {
      const [pac, hist, sin, ags] = await Promise.all([
        api.buscarPaciente(user.pacienteId),
        api.historicoPaciente(user.pacienteId),
        api.sinaisPaciente(user.pacienteId),
        api.listarAgendamentos({ incluirTodos: true }),
      ]);
      setPaciente(pac);
      setHistorico(hist);
      setSinais(sin);
      setAgenda(ags);
    } finally {
      setCarregando(false);
    }
  }, [user?.pacienteId]);

  useEffect(() => {
    void carregarTudo();
  }, [carregarTudo]);

  const proximoCompromisso = useMemo(
    () =>
      agenda
        .filter((a) => a.status === 'AGENDADO')
        .sort((a, b) => a.dataHora.localeCompare(b.dataHora))[0] ?? null,
    [agenda],
  );

  const historicoFiltrado = useMemo(
    () => (filtroTipo === 'TODOS' ? historico : historico.filter((r) => r.tipo === filtroTipo)),
    [historico, filtroTipo],
  );

  const agendaFiltrada = useMemo(
    () => (filtroAgenda === 'TODOS' ? agenda : agenda.filter((a) => a.status === filtroAgenda)),
    [agenda, filtroAgenda],
  );

  const handleAgendar = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!user?.pacienteId || !agDataHora) return;
    setErro(null);
    const med = medicos.find((m) => m.login === agMedico);
    try {
      await api.criarAgendamento({
        pacienteId: user.pacienteId,
        tipo: agTipo,
        descricao: agDesc,
        dataHora: agDataHora.length === 16 ? `${agDataHora}:00` : agDataHora,
        medicoLogin: agMedico || null,
        especialidade: med?.especialidade || null,
      });
      setSucesso('Agendamento confirmado! Você receberá notificações por aqui.');
      setAgDesc('');
      await carregarTudo();
    } catch (err) {
      setErro(err instanceof ApiError ? err.message : 'Não foi possível agendar.');
    }
  };

  const handleDownload = async (regId: number, nome?: string | null) => {
    if (!user?.pacienteId) return;
    try {
      const blob = await api.baixarAnexoBlob(user.pacienteId, regId);
      const url = URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = nome || `exame-${regId}.pdf`;
      a.click();
      URL.revokeObjectURL(url);
    } catch (err) {
      setErro(err instanceof ApiError ? err.message : 'Erro ao baixar exame.');
    }
  };

  const mascara = (valor?: string | null, fallback = 'Não informado') => {
    if (ocultarDados) return '••••••••••';
    return valor && valor.trim() ? valor : fallback;
  };

  if (!user) return null;

  return (
    <AppShell>
      {carregando ? (
        <HeartbeatLoader label="Carregando..." sublabel="Carregando seu histórico clínico e agendamentos" />
      ) : (
        <>
          {/* Topo modular padrão portal de saúde (Cartão Digital + Próximo Compromisso) */}
          <div className="mb-6 grid grid-cols-1 gap-4 lg:grid-cols-12">
            {/* Cartão Digital do Paciente */}
            <div className="lg:col-span-7 rounded-2xl border border-slate-200 bg-white p-6 shadow-sm">
              <div className="flex flex-wrap items-start justify-between gap-3">
                <div>
                  <span className="inline-flex items-center gap-1.5 text-[11px] font-bold uppercase tracking-wider text-[#0D5C63]">
                    <i className="bi bi-person-vcard-fill text-sm" aria-hidden="true" />
                    Cartão Digital do Paciente
                  </span>
                  <h1 className="mt-1 text-2xl font-bold text-[#08474D]">
                    Olá, {paciente?.nomeSocial || paciente?.nome || user.nomeExibicao || user.login}
                  </h1>
                  <p className="mt-0.5 text-xs text-slate-500">
                    Prontuário #{user.pacienteId ?? '—'} · Nasc.: {formatarData(paciente?.dataNascimento)} (
                    {calcularIdade(paciente?.dataNascimento) ?? '—'} anos)
                  </p>
                </div>

                <div className="flex flex-wrap gap-2">
                  <Button
                    variant="secondary"
                    size="sm"
                    onClick={() => setOcultarDados((v) => !v)}
                    title="Ocultar ou exibir dados sensíveis em locais públicos"
                  >
                    <i className={`bi ${ocultarDados ? 'bi-eye' : 'bi-eye-slash'} text-sm`} aria-hidden="true" />
                    {ocultarDados ? 'Mostrar dados' : 'Ocultar dados'}
                  </Button>
                  <Button
                    variant="lime"
                    size="sm"
                    disabled={!paciente}
                    onClick={() => {
                      setPrintTipoInicial('RELATORIO_CLINICO');
                      setPrintTituloReceita('');
                      setPrintDetalheReceita('');
                      setPrintOpen(true);
                    }}
                  >
                    <Printer className="h-4 w-4" />
                    Resumo Clínico
                  </Button>
                </div>
              </div>

              <div className="mt-4 grid grid-cols-1 gap-2.5 sm:grid-cols-2">
                <div className="rounded-xl bg-slate-50 p-3 text-xs">
                  <span className="font-semibold text-slate-500">Cartão SUS (CNS):</span>{' '}
                  <strong className="font-mono text-slate-800">{mascara(paciente?.cns)}</strong>
                </div>
                <div className="rounded-xl bg-slate-50 p-3 text-xs">
                  <span className="font-semibold text-slate-500">Tipo Sanguíneo:</span>{' '}
                  <strong className="text-[#08474D]">{mascara(paciente?.tipoSanguineo)}</strong>
                </div>
                <div className="rounded-xl bg-red-50/70 p-3 text-xs text-red-800">
                  <span className="inline-flex items-center gap-1 font-semibold">
                    <i className="bi bi-shield-exclamation" aria-hidden="true" /> Alergias:
                  </span>{' '}
                  {mascara(paciente?.alergias, 'Nenhuma informada')}
                </div>
                <div className="rounded-xl bg-slate-50 p-3 text-xs">
                  <span className="font-semibold text-slate-500">Comorbidades:</span>{' '}
                  {mascara(paciente?.comorbidades, 'Nenhuma registrada')}
                </div>
              </div>
            </div>

            {/* Card Próximo Compromisso */}
            <div className="lg:col-span-5 flex flex-col justify-between rounded-2xl border border-[#0D5C63]/20 bg-gradient-to-br from-[#08474D] to-[#0D5C63] p-6 text-white shadow-sm">
              <div>
                <span className="inline-flex items-center gap-1.5 text-[11px] font-bold uppercase tracking-wider text-[#D4EE8B]">
                  <i className="bi bi-calendar2-check text-sm" aria-hidden="true" />
                  Próximo Compromisso
                </span>
                {proximoCompromisso ? (
                  <div className="mt-3 space-y-1.5">
                    <p className="text-lg font-bold leading-snug">{proximoCompromisso.descricao}</p>
                    <p className="text-xs text-teal-100">
                      <i className="bi bi-clock mr-1" aria-hidden="true" />
                      {formatarDataHora(proximoCompromisso.dataHora)}
                    </p>
                    <p className="text-xs text-teal-100">
                      <i className="bi bi-person-badge mr-1" aria-hidden="true" />
                      {proximoCompromisso.medicoNome || 'Equipe Clínica'}
                      {proximoCompromisso.especialidade ? ` · ${proximoCompromisso.especialidade}` : ''}
                    </p>
                  </div>
                ) : (
                  <div className="mt-3">
                    <p className="text-base font-semibold">Nenhuma consulta pendente</p>
                    <p className="mt-1 text-xs text-teal-100">
                      Agende consultas médicas ou exames laboratoriais diretamente pelo portal.
                    </p>
                  </div>
                )}
              </div>

              <div className="mt-4 flex flex-wrap gap-2">
                <Button variant="lime" size="sm" onClick={() => setAba('AGENDA')}>
                  <CalendarPlus className="h-4 w-4" />
                  {proximoCompromisso ? 'Gerenciar Agenda' : 'Agendar Agora'}
                </Button>
                <Button variant="secondary" size="sm" onClick={() => setAba('HISTORICO')}>
                  <i className="bi bi-prescription2" aria-hidden="true" />
                  Ver Receitas
                </Button>
              </div>
            </div>
          </div>

          {erro && <div className="animate-popIn mb-4 rounded-xl bg-red-50 p-3 text-xs font-medium text-red-700">{erro}</div>}
          {sucesso && <div className="animate-popIn mb-4 rounded-xl bg-emerald-50 p-3 text-xs font-medium text-emerald-700">{sucesso}</div>}

          <div className="mb-5 flex flex-wrap gap-2" role="tablist">
            {(
              [
                ['HISTORICO', `Receitas, Exames & Consultas (${historico.length})`, 'bi-journal-medical'],
                ['SINAIS', `Meus Sinais Vitais & IMC (${sinais.length})`, 'bi-heart-pulse'],
                ['AGENDA', `Meus Agendamentos (${agenda.length})`, 'bi-calendar2-week'],
              ] as const
            ).map(([k, lbl, icone]) => (
              <button
                key={k}
                type="button"
                role="tab"
                aria-selected={aba === k}
                onClick={() => setAba(k)}
                className={`tap-feedback inline-flex items-center gap-1.5 rounded-xl px-4 py-2 text-xs font-bold ${
                  aba === k
                    ? 'bg-[#0D5C63] text-white shadow-sm'
                    : 'border border-slate-200 bg-white text-slate-600 hover:bg-slate-50'
                }`}
              >
                <i className={`bi ${icone}`} aria-hidden="true" />
                {lbl}
              </button>
            ))}
          </div>

          {aba === 'HISTORICO' && (
            <div key="pac-hist" className="animate-tabEnter space-y-4">
              {/* Filtros rápidos padrão portal de saúde */}
              <div className="flex flex-wrap gap-2">
                {(
                  [
                    ['TODOS', 'Todos', 'bi-grid'],
                    ['RECEITA', 'Receitas Médicas', 'bi-prescription2'],
                    ['EXAME', 'Exames e Laudos', 'bi-file-earmark-medical'],
                    ['ATENDIMENTO', 'Consultas', 'bi-clipboard2-pulse'],
                  ] as const
                ).map(([chave, label, icone]) => (
                  <button
                    key={chave}
                    type="button"
                    onClick={() => setFiltroTipo(chave)}
                    className={`tap-feedback inline-flex items-center gap-1.5 rounded-full px-3.5 py-1.5 text-xs font-semibold ${
                      filtroTipo === chave
                        ? 'bg-[#D4EE8B] text-[#08474D] shadow-sm'
                        : 'border border-slate-200 bg-white text-slate-600 hover:bg-slate-50'
                    }`}
                  >
                    <i className={`bi ${icone}`} aria-hidden="true" />
                    {label}
                  </button>
                ))}
              </div>

              {historicoFiltrado.length === 0 ? (
                <div className="rounded-2xl border border-slate-200 bg-white p-10 text-center text-sm text-slate-500">
                  <i className="bi bi-folder2-open mb-2 block text-3xl text-slate-300" aria-hidden="true" />
                  Nenhum registro encontrado para este filtro.
                </div>
              ) : (
                historicoFiltrado.map((r) => (
                  <div key={r.id} className="rounded-2xl border border-slate-200 bg-white p-4 shadow-sm">
                    <div className="flex flex-wrap items-center justify-between gap-2">
                      <div className="flex items-center gap-2">
                        <Badge tone={r.tipo === 'EXAME' ? 'sky' : r.tipo === 'RECEITA' ? 'lime' : 'teal'}>
                          {formatarTipoRegistro(r.tipo)}
                        </Badge>
                        <h3 className="font-bold text-slate-800">{r.titulo}</h3>
                      </div>
                      <span className="text-xs text-slate-400">
                        {formatarDataHora(r.criadoEm)} · Dr(a). {r.responsavel}
                      </span>
                    </div>
                    <p className="mt-2 text-sm text-slate-700">
                      {r.detalhe} {r.unidade ? `(${r.unidade})` : ''}
                    </p>
                    <div className="mt-2.5 flex flex-wrap gap-2">
                      {r.anexoNome && (
                        <button
                          type="button"
                          onClick={() => void handleDownload(r.id, r.anexoNome)}
                          className="inline-flex items-center gap-1.5 rounded-lg bg-[#E6F2F3] px-3 py-1.5 text-xs font-semibold text-[#08474D] hover:bg-[#d2eaec]"
                        >
                          <Download className="h-3.5 w-3.5" /> Baixar {r.anexoNome}
                        </button>
                      )}
                      {r.tipo === 'RECEITA' && (
                        <button
                          type="button"
                          onClick={() => {
                            setPrintTipoInicial('RECEITA');
                            setPrintTituloReceita(r.titulo);
                            setPrintDetalheReceita(r.detalhe);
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
                ))
              )}
            </div>
          )}

          {aba === 'SINAIS' && (
            <div key="pac-sinais" className="animate-tabEnter space-y-4">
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

              <div className="overflow-x-auto rounded-2xl border border-slate-200 bg-white p-4 shadow-sm">
                <table className="w-full text-left text-xs">
                  <thead>
                    <tr className="border-b border-slate-200 text-slate-500">
                      <th className="py-2">Data / Hora</th>
                      <th className="py-2">FC</th>
                      <th className="py-2">SpO₂</th>
                      <th className="py-2">Temp.</th>
                      <th className="py-2">Pressão</th>
                      <th className="py-2">IMC</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100">
                    {sinais.map((s) => (
                      <tr key={s.id}>
                        <td className="py-2">{formatarDataHora(s.medidoEm)}</td>
                        <td className="py-2">{s.frequenciaCardiaca ?? '—'} bpm</td>
                        <td className="py-2">{s.saturacaoO2 ?? '—'}%</td>
                        <td className="py-2">{s.temperaturaC ?? '—'} °C</td>
                        <td className="py-2">
                          {s.pressaoSistolica && s.pressaoDiastolica
                            ? `${s.pressaoSistolica}/${s.pressaoDiastolica} mmHg`
                            : '—'}
                        </td>
                        <td className="py-2 font-semibold">{s.imc ?? '—'}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>
          )}

          {aba === 'AGENDA' && (
            <div key="pac-agenda" className="animate-tabEnter grid grid-cols-1 gap-6 lg:grid-cols-12">
              <form
                onSubmit={handleAgendar}
                className="lg:col-span-5 space-y-3 rounded-2xl border border-slate-200 bg-white p-5 shadow-sm"
              >
                <h3 className="flex items-center gap-2 text-base font-bold text-[#08474D]">
                  <CalendarPlus className="h-4 w-4" />
                  Agendar Consulta ou Exame
                </h3>
                <div>
                  <label className="mb-1 block text-xs font-medium text-slate-700">Tipo *</label>
                  <select
                    value={agTipo}
                    onChange={(e) => setAgTipo(e.target.value as TipoAgendamento)}
                    className="w-full rounded-xl border border-slate-300 bg-white px-3 py-2 text-sm"
                  >
                    <option value="CONSULTA">Consulta Médica</option>
                    <option value="EXAME">Exame</option>
                  </select>
                </div>
                <div>
                  <label className="mb-1 block text-xs font-medium text-slate-700">Médico / Especialidade</label>
                  <select
                    value={agMedico}
                    onChange={(e) => setAgMedico(e.target.value)}
                    className="w-full rounded-xl border border-slate-300 bg-white px-3 py-2 text-sm"
                  >
                    <option value="">Escolher automaticamente</option>
                    {medicos.map((m) => (
                      <option key={m.login} value={m.login}>
                        {m.nomeExibicao} ({m.especialidade || 'Clínica Geral'})
                      </option>
                    ))}
                  </select>
                </div>
                <div>
                  <label className="mb-1 block text-xs font-medium text-slate-700">Motivo / Nome do exame *</label>
                  <input
                    required
                    value={agDesc}
                    onChange={(e) => setAgDesc(e.target.value)}
                    placeholder="Ex: Consulta Cardiologia / Check-up"
                    className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
                  />
                </div>
                <div>
                  <label className="mb-1 block text-xs font-medium text-slate-700">Data e Hora desejadas *</label>
                  <input
                    type="datetime-local"
                    required
                    value={agDataHora}
                    onChange={(e) => setAgDataHora(e.target.value)}
                    className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
                  />
                </div>
                <Button type="submit" className="w-full">Confirmar Agendamento</Button>
              </form>

              <div className="lg:col-span-7 space-y-3">
                <div className="flex flex-wrap gap-2">
                  {(
                    [
                      ['TODOS', `Todos (${agenda.length})`],
                      ['AGENDADO', 'Ativos'],
                      ['CONCLUIDO', 'Concluídos'],
                      ['CANCELADO', 'Cancelados'],
                    ] as const
                  ).map(([chave, label]) => (
                    <button
                      key={chave}
                      type="button"
                      onClick={() => setFiltroAgenda(chave)}
                      className={`tap-feedback rounded-full px-3.5 py-1.5 text-xs font-semibold ${
                        filtroAgenda === chave
                          ? 'bg-[#D4EE8B] text-[#08474D] shadow-sm'
                          : 'border border-slate-200 bg-white text-slate-600 hover:bg-slate-50'
                      }`}
                    >
                      {label}
                    </button>
                  ))}
                </div>

                {agendaFiltrada.length === 0 ? (
                  <div className="rounded-2xl border border-slate-200 bg-white p-8 text-center text-xs text-slate-500">
                    Nenhum agendamento encontrado nesta categoria.
                  </div>
                ) : (
                  agendaFiltrada.map((a) => (
                    <div key={a.id} className="rounded-2xl border border-slate-200 bg-white p-4 shadow-sm">
                      <div className="flex flex-wrap items-center justify-between gap-3">
                        <div>
                          <div className="flex items-center gap-2">
                            <Badge tone={a.tipo === 'CONSULTA' ? 'teal' : 'sky'}>{formatarTipoAgendamento(a.tipo)}</Badge>
                            <span className="font-bold text-slate-800">{a.descricao}</span>
                          </div>
                          <p className="mt-1 text-xs text-slate-500">
                            {formatarDataHora(a.dataHora)}
                            {a.medicoNome ? ` · ${a.medicoNome}` : ''}
                            {a.especialidade ? ` (${a.especialidade})` : ''}
                          </p>
                        </div>
                        <div className="flex items-center gap-2">
                          <Badge tone={a.status === 'AGENDADO' ? 'amber' : a.status === 'CONCLUIDO' ? 'emerald' : 'red'}>
                            {formatarStatusAgendamento(a.status)}
                          </Badge>
                          {a.status === 'AGENDADO' && (
                            <Button
                              size="sm"
                              variant="ghost"
                              onClick={() => void api.cancelarAgendamento(a.id).then(carregarTudo)}
                            >
                              Cancelar
                            </Button>
                          )}
                        </div>
                      </div>
                      {a.status === 'AGENDADO' && a.tipo === 'EXAME' && (
                        <p className="mt-2 rounded-lg bg-sky-50 px-3 py-1.5 text-[11px] text-sky-800">
                          <i className="bi bi-info-circle mr-1" aria-hidden="true" />
                          Lembrete de preparo: leve documento com foto e confirme orientações de jejum antes do horário.
                        </p>
                      )}
                    </div>
                  ))
                )}
              </div>
            </div>
          )}

          {paciente && (
            <PrintableDocumentModal
              open={printOpen}
              onClose={() => setPrintOpen(false)}
              tipoInicial={printTipoInicial}
              profissional={user}
              paciente={paciente}
              registros={historico}
              sinais={sinais}
              tituloReceitaInicial={printTituloReceita}
              detalheReceitaInicial={printDetalheReceita}
            />
          )}
        </>
      )}
    </AppShell>
  );
};
