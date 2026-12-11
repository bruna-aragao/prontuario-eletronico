import React from 'react';

type Variant = 'primary' | 'secondary' | 'lime' | 'danger' | 'ghost';
type Size = 'sm' | 'md' | 'lg';

interface ButtonProps extends React.ButtonHTMLAttributes<HTMLButtonElement> {
  variant?: Variant;
  size?: Size;
  loading?: boolean;
}

const VARIANT_CLASSES: Record<Variant, string> = {
  primary: 'bg-[#0D5C63] text-white hover:bg-[#08474D] shadow-sm',
  secondary: 'bg-white text-[#0D5C63] border border-[#0D5C63]/30 hover:bg-[#E6F2F3]',
  lime: 'bg-[#D4EE8B] text-[#08474D] font-semibold hover:bg-[#c6e66d] shadow-sm',
  danger: 'bg-red-600 text-white hover:bg-red-700 shadow-sm',
  ghost: 'bg-transparent text-slate-600 hover:bg-slate-100',
};

const SIZE_CLASSES: Record<Size, string> = {
  sm: 'px-3 py-1.5 text-xs',
  md: 'px-4 py-2 text-sm',
  lg: 'px-5 py-2.5 text-base',
};

/**
 * Botão reutilizável da biblioteca de átomos.
 * Inclui resposta tátil ao clique (active:scale-[0.97]) e indicador de carregamento.
 */
export const Button: React.FC<ButtonProps> = ({
  variant = 'primary',
  size = 'md',
  loading = false,
  disabled,
  className = '',
  children,
  ...rest
}) => (
  <button
    disabled={disabled || loading}
    className={`inline-flex items-center justify-center gap-2 rounded-lg font-medium transition-all duration-150 active:scale-[0.97] disabled:active:scale-100 focus:outline-none focus:ring-2 focus:ring-[#0D5C63]/40 disabled:opacity-50 disabled:cursor-not-allowed ${VARIANT_CLASSES[variant]} ${SIZE_CLASSES[size]} ${className}`}
    {...rest}
  >
    {loading && (
      <span className="h-4 w-4 animate-spin rounded-full border-2 border-current border-t-transparent" />
    )}
    {children}
  </button>
);
