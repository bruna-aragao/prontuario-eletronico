import React from 'react';
import { MANCHESTER_META } from '../../utils/formatters';
import type { PrioridadeManchester } from '../../types';

export const Badge: React.FC<{
  children: React.ReactNode;
  tone?: 'teal' | 'lime' | 'red' | 'amber' | 'sky' | 'slate' | 'emerald';
  className?: string;
}> = ({ children, tone = 'teal', className = '' }) => {
  const tones = {
    teal: 'bg-[#E6F2F3] text-[#08474D] border border-[#0D5C63]/20',
    lime: 'bg-[#F0F9D8] text-[#08474D] border border-[#a5cf38]/40',
    red: 'bg-red-50 text-red-700 border border-red-200',
    amber: 'bg-amber-50 text-amber-800 border border-amber-200',
    sky: 'bg-sky-50 text-sky-700 border border-sky-200',
    emerald: 'bg-emerald-50 text-emerald-700 border border-emerald-200',
    slate: 'bg-slate-100 text-slate-700 border border-slate-200',
  };
  return (
    <span className={`inline-flex items-center gap-1 rounded px-2 py-0.5 text-[11px] font-medium tracking-tight ${tones[tone]} ${className}`}>
      {children}
    </span>
  );
};

export const ManchesterBadge: React.FC<{ prioridade: PrioridadeManchester }> = ({ prioridade }) => {
  const meta = MANCHESTER_META[prioridade];
  return (
    <span className={`inline-flex items-center gap-1.5 rounded px-2 py-0.5 text-[11px] font-semibold tracking-tight ${meta.badgeClass}`}>
      {prioridade} · {meta.nome}
    </span>
  );
};
