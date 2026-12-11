import React, { useCallback, useEffect, useRef, useState } from 'react';
import { Volume2, VolumeX } from 'lucide-react';
import { api } from '../services/api';
import type { PainelChamadaResponse, PainelItem } from '../types';
import { ManchesterBadge } from '../components/atoms/Badge';
import { Button } from '../components/atoms/Button';
import { AppShell } from '../components/templates/AppShell';
import { HeartbeatLoader } from '../components/molecules/HeartbeatLoader';
import { formatarDataHora, MANCHESTER_META } from '../utils/formatters';

function tocarCampainha(): void {
  try {
    const AudioCtx = window.AudioContext || (window as unknown as { webkitAudioContext: typeof AudioContext }).webkitAudioContext;
    if (!AudioCtx) return;
    const ctx = new AudioCtx();
    const agora = ctx.currentTime;
    [587.33, 880].forEach((freq, idx) => {
      const osc = ctx.createOscillator();
      const gain = ctx.createGain();
      osc.type = 'sine';
      osc.frequency.setValueAtTime(freq, agora + idx * 0.18);
      gain.gain.setValueAtTime(0.18, agora + idx * 0.18);
      gain.gain.exponentialRampToValueAtTime(0.001, agora + idx * 0.18 + 0.35);
      osc.connect(gain);
      gain.connect(ctx.destination);
      osc.start(agora + idx * 0.18);
      osc.stop(agora + idx * 0.18 + 0.35);
    });
  } catch {
    // Navegador pode bloquear áudio até a primeira interação do usuário
  }
}

function anunciarVoz(item: PainelItem): void {
  if (!('speechSynthesis' in window)) return;
  try {
    window.speechSynthesis.cancel();
    const sala = item.salaConsultorio || 'consultório indicado';
    const medico = item.medicoNome ? `, com ${item.medicoNome}` : '';
    const msg = new SpeechSynthesisUtterance(
      `Atenção. Paciente ${item.nomeExibicao}. Comparecer a ${sala}${medico}.`,
    );
    msg.lang = 'pt-BR';
    msg.rate = 0.96;
    const vozPt = window.speechSynthesis
      .getVoices()
      .find((v) => v.lang.toLowerCase().startsWith('pt'));
    if (vozPt) msg.voice = vozPt;
    window.speechSynthesis.speak(msg);
  } catch {
    // Silencia caso SpeechSynthesis não esteja disponível no navegador
  }
}

/**
 * Painel de Chamada de Pacientes para exibição em recepção/TV (+saúde).
 * Mantém a barra de navegação superior visível por padrão e oferece alternância para Modo TV.
 */
