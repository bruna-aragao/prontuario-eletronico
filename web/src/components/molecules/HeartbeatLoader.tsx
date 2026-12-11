import React from 'react';

interface HeartbeatLoaderProps {
  fullScreen?: boolean;
  label?: string;
  sublabel?: string;
}

/**
 * Tela ou bloco de carregamento clínico com animação contínua de batimento cardíaco (ECG).
 * Utilizada na validação inicial de sessão e durante o carregamento das páginas principais.
 */
export const HeartbeatLoader: React.FC<HeartbeatLoaderProps> = ({
  fullScreen = false,
  label = 'Carregando...',
  sublabel,
}) => {
  const traco =
    'M 0 36 L 46 36 L 56 26 L 64 36 L 78 36 L 85 52 L 95 8 L 106 62 L 116 36 L 128 28 L 138 36 L 200 36 L 210 26 L 218 36 L 232 36 L 239 52 L 249 8 L 260 62 L 270 36 L 282 28 L 292 36 L 340 36';

  return (
    <div
      className={
        fullScreen
          ? 'flex min-h-screen flex-col items-center justify-center bg-[#F4F7F6] px-4 text-center'
          : 'flex min-h-[260px] flex-col items-center justify-center rounded-2xl border border-slate-200 bg-white px-4 py-12 text-center shadow-sm'
      }
      role="status"
      aria-live="polite"
    >
      <div className="flex flex-col items-center gap-3">
        <div className="flex items-center gap-2 text-[#0D5C63]">
          <i className="bi bi-heart-pulse-fill animate-pulse text-2xl" aria-hidden="true" />
          <span className="text-lg font-bold tracking-[-0.02em] text-[#08474D]">+saúde</span>
        </div>

        <div className="w-64 overflow-hidden rounded-xl border border-[#0D5C63]/15 bg-[#08474D]/[0.04] px-3 py-2">
          <svg viewBox="0 0 340 70" className="h-14 w-full" aria-hidden="true">
            <path
              d={traco}
              fill="none"
              stroke="#0D5C63"
              strokeOpacity="0.18"
              strokeWidth="2.5"
              strokeLinecap="round"
              strokeLinejoin="round"
            />
            <path
              d={traco}
              fill="none"
              stroke="#0D5C63"
              strokeWidth="3.2"
              strokeLinecap="round"
              strokeLinejoin="round"
              strokeDasharray="110 230"
              className="animate-ecgLoader"
            />
          </svg>
        </div>

        <div>
          <p className="text-sm font-semibold text-[#08474D]">{label}</p>
          {sublabel && <p className="mt-0.5 text-xs text-slate-500">{sublabel}</p>}
        </div>
      </div>
    </div>
  );
};
