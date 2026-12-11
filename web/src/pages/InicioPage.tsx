import React, { useCallback, useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { api, ApiError } from '../services/api';
import { useAuth } from '../contexts/AuthContext';
import type { DashboardResumoResponse, PrioridadeManchester } from '../types';
import { AppShell } from '../components/templates/AppShell';
import { Badge, ManchesterBadge } from '../components/atoms/Badge';
import { Button } from '../components/atoms/Button';
import { HeartbeatLoader } from '../components/molecules/HeartbeatLoader';
import {
  formatarDataHora,
  formatarPerfil,
  formatarRegraAlerta,
  formatarSeveridade,
  formatarStatusAgendamento,
  formatarStatusTriagem,
  formatarTempoEspera,
  formatarTipoAgendamento,
  MANCHESTER_META,
} from '../utils/formatters';

const COR_BARRA_MANCHESTER: Record<PrioridadeManchester, string> = {
  VERMELHO: 'bg-red-600',
  LARANJA: 'bg-orange-500',
  AMARELO: 'bg-amber-400',
  VERDE: 'bg-emerald-600',
  AZUL: 'bg-sky-600',
};

/**
 * Tela Inicial (+saúde) para Recepção, Médicos e Administração.
 * Reúne em um único painel as métricas do dia, consultas agendadas de hoje e dos próximos 7 dias,
 * gráficos operacionais, sala de espera com tempo de espera, alertas clínicos e aniversariantes.
 */
export const InicioPage: React.FC = () => {
  const { user } = useAuth();
  const navigate = useNavigate();

  const [resumo, setResumo] = useState<DashboardResumoResponse | null>(null);
  const [abaAgenda, setAbaAgenda] = useState<'HOJE' | 'SEMANA'>('HOJE');
  const [carregando, setCarregando] = useState(true);
  const [erro, setErro] = useState<string | null>(null);

  const carregarResumo = useCallback(async () => {
    try {
      const data = await api.dashboardResumo();
      setResumo(data);
      setErro(null);
    } catch (err) {
      setErro(err instanceof ApiError ? err.message : 'Não foi possível carregar o painel inicial.');
    } finally {
      setCarregando(false);
    }
  }, []);

  useEffect(() => {
    void carregarResumo();
  }, [carregarResumo]);

  if (!user) return null;

  const isMedico = user.perfil === 'MEDICO';
  const isRecepcaoOuAdmin = user.perfil === 'RECEPCAO' || user.perfil === 'ADMIN';
  const dataHojeFormatada = new Date().toLocaleDateString('pt-BR', {
    weekday: 'long',
    day: '2-digit',
    month: 'long',
    year: 'numeric',
  });

  const listaAgenda = resumo
    ? abaAgenda === 'HOJE'
      ? resumo.consultasDoDia
      : resumo.proximosSeteDias
    : [];

  const maxSemana = resumo
    ? Math.max(1, ...resumo.agendaSemanal.map((d) => d.total))
    : 1;

  const totalManchester = resumo
    ? Object.values(resumo.manchesterPorPrioridade).reduce((acc, v) => acc + v, 0)
    : 0;

  return (
    <AppShell>
      {/* Cabeçalho operacional direto com atalhos por perfil */}
      <div className="mb-6 flex flex-wrap items-end justify-between gap-4 border-b border-slate-200 pb-4">
        <div>
          <h1 className="text-xl font-semibold tracking-tight text-slate-900 sm:text-2xl">
            {isMedico ? 'Painel Clínico' : 'Resumo do Dia'}
          </h1>
          <p className="mt-1 text-xs text-slate-500 capitalize">
            {user.nomeExibicao || user.login} · {user.especialidade || formatarPerfil(user.perfil)} ·{' '}
            {dataHojeFormatada}
          </p>
        </div>

        <div className="flex flex-wrap gap-2">
          {isRecepcaoOuAdmin && (
            <>
              <Button size="sm" variant="primary" onClick={() => navigate('/recepcao?acao=novo-paciente')}>
                <i className="bi bi-person-plus" aria-hidden="true" />
                Novo Paciente
              </Button>
              <Button size="sm" variant="secondary" onClick={() => navigate('/recepcao?aba=TRIAGEM')}>
                <i className="bi bi-clipboard2-pulse" aria-hidden="true" />
                Nova Pré-Triagem
              </Button>
              <Button size="sm" variant="secondary" onClick={() => navigate('/recepcao?aba=AGENDA')}>
                <i className="bi bi-calendar-plus" aria-hidden="true" />
                Agendar Consulta
              </Button>
            </>
          )}
          {isMedico && (
            <Button size="sm" variant="primary" onClick={() => navigate('/medico')}>
              <i className="bi bi-heart-pulse" aria-hidden="true" />
              Abrir Consultório
            </Button>
          )}
          <Link to="/painel-chamada">
            <Button size="sm" variant="secondary">
              <i className="bi bi-display" aria-hidden="true" />
              Painel de Chamada
            </Button>
          </Link>
        </div>
      </div>

      {erro && (
        <div className="animate-popIn mb-4 rounded-md border border-red-200 bg-red-50 p-3 text-xs font-medium text-red-700">
          {erro}
        </div>
      )}

      {carregando || !resumo ? (
        <HeartbeatLoader label="Carregando..." sublabel="Consolidando agenda e métricas do dia" />
      ) : (
        <div className="space-y-6">
          {/* Painel Horizontal Unificado de Indicadores */}
          <div className="grid grid-cols-2 divide-y divide-slate-200 overflow-hidden rounded-lg border border-slate-200 bg-white sm:grid-cols-3 sm:divide-x sm:divide-y-0 lg:grid-cols-6">
            {[
              {
                label: 'Consultas Hoje',
                valor: resumo.consultasHoje,
                corValor: 'text-slate-900',
              },
              {
                label: 'Na Fila Agora',
                valor: resumo.pacientesNaFila,
                corValor: resumo.pacientesNaFila > 0 ? 'text-amber-700' : 'text-slate-900',
              },
              {
                label: 'Concluídas Hoje',
                valor: resumo.concluidasHoje,
                corValor: 'text-emerald-700',
              },
              {
                label: 'Cancelamentos',
                valor: resumo.canceladasTotal,
                corValor: 'text-slate-900',
              },
              {
                label: isMedico || user.perfil === 'ADMIN' ? 'Alertas Clínicos' : 'Próx. 7 Dias',
                valor: isMedico || user.perfil === 'ADMIN' ? resumo.alertasAtivos : resumo.proximosSeteDias.length,
                corValor:
                  (isMedico || user.perfil === 'ADMIN') && resumo.alertasAtivos > 0
                    ? 'text-red-700'
                    : 'text-slate-900',
              },
              {
                label: 'Pacientes Cadastrados',
                valor: resumo.totalPacientes,
                corValor: 'text-slate-900',
              },
            ].map((kpi) => (
              <div key={kpi.label} className="px-4 py-3.5">
                <p className="text-[11px] font-medium uppercase tracking-wider text-slate-500">{kpi.label}</p>
                <p className={`clinical-num mt-1 font-mono text-2xl font-semibold ${kpi.corValor}`}>
                  {kpi.valor}
                </p>
              </div>
            ))}
          </div>

          <div className="grid grid-cols-1 gap-6 lg:grid-cols-12">
            {/* Coluna Principal: Consultas do Dia + Gráficos */}
            <div className="lg:col-span-8 space-y-6">
              {/* Agenda do Dia / Próximos 7 dias */}
              <div className="rounded-lg border border-slate-200 bg-white p-5">
                <div className="mb-4 flex flex-wrap items-center justify-between gap-3 border-b border-slate-100 pb-3">
                  <div>
                    <h2 className="text-sm font-semibold text-slate-900">Agenda e Consultas</h2>
                    <p className="text-xs text-slate-500">
                      {abaAgenda === 'HOJE'
                        ? 'Atendimentos previstos para a data de hoje'
                        : 'Atendimentos ativos nos próximos 7 dias'}
                    </p>
                  </div>

                  <div className="flex gap-1 rounded-md border border-slate-200 bg-slate-50 p-0.5" role="tablist">
                    <button
                      type="button"
                      role="tab"
                      aria-selected={abaAgenda === 'HOJE'}
                      onClick={() => setAbaAgenda('HOJE')}
                      className={`rounded px-3 py-1 text-xs font-medium ${
                        abaAgenda === 'HOJE'
                          ? 'bg-white font-semibold text-[#0D5C63] shadow-sm'
                          : 'text-slate-600 hover:text-slate-900'
                      }`}
                    >
                      Hoje ({resumo.consultasDoDia.length})
                    </button>
                    <button
                      type="button"
                      role="tab"
                      aria-selected={abaAgenda === 'SEMANA'}
                      onClick={() => setAbaAgenda('SEMANA')}
                      className={`rounded px-3 py-1 text-xs font-medium ${
                        abaAgenda === 'SEMANA'
                          ? 'bg-white font-semibold text-[#0D5C63] shadow-sm'
                          : 'text-slate-600 hover:text-slate-900'
                      }`}
                    >
                      Próximos 7 dias ({resumo.proximosSeteDias.length})
                    </button>
                  </div>
                </div>

                {listaAgenda.length === 0 ? (
                  <div className="rounded-md border border-dashed border-slate-200 bg-slate-50/70 py-10 text-center text-xs text-slate-500">
                    Nenhuma consulta ou exame registrado para este período.
                  </div>
                ) : (
                  <div className="divide-y divide-slate-100">
                    {listaAgenda.map((item) => (
                      <div
                        key={item.id}
                        className="flex flex-wrap items-center justify-between gap-3 py-3 first:pt-0 last:pb-0"
                      >
                        <div className="flex items-start gap-3">
                          <div className="clinical-num rounded-md border border-slate-200 bg-slate-50 px-2.5 py-1.5 text-center text-slate-800">
                            <p className="font-mono text-xs font-semibold">
                              {new Date(item.dataHora).toLocaleTimeString('pt-BR', {
                                hour: '2-digit',
                                minute: '2-digit',
                              })}
                            </p>
                            <p className="font-mono text-[10px] text-slate-500">
                              {new Date(item.dataHora).toLocaleDateString('pt-BR', {
                                day: '2-digit',
                                month: '2-digit',
                              })}
                            </p>
                          </div>
                          <div>
                            <div className="flex flex-wrap items-center gap-2">
                              <span className="text-sm font-semibold text-slate-900">{item.pacienteNome}</span>
                              <Badge tone={item.tipo === 'CONSULTA' ? 'teal' : 'sky'}>
                                {formatarTipoAgendamento(item.tipo)}
                              </Badge>
                            </div>
                            <p className="mt-0.5 text-xs text-slate-600">
                              {item.descricao}
                              {item.medicoNome ? ` · ${item.medicoNome}` : ''}
                              {item.especialidade ? ` (${item.especialidade})` : ''}
                            </p>
                          </div>
                        </div>

                        <div className="flex items-center gap-2">
                          <Badge
                            tone={
                              item.status === 'AGENDADO'
                                ? 'amber'
                                : item.status === 'CONCLUIDO'
                                  ? 'emerald'
                                  : 'red'
                            }
                          >
                            {formatarStatusAgendamento(item.status)}
                          </Badge>
                          {isMedico || user.perfil === 'ADMIN' ? (
                            <Button
                              size="sm"
                              variant="secondary"
                              onClick={() => navigate(`/medico?pacienteId=${item.pacienteId}`)}
                            >
                              Prontuário
                            </Button>
                          ) : (
                            item.status === 'AGENDADO' && (
                              <Button
                                size="sm"
                                variant="primary"
                                onClick={() => navigate(`/recepcao?checkinPacienteId=${item.pacienteId}`)}
                              >
                                Check-in
                              </Button>
                            )
                          )}
                        </div>
                      </div>
                    ))}
                  </div>
                )}
              </div>

              {/* Gráficos Operacionais */}
              <div className="grid grid-cols-1 gap-5 md:grid-cols-2">
                {/* Gráfico 1: Agenda Semanal */}
                <div className="rounded-lg border border-slate-200 bg-white p-5">
                  <h3 className="mb-1 text-sm font-semibold text-slate-900">Volume da Semana (7 dias)</h3>
                  <p className="mb-4 text-[11px] text-slate-500">Consultas e exames previstos por dia</p>

                  <div className="flex h-36 items-end justify-between gap-2 pt-2">
                    {resumo.agendaSemanal.map((d) => {
                      const alturaPct = Math.max(8, Math.round((d.total / maxSemana) * 100));
                      return (
                        <div key={d.dataIso} className="flex flex-1 flex-col items-center gap-1.5">
                          <span className="clinical-num font-mono text-[11px] font-semibold text-slate-700">
                            {d.total}
                          </span>
                          <div className="flex h-24 w-full items-end justify-center rounded bg-slate-100 p-1">
                            <div
                              className="w-full rounded-sm bg-[#0D5C63] transition-all duration-300"
                              style={{ height: `${d.total === 0 ? 4 : alturaPct}%` }}
                              title={`${d.rotuloDia}: ${d.total} agendado(s), ${d.concluidas} concluído(s)`}
                            />
                          </div>
                          <span className="text-[10px] font-medium text-slate-500">{d.rotuloDia}</span>
                        </div>
                      );
                    })}
                  </div>
                </div>

                {/* Gráfico 2: Fila por Classificação de Risco */}
                <div className="rounded-lg border border-slate-200 bg-white p-5">
                  <h3 className="mb-1 text-sm font-semibold text-slate-900">Fila por Risco (Manchester)</h3>
                  <p className="mb-4 text-[11px] text-slate-500">
                    {totalManchester} paciente(s) em atendimento ou espera
                  </p>

                  <div className="space-y-2.5">
                    {(Object.keys(MANCHESTER_META) as PrioridadeManchester[]).map((prio) => {
                      const qtd = resumo.manchesterPorPrioridade[prio] ?? 0;
                      const pct = totalManchester > 0 ? Math.round((qtd / totalManchester) * 100) : 0;
                      return (
                        <div key={prio} className="space-y-1">
                          <div className="flex items-center justify-between text-[11px]">
                            <span className="font-medium text-slate-700">{MANCHESTER_META[prio].nome}</span>
                            <span className="clinical-num font-mono font-semibold text-slate-600">{qtd}</span>
                          </div>
                          <div className="h-1.5 w-full overflow-hidden rounded-sm bg-slate-100">
                            <div
                              className={`h-full rounded-sm transition-all duration-300 ${COR_BARRA_MANCHESTER[prio]}`}
                              style={{ width: `${pct}%` }}
                            />
                          </div>
                        </div>
                      );
                    })}
                  </div>
                </div>
              </div>
            </div>

            {/* Coluna Lateral: Sala de Espera + Alertas / Aniversariantes */}
            <div className="lg:col-span-4 space-y-6">
              {/* Sala de Espera ao Vivo */}
              <div className="rounded-lg border border-slate-200 bg-white p-5">
                <div className="mb-3 flex items-center justify-between border-b border-slate-100 pb-2.5">
                  <h3 className="text-sm font-semibold text-slate-900">
                    Sala de Espera ({resumo.filaEspera.length})
                  </h3>
                  <Link
                    to={isMedico ? '/medico' : '/recepcao?aba=TRIAGEM'}
                    className="text-xs font-medium text-[#0D5C63] hover:underline"
                  >
                    Gerenciar →
                  </Link>
                </div>

                {resumo.filaEspera.length === 0 ? (
                  <p className="py-6 text-center text-xs text-slate-400">
                    Nenhum paciente aguardando na sala de espera.
                  </p>
                ) : (
                  <div className="space-y-2.5">
                    {resumo.filaEspera.slice(0, 5).map((t) => (
                      <div
                        key={t.id}
                        className={`rounded-md border border-slate-200 p-3 text-xs ${
                          MANCHESTER_META[t.prioridade].borderClass
                        }`}
                      >
                        <div className="flex items-center justify-between gap-2">
                          <span className="font-semibold text-slate-900">{t.nomeSocial || t.pacienteNome}</span>
                          <ManchesterBadge prioridade={t.prioridade} />
                        </div>
                        <p className="mt-1 text-slate-600 line-clamp-1">{t.sintomas}</p>
                        <div className="mt-1.5 flex items-center justify-between text-[11px] text-slate-500">
                          <span>{formatarStatusTriagem(t.status)}</span>
                          <span className="clinical-num font-mono font-medium text-slate-700">
                            {formatarTempoEspera(t.criadoEm)}
                          </span>
                        </div>
                      </div>
                    ))}
                  </div>
                )}
              </div>

              {/* Alertas Clínicos Recentes (Médico e Admin) */}
              {(isMedico || user.perfil === 'ADMIN') && (
                <div className="rounded-lg border border-slate-200 bg-white p-5">
                  <h3 className="mb-3 border-b border-slate-100 pb-2.5 text-sm font-semibold text-slate-900">
                    Alertas Clínicos Recentes
                  </h3>
                  {resumo.alertasRecentes.length === 0 ? (
                    <p className="py-4 text-center text-xs text-slate-400">Nenhum alerta clínico pendente.</p>
                  ) : (
                    <div className="space-y-2.5">
                      {resumo.alertasRecentes.slice(0, 4).map((a) => (
                        <button
                          key={a.id}
                          type="button"
                          onClick={() => navigate(`/medico?pacienteId=${a.pacienteId}`)}
                          className="w-full rounded-md border border-red-200/80 bg-red-50/40 p-3 text-left hover:bg-red-50"
                        >
                          <div className="flex items-center justify-between gap-2">
                            <span className="text-xs font-semibold text-slate-900">{a.pacienteNome}</span>
                            <Badge tone={a.severidade === 'CRITICA' || a.severidade === 'ALTA' ? 'red' : 'amber'}>
                              {formatarSeveridade(a.severidade)}
                            </Badge>
                          </div>
                          <p className="mt-1 text-[11px] font-medium text-red-700">
                            {formatarRegraAlerta(a.regra)}
                          </p>
                          <p className="mt-0.5 text-[11px] text-slate-600 line-clamp-2">{a.justificativa}</p>
                        </button>
                      ))}
                    </div>
                  )}
                </div>
              )}

              {/* Aniversariantes do Mês (Recepção e Admin) */}
              {isRecepcaoOuAdmin && (
                <div className="rounded-lg border border-slate-200 bg-white p-5">
                  <h3 className="mb-3 border-b border-slate-100 pb-2.5 text-sm font-semibold text-slate-900">
                    Aniversariantes do Mês
                  </h3>
                  {resumo.aniversariantesMes.length === 0 ? (
                    <p className="py-4 text-center text-xs text-slate-400">
                      Nenhum paciente faz aniversário neste mês.
                    </p>
                  ) : (
                    <ul className="divide-y divide-slate-100 text-xs">
                      {resumo.aniversariantesMes.map((aniv) => (
                        <li key={aniv.id} className="flex items-center justify-between py-2 first:pt-0 last:pb-0">
                          <span className="font-medium text-slate-800">{aniv.nome}</span>
                          <span className="clinical-num rounded bg-slate-100 px-2 py-0.5 font-mono text-[11px] font-medium text-slate-700">
                            Dia {String(aniv.dia).padStart(2, '0')} · {aniv.idade} anos
                          </span>
                        </li>
                      ))}
                    </ul>
                  )}
                </div>
              )}
            </div>
          </div>

          <div className="flex justify-end text-[11px] text-slate-400">
            <span className="clinical-num">Atualizado em {formatarDataHora(new Date().toISOString())}</span>
          </div>
        </div>
      )}
    </AppShell>
  );
};
