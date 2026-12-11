import React from 'react';

interface AuthLayoutProps {
  children: React.ReactNode;
}

/**
 * Estrutura visual compartilhada pelas telas públicas de autenticação (+saúde).
 * Aplica o fundo verde-petróleo institucional e renderiza o traçado de batimento
 * cardíaco (ECG) animado em duas camadas para dar movimento sutil sem prejudicar a leitura.
 */
export const AuthLayout: React.FC<AuthLayoutProps> = ({ children }) => {
  // Traçado vetorial com três ciclos completos de onda P-QRS-T para cobrir telas largas.
  const tracoEcg =
    'M 0 110 L 140 110 L 165 92 L 185 110 L 220 110 L 236 138 L 258 26 L 280 166 L 304 110 L 330 96 L 352 110 L 520 110 L 545 92 L 565 110 L 600 110 L 616 138 L 638 26 L 660 166 L 684 110 L 710 96 L 732 110 L 900 110 L 925 92 L 945 110 L 980 110 L 996 138 L 1018 26 L 1040 166 L 1064 110 L 1090 96 L 1112 110 L 1280 110';

  return (
    <div className="relative flex min-h-screen flex-col justify-between overflow-hidden bg-gradient-to-br from-[#063A3F] via-[#08474D] to-[#0D5C63]">
      {/* Filete superior de identidade visual */}
      <div className="relative z-10 h-1.5 w-full bg-[#D4EE8B]" />

      {/* Grade hospitalar discreta ao fundo */}
      <div
        aria-hidden="true"
        className="pointer-events-none absolute inset-0 opacity-[0.04]"
        style={{
          backgroundImage:
            'linear-gradient(to right, #D4EE8B 1px, transparent 1px), linear-gradient(to bottom, #D4EE8B 1px, transparent 1px)',
          backgroundSize: '48px 48px',
        }}
      />

      {/* Camada de animação de batimento cardíaco (ECG) contínua no plano de fundo */}
      <svg
        aria-hidden="true"
        viewBox="0 0 1280 200"
        preserveAspectRatio="none"
        className="pointer-events-none absolute inset-x-0 top-1/2 h-52 w-full -translate-y-1/2"
      >
        {/* Linha de base contínua com baixa opacidade */}
        <path
          d={tracoEcg}
          fill="none"
          stroke="#D4EE8B"
          strokeOpacity="0.12"
          strokeWidth="2.2"
          strokeLinecap="round"
          strokeLinejoin="round"
        />
        {/* Pulso secundário suave dando continuidade ao traçado */}
        <path
          d={tracoEcg}
          fill="none"
          stroke="#5EEAD4"
          strokeOpacity="0.22"
          strokeWidth="2.6"
          strokeLinecap="round"
          strokeLinejoin="round"
          strokeDasharray="180 1070"
          className="animate-ecgSlow"
        />
        {/* Pulso principal luminoso percorrendo os picos do ECG */}
        <path
          d={tracoEcg}
          fill="none"
          stroke="#D4EE8B"
          strokeOpacity="0.62"
          strokeWidth="3.2"
          strokeLinecap="round"
          strokeLinejoin="round"
          strokeDasharray="240 1010"
          className="animate-ecg"
          style={{ filter: 'drop-shadow(0 0 6px rgba(212, 238, 139, 0.55))' }}
        />
      </svg>

      <main className="relative z-10 flex flex-1 items-center justify-center px-4 py-8">
        {children}
      </main>

      <footer className="relative z-10 pb-4 text-center text-[11px] text-teal-100/80">
        +saúde · Sistema Integrado de Prontuário Eletrônico
      </footer>
    </div>
  );
};
