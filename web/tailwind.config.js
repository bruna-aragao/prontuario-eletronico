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
          bg: '#F4F7F6',
        },
      },
      fontFamily: {
        sans: ['Inter', 'system-ui', '-apple-system', 'Segoe UI', 'sans-serif'],
      },
      keyframes: {
        ecgPulse: {
          '0%': { strokeDashoffset: '420' },
          '100%': { strokeDashoffset: '0' },
        },
        fadeInUp: {
          '0%': { opacity: '0', transform: 'translateY(10px)' },
          '100%': { opacity: '1', transform: 'translateY(0)' },
        },
      },
      animation: {
        ecg: 'ecgPulse 2.8s linear infinite',
        fadeInUp: 'fadeInUp 0.25s ease-out',
      },
    },
  },
  plugins: [],
};
