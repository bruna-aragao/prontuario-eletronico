import React, { useCallback, useEffect, useState } from 'react';
import { Bell, CheckCheck } from 'lucide-react';
import { useNavigate } from 'react-router-dom';
import { api } from '../../services/api';
import type { Notificacao } from '../../types';
import { formatarDataHora } from '../../utils/formatters';

/**
 * Sino da central de notificações localizado na barra superior.
 * Atualiza automaticamente a contagem de avisos não lidos a cada 15 segundos.
 */
export const NotificationBell: React.FC = () => {
  const [open, setOpen] = useState(false);
  const [items, setItems] = useState<Notificacao[]>([]);
  const [unread, setUnread] = useState(0);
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
    <div className="relative">
      <button
        type="button"
        onClick={() => {
          setOpen((v) => !v);
          if (!open) void carregar();
        }}
        className="tap-feedback relative inline-flex h-9 w-9 items-center justify-center rounded-lg border border-slate-200 bg-white text-slate-600 hover:border-slate-300 hover:bg-slate-50 hover:text-[#0D5C63]"
        title="Notificações"
        aria-label="Abrir notificações"
      >
        <Bell className="h-[18px] w-[18px]" />
        {unread > 0 && (
          <span className="animate-popIn absolute -right-1 -top-1 flex h-[18px] min-w-[18px] items-center justify-center rounded-full bg-[#0D5C63] px-1 text-[10px] font-bold text-white ring-2 ring-white">
            {unread > 99 ? '99+' : unread}
          </span>
        )}
      </button>

      {open && (
        <>
          <div className="fixed inset-0 z-30" onClick={() => setOpen(false)} />
          <div className="animate-popIn absolute right-0 z-40 mt-2 w-80 sm:w-96 overflow-hidden rounded-xl border border-slate-200 bg-white text-slate-800 shadow-xl">
            <div className="flex items-center justify-between border-b border-slate-100 bg-slate-50 px-4 py-3">
              <div>
                <p className="text-sm font-semibold text-[#08474D]">Central de Notificações</p>
                <p className="text-xs text-slate-500">{unread} não lida(s)</p>
              </div>
              {unread > 0 && (
                <button
                  type="button"
                  onClick={() => void handleLerTodas()}
                  className="tap-feedback inline-flex items-center gap-1 rounded-lg px-2 py-1 text-xs font-medium text-[#0D5C63] hover:bg-[#E6F2F3]"
                >
                  <CheckCheck className="h-3.5 w-3.5" />
                  Ler todas
                </button>
              )}
            </div>
            <div className="max-h-96 divide-y divide-slate-100 overflow-y-auto">
              {items.length === 0 ? (
                <p className="p-6 text-center text-sm text-slate-500">Nenhuma notificação recente.</p>
              ) : (
                items.map((n) => (
                  <button
                    key={n.id}
                    type="button"
                    onClick={() => void handleOpenItem(n)}
                    className={`tap-feedback w-full px-4 py-3 text-left hover:bg-slate-50 ${
                      !n.lida ? 'bg-[#E6F2F3]/45' : ''
                    }`}
                  >
                    <div className="flex items-start justify-between gap-2">
                      <span className="text-[11px] font-bold uppercase tracking-wide text-[#0D5C63]">
                        {n.categoria}
                      </span>
                      <span className="text-[11px] text-slate-400">{formatarDataHora(n.criadaEm)}</span>
                    </div>
                    <p className="mt-0.5 text-sm font-semibold text-slate-800">{n.titulo}</p>
                    <p className="mt-0.5 text-xs text-slate-600">{n.mensagem}</p>
                  </button>
                ))
              )}
            </div>
          </div>
        </>
      )}
    </div>
  );
};
