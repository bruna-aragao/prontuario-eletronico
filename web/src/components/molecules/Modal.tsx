import React, { useCallback, useEffect, useState } from 'react';
import { createPortal } from 'react-dom';
import { X } from 'lucide-react';

interface ModalProps {
  open: boolean;
  title: string;
  subtitle?: string;
  onClose: () => void;
  children: React.ReactNode;
  maxWidth?: string;
  hideClose?: boolean;
}

/**
 * Janela modal acessível para todo o sistema +saúde.
 * O contêiner externo recebe a mesma cor escura do cabeçalho (#0D5C63) e nenhuma borda branca,
 * evitando o halo esbranquiçado nos cantos arredondados superiores sobre fundos escuros ou claros.
 */
export const Modal: React.FC<ModalProps> = ({
  open,
  title,
  subtitle,
  onClose,
  children,
  maxWidth = 'max-w-2xl',
  hideClose = false,
}) => {
  const [isClosing, setIsClosing] = useState(false);

  const handleRequestClose = useCallback(() => {
    if (hideClose || isClosing) return;
    setIsClosing(true);
    window.setTimeout(() => {
      setIsClosing(false);
      onClose();
    }, 150);
  }, [hideClose, isClosing, onClose]);

  useEffect(() => {
    if (!open) {
      setIsClosing(false);
      return;
    }
    const previousOverflow = document.body.style.overflow;
    document.body.style.overflow = 'hidden';

    const onKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape' && !hideClose) {
        handleRequestClose();
      }
    };
    window.addEventListener('keydown', onKey);
    return () => {
      document.body.style.overflow = previousOverflow;
      window.removeEventListener('keydown', onKey);
    };
  }, [open, hideClose, handleRequestClose]);

  if (!open) return null;

  return createPortal(
    <div
      role="dialog"
      aria-modal="true"
      aria-label={title}
      className={`no-print fixed inset-0 z-50 flex items-center justify-center bg-slate-950/60 p-4 ${
        isClosing ? 'animate-fadeOut' : 'animate-fadeIn'
      }`}
      onClick={(e) => {
        if (e.target === e.currentTarget && !hideClose) {
          handleRequestClose();
        }
      }}
    >
      <div
        className={`max-h-[90vh] w-full ${maxWidth} flex flex-col overflow-hidden rounded-2xl bg-[#0D5C63] shadow-2xl ring-1 ring-black/15 ${
          isClosing ? 'animate-scaleOut' : 'animate-modalScaleIn'
        }`}
        onClick={(e) => e.stopPropagation()}
      >
        <div className="flex items-start justify-between bg-[#0D5C63] px-6 py-4 text-white">
          <div className="pr-4">
            <h3 className="text-lg font-semibold leading-snug">{title}</h3>
            {subtitle && <p className="mt-0.5 text-xs text-teal-100">{subtitle}</p>}
          </div>
          {!hideClose && (
            <button
              type="button"
              onClick={handleRequestClose}
              className="rounded-lg p-1.5 text-teal-100 hover:bg-white/10 hover:text-white"
              aria-label="Fechar janela"
            >
              <X className="h-5 w-5" />
            </button>
          )}
        </div>

        <div className="overflow-y-auto rounded-b-2xl bg-white p-6 text-slate-800">{children}</div>
      </div>
    </div>,
    document.body,
  );
};
