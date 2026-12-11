import React from 'react';

interface SparklineChartProps {
  titulo: string;
  unidade: string;
  valores: number[];
  cor?: string;
}

/**
 * Mini gráfico de linha em SVG puro para acompanhar a evolução de um sinal vital
 * (frequência cardíaca, saturação, temperatura ou IMC) ao longo das medições.
 */
export const SparklineChart: React.FC<SparklineChartProps> = ({
  titulo,
  unidade,
  valores,
  cor = '#0D5C63',
}) => {
  const serie = [...valores].reverse(); // cronológica (antigo -> recente)
  const ultimo = serie.length > 0 ? serie[serie.length - 1] : null;
  const min = serie.length > 0 ? Math.min(...serie) : 0;
  const max = serie.length > 0 ? Math.max(...serie) : 1;
  const range = max - min || 1;

  const w = 220;
  const h = 56;
  const pad = 6;
  const pontos = serie
    .map((v, idx) => {
      const x = serie.length === 1 ? w / 2 : pad + (idx / (serie.length - 1)) * (w - pad * 2);
      const y = h - pad - ((v - min) / range) * (h - pad * 2);
      return `${x.toFixed(1)},${y.toFixed(1)}`;
    })
    .join(' ');

  return (
    <div className="rounded-xl border border-slate-200 bg-white p-3.5 shadow-sm">
      <div className="flex items-baseline justify-between">
        <span className="text-xs font-semibold text-slate-600">{titulo}</span>
        <span className="text-sm font-bold text-[#08474D]">
          {ultimo !== null ? `${ultimo} ${unidade}` : 'Sem registros'}
        </span>
      </div>
      {serie.length > 0 ? (
        <svg viewBox={`0 0 ${w} ${h}`} className="mt-2 h-14 w-full">
          <polyline fill="none" stroke={cor} strokeWidth="2.5" strokeLinecap="round" strokeLinejoin="round" points={pontos} />
          {serie.map((v, idx) => {
            const x = serie.length === 1 ? w / 2 : pad + (idx / (serie.length - 1)) * (w - pad * 2);
            const y = h - pad - ((v - min) / range) * (h - pad * 2);
            return <circle key={`${idx}-${v}`} cx={x} cy={y} r="3" fill={cor} />;
          })}
        </svg>
      ) : (
        <div className="mt-2 flex h-14 items-center justify-center text-xs text-slate-400">
          Aguardando medições
        </div>
      )}
    </div>
  );
};
