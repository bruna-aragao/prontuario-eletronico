import React from 'react';
import { Activity, ShieldCheck, Stethoscope } from 'lucide-react';

export const EcgHeroAnimation: React.FC = () => (
  <div className="relative flex h-full flex-col justify-between overflow-hidden rounded-3xl bg-gradient-to-br from-[#08474D] via-[#0D5C63] to-[#127982] p-8 text-white shadow-xl">
    <div className="pointer-events-none absolute -right-20 -top-20 h-64 w-64 rounded-full bg-[#D4EE8B]/15 blur-2xl" />
    <div className="pointer-events-none absolute -bottom-24 -left-16 h-72 w-72 rounded-full bg-white/10 blur-3xl" />

    <div className="relative z-10">
      <div className="inline-flex items-center gap-2 rounded-full bg-white/10 px-3.5 py-1.5 text-xs font-semibold text-[#D4EE8B] backdrop-blur-sm">
        <Activity className="h-4 w-4 animate-pulse" />
        Plataforma Integrada de Saúde · Padrão SUS
      </div>
      <h1 className="mt-5 text-3xl font-bold leading-tight lg:text-4xl">
        VidaPlus <span className="text-[#D4EE8B]">Prontuário Eletrônico</span>
      </h1>
      <p className="mt-3 max-w-md text-sm leading-relaxed text-teal-100">
        Atendimento acolhedor na recepção, classificação de risco inteligente, acompanhamento clínico criptografado e transparência total para o paciente.
      </p>
    </div>

    <div className="relative z-10 my-8 rounded-2xl border border-white/15 bg-[#06363b]/70 p-4 backdrop-blur-sm">
      <div className="mb-2 flex items-center justify-between text-xs text-teal-100">
        <span className="flex items-center gap-1.5 font-medium">
          <span className="h-2 w-2 animate-ping rounded-full bg-[#D4EE8B]" />
          Monitoramento Clínico Ativo
        </span>
        <span className="font-mono text-[#D4EE8B]">74 bpm · SpO₂ 98%</span>
      </div>
      <svg viewBox="0 0 360 72" className="h-16 w-full overflow-visible">
        <path
          d="M 0 40 L 55 40 L 68 28 L 78 40 L 96 40 L 106 52 L 118 10 L 130 58 L 140 40 L 165 40 L 178 30 L 192 40 L 245 40 L 258 28 L 268 40 L 286 40 L 296 52 L 308 12 L 320 56 L 330 40 L 360 40"
          fill="none"
          stroke="rgba(212,238,139,0.22)"
          strokeWidth="2.5"
        />
        <path
          d="M 0 40 L 55 40 L 68 28 L 78 40 L 96 40 L 106 52 L 118 10 L 130 58 L 140 40 L 165 40 L 178 30 L 192 40 L 245 40 L 258 28 L 268 40 L 286 40 L 296 52 L 308 12 L 320 56 L 330 40 L 360 40"
          fill="none"
          stroke="#D4EE8B"
          strokeWidth="2.5"
          strokeLinecap="round"
          strokeLinejoin="round"
          strokeDasharray="420"
          className="animate-ecg"
        />
      </svg>
    </div>

    <div className="relative z-10 grid grid-cols-1 gap-3 sm:grid-cols-2">
      <div className="rounded-xl bg-white/10 p-3 backdrop-blur-sm">
        <div className="flex items-center gap-2 text-xs font-semibold text-[#D4EE8B]">
          <ShieldCheck className="h-4 w-4" />
          AES-256-GCM + JWT + LGPD
        </div>
        <p className="mt-1 text-xs text-teal-100">
          Notas médicas confidenciais cifradas e trilha de auditoria em acessos sensíveis.
        </p>
      </div>
      <div className="rounded-xl bg-white/10 p-3 backdrop-blur-sm">
        <div className="flex items-center gap-2 text-xs font-semibold text-[#D4EE8B]">
          <Stethoscope className="h-4 w-4" />
          Filas & Painel por Médico
        </div>
        <p className="mt-1 text-xs text-teal-100">
          Agenda separada por especialidade, pré-triagem Manchester e chamada com voz.
        </p>
      </div>
    </div>
  </div>
);
