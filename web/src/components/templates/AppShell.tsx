import React, { useState } from 'react';
import {
  Activity,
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
      { to: '/painel-chamada', label: 'Painel TV (Voz)', icon: <MonitorPlay className="h-4 w-4" /> },
    );
  } else if (user.perfil === 'RECEPCAO') {
    navItems.push(
      { to: '/recepcao', label: 'Recepção & Triagem', icon: <ClipboardList className="h-4 w-4" /> },
      { to: '/painel-chamada', label: 'Painel TV (Voz)', icon: <MonitorPlay className="h-4 w-4" /> },
    );
  } else if (user.perfil === 'MEDICO') {
    navItems.push(
      { to: '/medico', label: 'Meu Consultório', icon: <Stethoscope className="h-4 w-4" /> },
      { to: '/painel-chamada', label: 'Painel TV', icon: <MonitorPlay className="h-4 w-4" /> },
    );
  } else {
    navItems.push({ to: '/paciente', label: 'Portal do Paciente', icon: <UserCircle2 className="h-4 w-4" /> });
  }

  return (
    <div className="min-h-screen bg-[#F4F7F6] text-slate-800">
      <header className="no-print sticky top-0 z-20 border-b border-[#08474D]/30 bg-[#0D5C63] text-white shadow-md">
        <div className="mx-auto flex max-w-7xl flex-wrap items-center justify-between gap-3 px-4 py-3 sm:px-6">
          <div className="flex items-center gap-3">
            <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-[#D4EE8B] text-[#08474D] shadow-sm">
              <Activity className="h-6 w-6" />
            </div>
            <div>
              <div className="flex items-center gap-2">
                <span className="text-base font-bold tracking-tight">VidaPlus</span>
                <Badge tone="lime" className="!py-0.5 text-[10px]">
                  {user.perfil}
                </Badge>
              </div>
              <p className="text-xs text-teal-100">
                {user.nomeExibicao || user.login}
                {user.especialidade ? ` · ${user.especialidade}` : ''}
              </p>
            </div>
          </div>

          <nav className="flex flex-wrap items-center gap-1.5">
            {navItems.map((item) => {
              const ativo = location.pathname === item.to;
              return (
                <Link
                  key={item.to}
                  to={item.to}
                  className={`inline-flex items-center gap-1.5 rounded-xl px-3 py-2 text-xs font-semibold transition ${
                    ativo
                      ? 'bg-[#D4EE8B] text-[#08474D] shadow-sm'
                      : 'text-teal-50 hover:bg-white/10'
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
              className="inline-flex items-center gap-1.5 rounded-xl border border-white/15 bg-white/10 px-3 py-2 text-xs font-medium text-white transition hover:bg-white/20"
            >
              <UserCog className="h-4 w-4" />
              <span className="hidden sm:inline">Perfil & Senha</span>
            </button>
            <button
              type="button"
              onClick={() => {
                logout();
                navigate('/login');
              }}
              className="inline-flex items-center gap-1.5 rounded-xl bg-[#08474D] px-3 py-2 text-xs font-semibold text-teal-100 transition hover:bg-red-700 hover:text-white"
            >
              <LogOut className="h-4 w-4" />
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
