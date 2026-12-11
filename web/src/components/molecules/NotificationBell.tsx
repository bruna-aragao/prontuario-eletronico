import React, { useCallback, useEffect, useRef, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { api } from '../../services/api';
import type { Notificacao } from '../../types';
import { formatarCategoriaNotificacao, formatarDataHora } from '../../utils/formatters';

interface NotificationBellProps {
  onBeforeOpen?: () => void;
}

const ICONE_CATEGORIA: Record<string, string> = {
  SEGURANCA: 'bi-shield-lock text-amber-600 bg-amber-50',
  PRONTUARIO: 'bi-file-earmark-medical text-[#0D5C63] bg-[#E6F2F3]',
  TRIAGEM: 'bi-megaphone text-orange-600 bg-orange-50',
  AGENDAMENTO: 'bi-calendar2-check text-sky-600 bg-sky-50',
  ALERTA: 'bi-exclamation-triangle text-red-600 bg-red-50',
  CONTA: 'bi-person-check text-emerald-600 bg-emerald-50',
};

/**
 * Sino da central de notificações posicionado no lado direito da barra superior.
 * Utiliza painel suspenso com animação suave, fechamento por clique fora ou Escape
 * e rótulos em português amigável por categoria.
 */
export const NotificationBell: React.FC<NotificationBellProps> = ({ onBeforeOpen }) => {
  const [open, setOpen] = useState(false);
  const [items, setItems] = useState<Notificacao[]>([]);
  const [unread, setUnread] = useState(0);
  const containerRef = useRef<HTMLDivElement>(null);
  const navigate = useNavigate();

  const carregar = useCallback(async () => {
    try {
      const [lista, cont] = await Promise.all([api.listarNotificacoes(), api.contarNaoLidas()]);
      setItems(lista);
      setUnread(cont.total);
    } catch {
      // Mantém estado atual caso ocorra oscilação momentânea de rede
    }
  }, []);

  useEffect(() => {
    void carregar();
    const timer = window.setInterval(() => void carregar(), 15000);
    return () => window.clearInterval(timer);
  }, [carregar]);

  useEffect(() => {
    if (!open) return;
    const handleOutside = (e: MouseEvent) => {
      if (containerRef.current && !containerRef.current.contains(e.target as Node)) {
        setOpen(false);
      }
    };
    const handleEsc = (e: KeyboardEvent) => {
      if (e.key === 'Escape') setOpen(false);
    };
    document.addEventListener('mousedown', handleOutside);
    window.addEventListener('keydown', handleEsc);
    return () => {
      document.removeEventListener('mousedown', handleOutside);
      window.removeEventListener('keydown', handleEsc);
    };
  }, [open]);

  const handleOpenItem = async (n: Notificacao) => {
    if (!n.lida) {
      await api.marcarLida(n.id);
      await carregar();
    }
    setOpen(false);
    if (n.rotaDestino && n.rotaDestino !== '/trocar-senha') {
      navigate(n.rotaDestino);
    }
  };

  const handleLerTodas = async () => {
    await api.marcarTodasLidas();
    await carregar();
  };

  return (
    <div className="relative" ref={containerRef}>
      <button
        type="button"
        onClick={() => {
          const proximo = !open;
          if (proximo) {
            onBeforeOpen?.();
            void carregar();
          }
          setOpen(proximo);
        }}
        className={`relative inline-flex h-9 w-9 items-center justify-center rounded-full text-slate-500 hover:bg-slate-100 hover:text-[#0D5C63] ${
          open ? 'bg-slate-100 text-[#0D5C63]' : ''
        }`}
        title="Notificações"
        aria-label="Abrir notificações"
        aria-expanded={open}
      >
        <i className="bi bi-bell text-[18px]" aria-hidden="true" />
        {unread > 0 && (
          <span className="animate-popIn absolute right-0.5 top-0.5 flex h-4 min-w-[16px] items-center justify-center rounded-full bg-[#0D5C63] px-1 text-[10px] font-bold text-white ring-2 ring-white">
            {unread > 99 ? '99+' : unread}
          </span>
        )}
      </button>

      {open && (
        <div className="animate-dropdownOpen absolute right-0 z-40 mt-2 w-80 sm:w-96 overflow-hidden rounded-2xl bg-white text-slate-800 shadow-2xl ring-1 ring-slate-900/10">
          <div className="flex items-center justify-between border-b border-slate-100 bg-slate-50 px-4 py-3">
            <div>
              <p className="text-sm font-semibold text-[#08474D]">Notificações</p>
              <p className="text-[11px] text-slate-500">
                {unread === 0 ? 'Tudo em dia' : `${unread} não lida(s)`}
              </p>
            </div>
            {unread > 0 && (
              <button
                type="button"
                onClick={() => void handleLerTodas()}
                className="inline-flex items-center gap-1 rounded-lg px-2 py-1 text-xs font-medium text-[#0D5C63] hover:bg-[#E6F2F3]"
              >
                <i className="bi bi-check2-all text-sm" aria-hidden="true" />
                Marcar como lidas
              </button>
            )}
          </div>
          <div className="max-h-96 divide-y divide-slate-100 overflow-y-auto">
            {items.length === 0 ? (
              <div className="p-8 text-center text-slate-400">
                <i className="bi bi-bell-slash mb-2 block text-2xl" aria-hidden="true" />
                <p className="text-xs font-medium text-slate-500">Nenhuma notificação recente.</p>
              </div>
            ) : (
              items.map((n) => {
                const iconeCls =
                  ICONE_CATEGORIA[n.categoria] ?? 'bi-info-circle text-[#0D5C63] bg-[#E6F2F3]';
                return (
                  <button
                    key={n.id}
                    type="button"
                    onClick={() => void handleOpenItem(n)}
                    className={`flex w-full items-start gap-3 px-4 py-3 text-left hover:bg-slate-50 ${
                      !n.lida ? 'bg-[#E6F2F3]/35' : ''
                    }`}
                  >
                    <span
                      className={`mt-0.5 flex h-8 w-8 shrink-0 items-center justify-center rounded-lg ${iconeCls}`}
                    >
                      <i className={`bi ${iconeCls.split(' ')[0]} text-sm`} aria-hidden="true" />
                    </span>
                    <div className="min-w-0 flex-1">
                      <div className="flex items-start justify-between gap-2">
                        <span className="text-[10px] font-bold uppercase tracking-wide text-[#0D5C63]">
                          {formatarCategoriaNotificacao(n.categoria)}
                        </span>
                        <span className="shrink-0 text-[10px] text-slate-400">
                          {formatarDataHora(n.criadaEm)}
                        </span>
                      </div>
                      <p className="mt-0.5 text-xs font-semibold text-slate-800">{n.titulo}</p>
                      <p className="mt-0.5 text-xs text-slate-600 line-clamp-2">{n.mensagem}</p>
                    </div>
                  </button>
                );
              })
            )}
          </div>
        </div>
      )}
    </div>
  );
};
