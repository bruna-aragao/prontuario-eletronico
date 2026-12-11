/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{js,ts,jsx,tsx}'],
  theme: {
    extend: {
      colors: {
        teal: {
          brand: '#0D5C63',
          deep: '#08474D',
          soft: '#E6F2F3',
        },
        lime: {
          brand: '#D4EE8B',
          soft: '#F0F9D8',
        },
        surface: {
          bg: '#F6F8F8',
        },
      },
      fontFamily: {
        sans: ['"IBM Plex Sans"', 'system-ui', '-apple-system', 'Segoe UI', 'sans-serif'],
        mono: ['"IBM Plex Mono"', 'ui-monospace', 'SFMono-Regular', 'monospace'],
      },
      keyframes: {
        ecgSweep: {
          '0%': { strokeDashoffset: '1250' },
          '100%': { strokeDashoffset: '-1250' },
        },
        ecgLoadingDash: {
          '0%': { strokeDashoffset: '340' },
          '100%': { strokeDashoffset: '-340' },
        },
        fadeIn: {
          '0%': { opacity: '0' },
          '100%': { opacity: '1' },
        },
        fadeOut: {
          '0%': { opacity: '1' },
          '100%': { opacity: '0' },
        },
        fadeInUp: {
          '0%': { opacity: '0', transform: 'translateY(8px)' },
          '100%': { opacity: '1', transform: 'translateY(0)' },
        },
        tabEnter: {
          '0%': { opacity: '0', transform: 'translateY(4px)' },
          '100%': { opacity: '1', transform: 'translateY(0)' },
        },
        popIn: {
          '0%': { opacity: '0', transform: 'scale(0.96)' },
          '100%': { opacity: '1', transform: 'scale(1)' },
        },
        modalScaleIn: {
          '0%': { opacity: '0', transform: 'scale(0.95) translateY(8px)' },
          '100%': { opacity: '1', transform: 'scale(1) translateY(0)' },
        },
        scaleOut: {
          '0%': { opacity: '1', transform: 'scale(1)' },
          '100%': { opacity: '0', transform: 'scale(0.96)' },
        },
        dropdownOpen: {
          '0%': { opacity: '0', transform: 'translateY(-4px) scale(0.96)' },
          '100%': { opacity: '1', transform: 'translateY(0) scale(1)' },
        },
        softHighlight: {
          '0%': { boxShadow: '0 0 0 0 rgba(13, 92, 99, 0.32)' },
          '70%': { boxShadow: '0 0 0 8px rgba(13, 92, 99, 0)' },
          '100%': { boxShadow: '0 0 0 0 rgba(13, 92, 99, 0)' },
        },
      },
      animation: {
        ecg: 'ecgSweep 3.8s linear infinite',
        ecgSlow: 'ecgSweep 6.4s linear infinite',
        ecgLoader: 'ecgLoadingDash 1.9s linear infinite',
        fadeIn: 'fadeIn 180ms ease-out both',
        fadeOut: 'fadeOut 160ms ease-in both',
        fadeInUp: 'fadeInUp 0.22s cubic-bezier(0.16, 1, 0.3, 1) both',
        tabEnter: 'tabEnter 180ms ease-out both',
        popIn: 'popIn 160ms cubic-bezier(0.16, 1, 0.3, 1) both',
        modalScaleIn: 'modalScaleIn 220ms cubic-bezier(0.16, 1, 0.3, 1) both',
        scaleOut: 'scaleOut 160ms ease-in both',
        dropdownOpen: 'dropdownOpen 160ms cubic-bezier(0.16, 1, 0.3, 1) both',
        softHighlight: 'softHighlight 1.6s ease-out infinite',
      },
    },
  },
  plugins: [],
};