export const PainelChamadaPage: React.FC = () => {
  const [painel, setPainel] = useState<PainelChamadaResponse>({
    ultimaChamada: null,
    chamadasRecentes: [],
    filaEspera: [],
  });
  const [carregando, setCarregando] = useState(true);
  const [vozAtiva, setVozAtiva] = useState(true);
  const [modoTv, setModoTv] = useState(false);
  const [agora, setAgora] = useState(() => new Date());
  const ultimoAnuncioRef = useRef<string>('');

  const carregar = useCallback(async () => {
    try {
      const data = await api.painelChamada();
      setPainel(data);
      const u = data.ultimaChamada;
      if (u) {
        const chave = `${u.id}-${u.quantidadeChamadas}-${u.chamadoEm}`;
        if (ultimoAnuncioRef.current && ultimoAnuncioRef.current !== chave && vozAtiva) {
          tocarCampainha();
          anunciarVoz(u);
        }
        ultimoAnuncioRef.current = chave;
      }
    } catch {
      // Mantém tela operando durante eventual reconexão
    } finally {
      setCarregando(false);
    }
  }, [vozAtiva]);

  useEffect(() => {
    void carregar();
    const timer = window.setInterval(() => void carregar(), 4000);
    const relogio = window.setInterval(() => setAgora(new Date()), 1000);
    return () => {
      window.clearInterval(timer);
      window.clearInterval(relogio);
    };
  }, [carregar]);

  const repetirUltima = () => {
    if (!painel.ultimaChamada) return;
    tocarCampainha();
    anunciarVoz(painel.ultimaChamada);
  };

  const conteudo = carregando ? (
    <HeartbeatLoader label="Carregando..." sublabel="Sincronizando fila e painel de chamada" />
  ) : (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4 rounded-xl border-b-4 border-b-[#D4EE8B] bg-[#0D5C63] px-6 py-4 text-white shadow-sm">
        <div className="flex items-center gap-3">
          <span className="flex h-10 w-10 items-center justify-center rounded-xl bg-[#08474D] text-[#D4EE8B]">
            <i className="bi bi-megaphone-fill text-lg" aria-hidden="true" />
          </span>
          <div>
            <h1 className="text-xl font-bold sm:text-2xl">+saúde · Painel de Chamada</h1>
            <p className="text-xs text-teal-100">Atendimento Ambulatorial · Classificação de Risco</p>
          </div>
        </div>

        <div className="flex flex-wrap items-center gap-2.5">
          <div className="hidden sm:block text-right pr-3 border-r border-white/15">
            <p className="font-mono text-lg font-bold leading-none text-[#D4EE8B]">
              {agora.toLocaleTimeString('pt-BR')}
            </p>
            <p className="mt-0.5 text-[11px] text-teal-100">
              {agora.toLocaleDateString('pt-BR', { weekday: 'short', day: '2-digit', month: '2-digit' })}
            </p>
          </div>
          <Button variant="lime" size="sm" onClick={repetirUltima} disabled={!painel.ultimaChamada}>
            <Volume2 className="h-4 w-4" />
            Repetir Chamada
          </Button>
          <Button variant="secondary" size="sm" onClick={() => setVozAtiva((v) => !v)}>
            {vozAtiva ? <Volume2 className="h-4 w-4" /> : <VolumeX className="h-4 w-4" />}
            {vozAtiva ? 'Áudio Ativo' : 'Áudio Silenciado'}
          </Button>
          <Button variant="secondary" size="sm" onClick={() => setModoTv((v) => !v)}>
            <i className={`bi ${modoTv ? 'bi-fullscreen-exit' : 'bi-fullscreen'} text-xs`} aria-hidden="true" />
            {modoTv ? 'Exibir Barra Superior' : 'Modo TV'}
          </Button>
        </div>
      </div>

      <div className="grid grid-cols-1 gap-6 lg:grid-cols-12">
        {/* Destaque principal */}
        <div className="lg:col-span-7 flex flex-col justify-between rounded-xl border-2 border-[#0D5C63]/30 bg-white p-8 shadow-sm">
          <span className="flex items-center gap-2 text-xs font-bold uppercase tracking-widest text-[#0D5C63]">
            <i className="bi bi-broadcast text-sm" aria-hidden="true" />
            Chamada Atual
          </span>

          {painel.ultimaChamada ? (
            <div
              key={`${painel.ultimaChamada.id}-${painel.ultimaChamada.quantidadeChamadas}`}
              className="animate-fadeInUp my-8 space-y-4"
            >
              <ManchesterBadge prioridade={painel.ultimaChamada.prioridade} />
              <h2 className="text-4xl font-extrabold tracking-tight text-[#08474D] sm:text-5xl">
                {painel.ultimaChamada.nomeExibicao}
              </h2>
              <div className="animate-softHighlight rounded-2xl border border-[#0D5C63]/20 bg-[#D4EE8B]/40 p-5">
                <p className="text-xs font-semibold uppercase text-[#08474D]">Local de Atendimento</p>
                <p className="mt-1 text-2xl font-bold text-[#08474D]">
                  {painel.ultimaChamada.salaConsultorio || 'Consultório Principal'}
                </p>
                {painel.ultimaChamada.medicoNome && (
                  <p className="mt-1 text-sm font-medium text-slate-700">
                    Profissional: {painel.ultimaChamada.medicoNome}
                  </p>
                )}
              </div>
              <p className="text-xs text-slate-400">
                Chamado em {formatarDataHora(painel.ultimaChamada.chamadoEm)} · {painel.ultimaChamada.quantidadeChamadas}ª chamada
              </p>
            </div>
          ) : (
            <div className="my-16 text-center text-slate-400">
              <i className="bi bi-clock-history mb-2 block text-3xl" aria-hidden="true" />
              <p className="text-lg font-medium">Aguardando próxima chamada da recepção ou consultório.</p>
            </div>
          )}

          <div>
            <h3 className="mb-3 flex items-center gap-1.5 text-xs font-bold uppercase tracking-wider text-slate-500">
              <i className="bi bi-clock-history" aria-hidden="true" />
              Últimas Chamadas
            </h3>
            <div className="grid grid-cols-1 gap-2 sm:grid-cols-2">
              {painel.chamadasRecentes.slice(1, 5).map((item) => (
                <div
                  key={item.id}
                  className={`rounded-xl border border-slate-200 bg-slate-50 p-3 ${
                    MANCHESTER_META[item.prioridade].borderClass
                  }`}
                >
                  <p className="font-bold text-slate-800">{item.nomeExibicao}</p>
                  <p className="text-xs text-slate-600">{item.salaConsultorio || 'Consultório'}</p>
                </div>
              ))}
            </div>
          </div>
        </div>

        {/* Fila em espera */}
        <div className="lg:col-span-5 rounded-xl border border-slate-200 bg-white p-6 shadow-sm">
          <h3 className="mb-4 flex items-center gap-2 text-sm font-bold uppercase tracking-wider text-[#08474D]">
            <i className="bi bi-people-fill text-base" aria-hidden="true" />
            Próximos Pacientes na Fila ({painel.filaEspera.length})
          </h3>
          {painel.filaEspera.length === 0 ? (
            <p className="py-12 text-center text-sm text-slate-400">Nenhum paciente aguardando na fila.</p>
          ) : (
            <div className="space-y-2.5">
              {painel.filaEspera.map((item) => (
                <div
                  key={item.id}
                  className={`flex items-center justify-between rounded-xl border border-slate-200 p-3.5 ${
                    MANCHESTER_META[item.prioridade].borderClass
                  }`}
                >
                  <div>
                    <p className="font-bold text-slate-800">{item.nomeExibicao}</p>
                    <p className="text-xs text-slate-500">
                      {item.medicoNome ? `${item.medicoNome} · ` : ''}
                      {item.salaConsultorio || 'Triagem'}
                    </p>
                  </div>
                  <ManchesterBadge prioridade={item.prioridade} />
                </div>
              ))}
            </div>
          )}
        </div>
      </div>
    </div>
  );

  if (modoTv) {
    return (
      <div className="min-h-screen bg-[#F4F7F6] p-4 sm:p-8 text-slate-800">
        <div className="mx-auto max-w-7xl">{conteudo}</div>
      </div>
    );
  }

  return <AppShell>{conteudo}</AppShell>;
};
