import React, { useState } from 'react';
import {
  ClipboardList,
  LogOut,
  MonitorPlay,
  Shield,
  Stethoscope,
  UserCircle2,
} from 'lucide-react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { useAuth } from '../../contexts/AuthContext';
import { NotificationBell } from '../molecules/NotificationBell';
import { PerfilSecurityModal } from '../organisms/PerfilSecurityModal';
import { iniciaisNome } from '../../utils/formatters';

const ROTULO_PERFIL: Record<string, string> = {
  ADMIN: 'Administração',
  RECEPCAO: 'Recepção',
  MEDICO: 'Corpo Clínico',
  PACIENTE: 'Paciente',
};

/**
 * Moldura principal das páginas autenticadas do sistema +saúde.
 * Segue o padrão limpo de prontuários clínicos modernos: barra branca em linha única
 * com marca tipográfica sem caixa artificial, navegação com indicador inferior ativo
 * e identificação do profissional agrupada à direita.
 */
export const AppShell: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const { user, logout } = useAuth();
  const location = useLocation();
  const navigate = useNavigate();
  const [perfilOpen, setPerfilOpen] = useState(false);

  if (!user) return null;

  const navItems: Array<{ to: string; label: string; icon: React.ReactNode }> = [];
  if (user.perfil === 'ADMIN') {
    navItems.push(
      { to: '/admin', label: 'Administração', icon: <Shield className="h-4 w-4" /> },
      { to: '/recepcao', label: 'Recepção & Triagem', icon: <ClipboardList className="h-4 w-4" /> },
      { to: '/medico', label: 'Consultório', icon: <Stethoscope className="h-4 w-4" /> },
      { to: '/painel-chamada', label: 'Painel de Chamada', icon: <MonitorPlay className="h-4 w-4" /> },
    );
  } else if (user.perfil === 'RECEPCAO') {
    navItems.push(
      { to: '/recepcao', label: 'Recepção & Triagem', icon: <ClipboardList className="h-4 w-4" /> },
      { to: '/painel-chamada', label: 'Painel de Chamada', icon: <MonitorPlay className="h-4 w-4" /> },
    );
  } else if (user.perfil === 'MEDICO') {
    navItems.push(
      { to: '/medico', label: 'Meu Consultório', icon: <Stethoscope className="h-4 w-4" /> },
      { to: '/painel-chamada', label: 'Painel de Chamada', icon: <MonitorPlay className="h-4 w-4" /> },
    );
  } else {
    navItems.push({ to: '/paciente', label: 'Portal do Paciente', icon: <UserCircle2 className="h-4 w-4" /> });
  }

  const nomeUsuario = user.nomeExibicao || user.login;
  const subtituloPerfil =
    user.especialidade || user.registroProfissional
      ? [user.especialidade, user.registroProfissional].filter(Boolean).join(' · ')
      : ROTULO_PERFIL[user.perfil] || user.perfil;
  const rotaInicial = navItems[0]?.to ?? '/';

  return (
    <div className="min-h-screen bg-[#F4F7F6] text-slate-800">
      {/* Linha institucional no topo para conectar identidade ao tema verde-petróleo */}
      <div className="no-print h-[3px] w-full bg-[#0D5C63]" />

      <header className="no-print sticky top-0 z-20 border-b border-slate-200 bg-white">
        <div className="mx-auto flex max-w-7xl flex-wrap items-center justify-between gap-3 px-4 sm:px-6">
          <div className="flex items-center gap-5">
            {/* Marca tipográfica limpa sem ícone aprisionado em caixa */}
            <Link
              to={rotaInicial}
              className="tap-feedback flex h-14 items-center gap-1 text-slate-900 hover:opacity-85"
              title="Início — +saúde"
            >
              <svg viewBox="0 0 20 20" className="h-5 w-5 shrink-0" aria-hidden="true">
                <rect x="8" y="2" width="4" height="16" rx="1" fill="#0D5C63" />
                <rect x="2" y="8" width="16" height="4" rx="1" fill="#0D5C63" />
              </svg>
              <span className="text-[20px] font-bold tracking-[-0.03em] text-[#08474D]">saúde</span>
            </Link>

            <div className="hidden h-5 w-px bg-slate-200 md:block" />

            <nav className="hidden md:flex items-center gap-1" aria-label="Navegação principal">
              {navItems.map((item) => {
                const ativo = location.pathname === item.to;
                return (
                  <Link
                    key={item.to}
                    to={item.to}
                    className={`tap-feedback relative inline-flex h-14 items-center gap-1.5 px-3 text-[13px] ${
                      ativo
                        ? 'font-semibold text-[#0D5C63]'
                        : 'font-medium text-slate-600 hover:text-slate-900'
                    }`}
                  >
                    {item.icon}
                    <span>{item.label}</span>
                    {ativo && (
                      <span className="absolute inset-x-2 bottom-0 h-[2.5px] rounded-t-full bg-[#0D5C63]" />
                    )}
                  </Link>
                );
              })}
            </nav>
          </div>

          <div className="flex h-14 items-center gap-2.5">
            <NotificationBell />

            <button
              type="button"
              onClick={() => setPerfilOpen(true)}
              className="tap-feedback flex items-center gap-2.5 rounded-lg border border-slate-200 bg-slate-50/70 px-2.5 py-1.5 text-left hover:border-slate-300 hover:bg-slate-100"
              title="Abrir dados da minha conta e senha"
            >
              <span className="flex h-7 w-7 shrink-0 items-center justify-center rounded-full bg-[#0D5C63] text-[11px] font-bold text-white">
                {iniciaisNome(nomeUsuario)}
              </span>
              <span className="hidden sm:block leading-tight">
                <span className="block max-w-[160px] truncate text-xs font-semibold text-slate-800">
                  {nomeUsuario}
                </span>
                <span className="block max-w-[160px] truncate text-[10px] text-slate-500">
                  {subtituloPerfil}
                </span>
              </span>
            </button>

            <button
              type="button"
              onClick={() => {
                logout();
                navigate('/login');
              }}
              className="tap-feedback inline-flex h-9 items-center gap-1.5 rounded-lg border border-slate-200 bg-white px-2.5 text-xs font-medium text-slate-600 hover:border-red-200 hover:bg-red-50 hover:text-red-700"
              title="Encerrar sessão"
            >
              <LogOut className="h-3.5 w-3.5" />
              <span className="hidden sm:inline">Sair</span>
            </button>
          </div>
        </div>

        {/* Barra secundária compacta apenas em telas pequenas (< md) */}
        <nav className="flex gap-1 overflow-x-auto border-t border-slate-100 px-4 py-1.5 md:hidden">
          {navItems.map((item) => {
            const ativo = location.pathname === item.to;
            return (
              <Link
                key={item.to}
                to={item.to}
                className={`tap-feedback inline-flex shrink-0 items-center gap-1.5 rounded-lg px-2.5 py-1.5 text-xs ${
                  ativo
                    ? 'bg-[#E6F2F3] font-semibold text-[#08474D]'
                    : 'font-medium text-slate-600 hover:bg-slate-100'
                }`}
              >
                {item.icon}
                {item.label}
              </Link>
            );
          })}
        </nav>
      </header>

      <main key={location.pathname} className="animate-tabEnter mx-auto max-w-7xl px-4 py-6 sm:px-6">
        {children}
      </main>

      <PerfilSecurityModal open={perfilOpen} onClose={() => setPerfilOpen(false)} />
    </div>
  );
};
