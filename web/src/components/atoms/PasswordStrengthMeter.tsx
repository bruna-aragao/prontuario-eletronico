import React from 'react';
import { CheckCircle2, Circle } from 'lucide-react';

interface PasswordStrengthMeterProps {
  login: string;
  senha: string;
}

/**
 * Indicador visual de força de senha.
 * Valida em tempo real os seis critérios exigidos pela política de segurança do backend.
 */
export const PasswordStrengthMeter: React.FC<PasswordStrengthMeterProps> = ({ login, senha }) => {
  const checks = [
    { label: 'Mínimo de 8 caracteres', ok: senha.length >= 8 },
    { label: 'Letra maiúscula (A-Z)', ok: /[A-Z]/.test(senha) },
    { label: 'Letra minúscula (a-z)', ok: /[a-z]/.test(senha) },
    { label: 'Número (0-9)', ok: /[0-9]/.test(senha) },
    { label: 'Símbolo especial (@, #, !, $...)', ok: /[^A-Za-z0-9\s]/.test(senha) },
    {
      label: 'Não contém seu login',
      ok: senha.length > 0 && (login.trim().length < 3 || !senha.toLowerCase().includes(login.trim().toLowerCase())),
    },
  ];
  const score = checks.filter((c) => c.ok).length;
  const pct = Math.round((score / checks.length) * 100);
  const barColor =
    score <= 2 ? 'bg-red-500' : score <= 4 ? 'bg-amber-500' : score === 5 ? 'bg-sky-500' : 'bg-emerald-600';

  return (
    <div className="rounded-lg border border-slate-200 bg-slate-50 p-3 text-xs">
      <div className="mb-2 flex items-center justify-between font-medium text-slate-700">
        <span>Política de segurança da senha</span>
        <span>{score}/6 requisitos</span>
      </div>
      <div className="mb-2.5 h-1.5 w-full overflow-hidden rounded-full bg-slate-200">
        <div className={`h-full transition-all duration-300 ${barColor}`} style={{ width: `${pct}%` }} />
      </div>
      <div className="grid grid-cols-1 gap-1 sm:grid-cols-2">
        {checks.map((item) => (
          <div
            key={item.label}
            className={`flex items-center gap-1.5 ${item.ok ? 'text-emerald-700' : 'text-slate-500'}`}
          >
            {item.ok ? <CheckCircle2 className="h-3.5 w-3.5 shrink-0" /> : <Circle className="h-3.5 w-3.5 shrink-0" />}
            <span>{item.label}</span>
          </div>
        ))}
      </div>
    </div>
  );
};
