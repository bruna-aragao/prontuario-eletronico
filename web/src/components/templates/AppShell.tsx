import React, { useState } from 'react';
import {
  ClipboardList,
  LogOut,
  MonitorPlay,
  Shield,
  Stethoscope,
  UserCircle2,
  UserCog,
} from 'lucide-react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { useAuth } from '../../contexts/AuthContext';
import { NotificationBell } from '../molecules/NotificationBell';
import { PerfilSecurityModal } from '../organisms/PerfilSecurityModal';
import { Badge } from '../atoms/Badge';
import { iniciaisNome } from '../../utils/formatters';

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
      { to: '/medico', label: 'Consultório Médico', icon: <Stethoscope className="h-4 w-4" /> },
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

  return (
    <div className="min-h-screen bg-[#F4F7F6] text-slate-800">
      <div className="no-print h-1 w-full bg-[#D4EE8B]" />
      <header className="no-print sticky top-0 z-20 border-b border-[#08474D]/40 bg-[#0D5C63] text-white shadow-sm">
        <div className="mx-auto flex max-w-7xl flex-wrap items-center justify-between gap-3 px-4 py-2.5 sm:px-6">
          <div className="flex items-center gap-3">
            <div className="flex h-9 w-9 items-center justify-center rounded-lg bg-[#08474D] border border-white/15">
              <svg viewBox="0 0 32 32" className="h-5 w-5">
                <rect x="13" y="5" width="6" height="22" rx="1.5" fill="#D4EE8B" />
                <rect x="5" y="13" width="22" height="6" rx="1.5" fill="#D4EE8B" />
              </svg>
            </div>
            <div>
              <div className="flex items-center gap-2">
                <span className="text-base font-bold tracking-tight">VidaPlus</span>
                <Badge tone="lime" className="!py-0 text-[10px]">
                  {user.perfil}
                </Badge>
              </div>
              <p className="text-[11px] text-teal-100">
                {nomeUsuario}
                {user.especialidade ? ` · ${user.especialidade}` : ''}
                {user.registroProfissional ? ` (${user.registroProfissional})` : ''}
              </p>
            </div>
          </div>

          <nav className="flex flex-wrap items-center gap-1">
            {navItems.map((item) => {
              const ativo = location.pathname === item.to;
              return (
                <Link
                  key={item.to}
                  to={item.to}
                  className={`inline-flex items-center gap-1.5 rounded-lg px-3 py-1.5 text-xs font-semibold transition ${
                    ativo
                      ? 'bg-[#D4EE8B] text-[#08474D] shadow-sm'
                      : 'text-teal-50 hover:bg-[#08474D]'
                  }`}
                >
                  {item.icon}
                  {item.label}
                </Link>
              );
            })}
          </nav>

          <div className="flex items-center gap-2">
            <NotificationBell />
            <button
              type="button"
              onClick={() => setPerfilOpen(true)}
              className="inline-flex items-center gap-2 rounded-lg border border-white/20 bg-[#08474D] px-2.5 py-1.5 text-xs font-medium text-white transition hover:bg-[#06363b]"
            >
              <span className="flex h-6 w-6 items-center justify-center rounded-full bg-[#D4EE8B] text-[10px] font-bold text-[#08474D]">
                {iniciaisNome(nomeUsuario)}
              </span>
              <UserCog className="h-3.5 w-3.5 sm:hidden" />
              <span className="hidden sm:inline">Minha Conta</span>
            </button>
            <button
              type="button"
              onClick={() => {
                logout();
                navigate('/login');
              }}
              className="inline-flex items-center gap-1.5 rounded-lg border border-white/15 bg-transparent px-2.5 py-1.5 text-xs font-semibold text-teal-100 transition hover:bg-red-700 hover:border-red-700 hover:text-white"
            >
              <LogOut className="h-3.5 w-3.5" />
              <span className="hidden sm:inline">Sair</span>
            </button>
          </div>
        </div>
      </header>

      <main className="mx-auto max-w-7xl px-4 py-6 sm:px-6">{children}</main>

      <PerfilSecurityModal open={perfilOpen} onClose={() => setPerfilOpen(false)} />
    </div>
  );
};
