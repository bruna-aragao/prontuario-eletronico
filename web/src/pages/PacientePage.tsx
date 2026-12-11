import React, { useCallback, useEffect, useState } from 'react';
import { CalendarPlus, Download, Printer, ShieldAlert } from 'lucide-react';
import { api, ApiError } from '../services/api';
import { useAuth } from '../contexts/AuthContext';
import type {
  AgendamentoResponse,
  PacienteResponse,
  RegistroResponse,
  SinalHistoricoResponse,
  TipoAgendamento,
} from '../types';
import { AppShell } from '../components/templates/AppShell';
import { Badge } from '../components/atoms/Badge';
import { Button } from '../components/atoms/Button';
import { SparklineChart } from '../components/molecules/SparklineChart';
import { PrintableDocumentModal } from '../components/organisms/PrintableDocumentModal';
import { calcularIdade, formatarData, formatarDataHora } from '../utils/formatters';

/**
 * Portal do Paciente (+saúde).
 * Exibe consultas, receitas e exames (sem notas restritas da equipe), gráficos de sinais vitais
 * e permite solicitar ou cancelar agendamentos com médicos ativos.
 */
export const PacientePage: React.FC = () => {
  const { user, medicos } = useAuth();
  const [aba, setAba] = useState<'HISTORICO' | 'SINAIS' | 'AGENDA'>('HISTORICO');

  const [paciente, setPaciente] = useState<PacienteResponse | null>(null);
  const [historico, setHistorico] = useState<RegistroResponse[]>([]);
  const [sinais, setSinais] = useState<SinalHistoricoResponse[]>([]);
  const [agenda, setAgenda] = useState<AgendamentoResponse[]>([]);

  const [agTipo, setAgTipo] = useState<TipoAgendamento>('CONSULTA');
  const [agMedico, setAgMedico] = useState('');
  const [agDesc, setAgDesc] = useState('');
  const [agDataHora, setAgDataHora] = useState('');

  const [erro, setErro] = useState<string | null>(null);
  const [sucesso, setSucesso] = useState<string | null>(null);
  const [printOpen, setPrintOpen] = useState(false);

  const carregarTudo = useCallback(async () => {
    if (!user?.pacienteId) return;
    const [pac, hist, sin, ags] = await Promise.all([
      api.buscarPaciente(user.pacienteId),
      api.historicoPaciente(user.pacienteId),
      api.sinaisPaciente(user.pacienteId),
      api.listarAgendamentos(),
    ]);
    setPaciente(pac);
    setHistorico(hist);
    setSinais(sin);
    setAgenda(ags);
  }, [user?.pacienteId]);

  useEffect(() => {
    void carregarTudo();
  }, [carregarTudo]);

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

  if (!user) return null;

  return (
    <AppShell>
      {/* Card resumo do paciente */}
      <div className="mb-6 rounded-xl border border-slate-200 bg-white p-6 shadow-sm">
        <div className="flex flex-wrap items-start justify-between gap-4">
          <div>
            <h1 className="text-2xl font-bold text-[#08474D]">
              Olá, {paciente?.nomeSocial || paciente?.nome || user.nomeExibicao || user.login}
            </h1>
            <p className="mt-1 text-xs text-slate-500">
              Prontuário #{user.pacienteId ?? '—'} · Nasc.: {formatarData(paciente?.dataNascimento)} (
              {calcularIdade(paciente?.dataNascimento) ?? '—'} anos) · CNS: {paciente?.cns || 'Não inf.'}
            </p>
          </div>
          <Button variant="lime" size="sm" onClick={() => setPrintOpen(true)} disabled={!paciente}>
            <Printer className="h-4 w-4" />
            Imprimir Meu Resumo Clínico
          </Button>
        </div>

        <div className="mt-4 grid grid-cols-1 gap-3 sm:grid-cols-3">
          <div className="rounded-xl bg-slate-50 p-3 text-xs">
            <span className="font-semibold text-slate-500">Tipo Sanguíneo:</span>{' '}
            <strong className="text-[#08474D]">{paciente?.tipoSanguineo || 'Não informado'}</strong>
          </div>
          <div className="rounded-xl bg-red-50/70 p-3 text-xs text-red-800">
            <span className="inline-flex items-center gap-1 font-semibold">
              <ShieldAlert className="h-3.5 w-3.5" /> Alergias:
            </span>{' '}
            {paciente?.alergias || 'Nenhuma informada'}
          </div>
          <div className="rounded-xl bg-slate-50 p-3 text-xs">
            <span className="font-semibold text-slate-500">Comorbidades:</span>{' '}
            {paciente?.comorbidades || 'Nenhuma registrada'}
          </div>
        </div>
      </div>

      {erro && <div className="animate-popIn mb-4 rounded-xl bg-red-50 p-3 text-xs font-medium text-red-700">{erro}</div>}
      {sucesso && <div className="animate-popIn mb-4 rounded-xl bg-emerald-50 p-3 text-xs font-medium text-emerald-700">{sucesso}</div>}

      <div className="mb-5 flex flex-wrap gap-2">
        {(
          [
            ['HISTORICO', `Receitas, Exames & Consultas (${historico.length})`],
            ['SINAIS', `Meus Sinais Vitais & IMC (${sinais.length})`],
            ['AGENDA', `Meus Agendamentos (${agenda.length})`],
          ] as const
        ).map(([k, lbl]) => (
          <button
            key={k}
            type="button"
            onClick={() => setAba(k)}
            className={`tap-feedback rounded-xl px-4 py-2 text-xs font-bold ${
              aba === k ? 'bg-[#0D5C63] text-white shadow-sm' : 'border border-slate-200 bg-white text-slate-600 hover:bg-slate-50'
            }`}
          >
            {lbl}
          </button>
        ))}
      </div>

      {aba === 'HISTORICO' && (
        <div key="pac-hist" className="animate-tabEnter space-y-3">
          {historico.length === 0 ? (
            <div className="rounded-2xl border border-slate-200 bg-white p-10 text-center text-sm text-slate-500">
              Ainda não há registros clínicos liberados no seu portal.
            </div>
          ) : (
            historico.map((r) => (
              <div key={r.id} className="rounded-2xl border border-slate-200 bg-white p-4 shadow-sm">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <div className="flex items-center gap-2">
                    <Badge tone={r.tipo === 'EXAME' ? 'sky' : r.tipo === 'RECEITA' ? 'lime' : 'teal'}>
                      {r.tipo}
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
                {r.anexoNome && (
                  <button
                    type="button"
                    onClick={() => void handleDownload(r.id, r.anexoNome)}
                    className="mt-2 inline-flex items-center gap-1.5 rounded-lg bg-[#E6F2F3] px-3 py-1.5 text-xs font-semibold text-[#08474D]"
                  >
                    <Download className="h-3.5 w-3.5" /> Baixar {r.anexoNome}
                  </button>
                )}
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
            {agenda.map((a) => (
              <div key={a.id} className="flex flex-wrap items-center justify-between gap-3 rounded-2xl border border-slate-200 bg-white p-4 shadow-sm">
                <div>
                  <div className="flex items-center gap-2">
                    <Badge tone={a.tipo === 'CONSULTA' ? 'teal' : 'sky'}>{a.tipo}</Badge>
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
                    {a.status}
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
            ))}
          </div>
        </div>
      )}

      {paciente && (
        <PrintableDocumentModal
          open={printOpen}
          onClose={() => setPrintOpen(false)}
          tipoInicial="RELATORIO_CLINICO"
          profissional={user}
          paciente={paciente}
          registros={historico}
          sinais={sinais}
        />
      )}
    </AppShell>
  );
};
