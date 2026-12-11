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
      {/* Cabeçalho com saudação e atalhos de 1 clique por perfil */}
      <div className="mb-6 flex flex-wrap items-center justify-between gap-4">
        <div>
          <p className="text-xs font-semibold uppercase tracking-wider text-[#0D5C63]">
            <i className="bi bi-calendar3 mr-1.5" aria-hidden="true" />
            {dataHojeFormatada}
          </p>
          <h1 className="mt-1 text-2xl font-bold text-[#08474D]">
            Olá, {user.nomeExibicao || user.login}
          </h1>
          <p className="text-sm text-slate-500">
            Visão geral do dia · {user.especialidade || formatarPerfil(user.perfil)}
          </p>
        </div>

        <div className="flex flex-wrap gap-2">
          {isRecepcaoOuAdmin && (
            <>
              <Button size="sm" variant="lime" onClick={() => navigate('/recepcao?acao=novo-paciente')}>
                <i className="bi bi-person-plus-fill" aria-hidden="true" />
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
            <Button size="sm" variant="lime" onClick={() => navigate('/medico')}>
              <i className="bi bi-heart-pulse-fill" aria-hidden="true" />
              Abrir Consultório
            </Button>
          )}
          <Link to="/painel-chamada">
            <Button size="sm" variant="primary">
              <i className="bi bi-megaphone-fill" aria-hidden="true" />
              Painel de Chamada
            </Button>
          </Link>
        </div>
      </div>

      {erro && (
        <div className="animate-popIn mb-4 rounded-xl border border-red-200 bg-red-50 p-3 text-xs font-medium text-red-700">
          {erro}
        </div>
      )}

      {carregando || !resumo ? (
        <HeartbeatLoader label="Carregando..." sublabel="Consolidando agenda e métricas do dia" />
      ) : (
        <div className="space-y-6">
          {/* Faixa de Métricas do Dia */}
          <div className="grid grid-cols-2 gap-3 sm:grid-cols-3 lg:grid-cols-6">
            {[
              {
                label: 'Consultas Hoje',
                valor: resumo.consultasHoje,
                icone: 'bi-calendar2-event-fill',
                cor: 'border-l-[#0D5C63]',
              },
              {
                label: 'Na Fila Agora',
                valor: resumo.pacientesNaFila,
                icone: 'bi-people-fill',
                cor: 'border-l-amber-500',
              },
              {
                label: 'Concluídas Hoje',
                valor: resumo.concluidasHoje,
                icone: 'bi-check-circle-fill',
                cor: 'border-l-emerald-600',
              },
              {
                label: 'Cancelamentos',
                valor: resumo.canceladasTotal,
                icone: 'bi-x-circle-fill',
                cor: 'border-l-rose-500',
              },
              {
                label: isMedico || user.perfil === 'ADMIN' ? 'Alertas Clínicos' : 'Próx. 7 Dias',
                valor: isMedico || user.perfil === 'ADMIN' ? resumo.alertasAtivos : resumo.proximosSeteDias.length,
                icone: isMedico || user.perfil === 'ADMIN' ? 'bi-exclamation-triangle-fill' : 'bi-calendar-week',
                cor: 'border-l-red-500',
              },
              {
                label: 'Pacientes Cadastrados',
                valor: resumo.totalPacientes,
                icone: 'bi-person-vcard-fill',
                cor: 'border-l-sky-600',
              },
            ].map((kpi) => (
              <div
                key={kpi.label}
                className={`rounded-xl border border-slate-200 border-l-4 ${kpi.cor} bg-white p-4 shadow-sm`}
              >
                <div className="flex items-center justify-between text-slate-500">
                  <span className="text-[11px] font-semibold uppercase">{kpi.label}</span>
                  <i className={`bi ${kpi.icone} text-sm text-[#0D5C63]`} aria-hidden="true" />
                </div>
                <p className="mt-1.5 text-2xl font-extrabold text-[#08474D]">{kpi.valor}</p>
              </div>
            ))}
          </div>

          <div className="grid grid-cols-1 gap-6 lg:grid-cols-12">
            {/* Coluna Principal: Consultas do Dia + Gráficos */}
            <div className="lg:col-span-8 space-y-6">
              {/* Agenda do Dia / Próximos 7 dias */}
              <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
                <div className="mb-4 flex flex-wrap items-center justify-between gap-3">
                  <div>
                    <h2 className="flex items-center gap-2 text-base font-bold text-[#08474D]">
                      <i className="bi bi-calendar2-check text-[#0D5C63]" aria-hidden="true" />
                      Agenda e Consultas
                    </h2>
                    <p className="text-xs text-slate-500">
                      {abaAgenda === 'HOJE'
                        ? 'Atendimentos previstos para a data de hoje'
                        : 'Atendimentos ativos nos próximos 7 dias'}
                    </p>
                  </div>

                  <div className="flex gap-1.5 rounded-xl bg-slate-100 p-1" role="tablist">
                    <button
                      type="button"
                      role="tab"
                      aria-selected={abaAgenda === 'HOJE'}
                      onClick={() => setAbaAgenda('HOJE')}
                      className={`rounded-lg px-3 py-1.5 text-xs font-bold ${
                        abaAgenda === 'HOJE'
                          ? 'bg-[#0D5C63] text-white shadow-sm'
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
                      className={`rounded-lg px-3 py-1.5 text-xs font-bold ${
                        abaAgenda === 'SEMANA'
                          ? 'bg-[#0D5C63] text-white shadow-sm'
                          : 'text-slate-600 hover:text-slate-900'
                      }`}
                    >
                      Próximos 7 dias ({resumo.proximosSeteDias.length})
                    </button>
                  </div>
                </div>

                {listaAgenda.length === 0 ? (
                  <div className="rounded-xl border border-dashed border-slate-200 bg-slate-50 py-10 text-center text-xs text-slate-500">
                    <i className="bi bi-calendar-x mb-2 block text-2xl text-slate-300" aria-hidden="true" />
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
                          <div className="rounded-xl bg-[#E6F2F3] px-2.5 py-1.5 text-center text-[#08474D]">
                            <p className="font-mono text-xs font-bold">
                              {new Date(item.dataHora).toLocaleTimeString('pt-BR', {
                                hour: '2-digit',
                                minute: '2-digit',
                              })}
                            </p>
                            <p className="text-[10px] text-slate-500">
                              {new Date(item.dataHora).toLocaleDateString('pt-BR', {
                                day: '2-digit',
                                month: '2-digit',
                              })}
                            </p>
                          </div>
                          <div>
                            <div className="flex flex-wrap items-center gap-2">
                              <span className="text-sm font-bold text-slate-800">{item.pacienteNome}</span>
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
                              <i className="bi bi-folder2-open" aria-hidden="true" />
                              Prontuário
                            </Button>
                          ) : (
                            item.status === 'AGENDADO' && (
                              <Button
                                size="sm"
                                variant="lime"
                                onClick={() => navigate(`/recepcao?checkinPacienteId=${item.pacienteId}`)}
                              >
                                <i className="bi bi-box-arrow-in-right" aria-hidden="true" />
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
                <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
                  <h3 className="mb-1 flex items-center gap-2 text-sm font-bold text-[#08474D]">
                    <i className="bi bi-bar-chart-fill text-[#0D5C63]" aria-hidden="true" />
                    Volume da Semana (7 dias)
                  </h3>
                  <p className="mb-4 text-[11px] text-slate-500">Consultas e exames previstos por dia</p>

                  <div className="flex h-36 items-end justify-between gap-2 pt-2">
                    {resumo.agendaSemanal.map((d) => {
                      const alturaPct = Math.max(8, Math.round((d.total / maxSemana) * 100));
                      return (
                        <div key={d.dataIso} className="flex flex-1 flex-col items-center gap-1.5">
                          <span className="text-[11px] font-bold text-[#08474D]">{d.total}</span>
                          <div className="flex h-24 w-full items-end justify-center rounded-lg bg-slate-100 p-1">
                            <div
                              className="w-full rounded-md bg-[#0D5C63] transition-all duration-300"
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
                <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
                  <h3 className="mb-1 flex items-center gap-2 text-sm font-bold text-[#08474D]">
                    <i className="bi bi-activity text-[#0D5C63]" aria-hidden="true" />
                    Fila por Risco (Manchester)
                  </h3>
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
                            <span className="font-semibold text-slate-700">{MANCHESTER_META[prio].nome}</span>
                            <span className="font-mono font-bold text-slate-600">{qtd}</span>
                          </div>
                          <div className="h-2 w-full overflow-hidden rounded-full bg-slate-100">
                            <div
                              className={`h-full rounded-full transition-all duration-300 ${COR_BARRA_MANCHESTER[prio]}`}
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
              <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
                <div className="mb-3 flex items-center justify-between">
                  <h3 className="flex items-center gap-2 text-sm font-bold text-[#08474D]">
                    <i className="bi bi-hourglass-split text-[#0D5C63]" aria-hidden="true" />
                    Sala de Espera ({resumo.filaEspera.length})
                  </h3>
                  <Link
                    to={isMedico ? '/medico' : '/recepcao?aba=TRIAGEM'}
                    className="text-xs font-semibold text-[#0D5C63] hover:underline"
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
                        className={`rounded-xl border border-slate-200 p-3 text-xs ${
                          MANCHESTER_META[t.prioridade].borderClass
                        }`}
                      >
                        <div className="flex items-center justify-between gap-2">
                          <span className="font-bold text-slate-800">{t.nomeSocial || t.pacienteNome}</span>
                          <ManchesterBadge prioridade={t.prioridade} />
                        </div>
                        <p className="mt-1 text-slate-600 line-clamp-1">{t.sintomas}</p>
                        <div className="mt-1.5 flex items-center justify-between text-[11px] text-slate-500">
                          <span>{formatarStatusTriagem(t.status)}</span>
                          <span className="font-semibold text-[#08474D]">
                            <i className="bi bi-clock mr-1" aria-hidden="true" />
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
                <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
                  <h3 className="mb-3 flex items-center gap-2 text-sm font-bold text-[#08474D]">
                    <i className="bi bi-exclamation-diamond-fill text-red-600" aria-hidden="true" />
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
                          className="w-full rounded-xl border border-red-100 bg-red-50/40 p-3 text-left hover:bg-red-50"
                        >
                          <div className="flex items-center justify-between gap-2">
                            <span className="text-xs font-bold text-slate-800">{a.pacienteNome}</span>
                            <Badge tone={a.severidade === 'CRITICA' || a.severidade === 'ALTA' ? 'red' : 'amber'}>
                              {formatarSeveridade(a.severidade)}
                            </Badge>
                          </div>
                          <p className="mt-1 text-[11px] font-semibold text-red-700">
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
                <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
                  <h3 className="mb-3 flex items-center gap-2 text-sm font-bold text-[#08474D]">
                    <i className="bi bi-cake2-fill text-[#0D5C63]" aria-hidden="true" />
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
                          <span className="font-semibold text-slate-800">{aniv.nome}</span>
                          <span className="rounded-full bg-[#E6F2F3] px-2 py-0.5 font-semibold text-[#08474D]">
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
            <span>Atualizado em {formatarDataHora(new Date().toISOString())}</span>
          </div>
        </div>
      )}
    </AppShell>
  );
};
