import React, { useEffect, useRef, useState } from 'react';
import {
  ClipboardList,
  LayoutDashboard,
  MonitorPlay,
  Shield,
  Stethoscope,
  UserCircle2,
} from 'lucide-react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { useAuth } from '../../contexts/AuthContext';
import { NotificationBell } from '../molecules/NotificationBell';
import { PerfilSecurityModal } from '../organisms/PerfilSecurityModal';
import { formatarPerfil, iniciaisNome } from '../../utils/formatters';

/**
 * Moldura principal das páginas autenticadas do sistema +saúde.
 * Mantém o lado esquerdo limpo com a marca +saúde e links por perfil,
 * e organiza o lado direito com sino minimalista + menu unificado de conta e saída.
 */
export const AppShell: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const { user, logout } = useAuth();
  const location = useLocation();
  const navigate = useNavigate();

  const [menuContaOpen, setMenuContaOpen] = useState(false);
  const [perfilOpen, setPerfilOpen] = useState(false);
  const [perfilAba, setPerfilAba] = useState<'PERFIL' | 'SENHA'>('PERFIL');
  const menuContaRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    if (!menuContaOpen) return;
    const handleOutside = (e: MouseEvent) => {
      if (menuContaRef.current && !menuContaRef.current.contains(e.target as Node)) {
        setMenuContaOpen(false);
      }
    };
    const handleEsc = (e: KeyboardEvent) => {
      if (e.key === 'Escape') setMenuContaOpen(false);
    };
    document.addEventListener('mousedown', handleOutside);
    window.addEventListener('keydown', handleEsc);
    return () => {
      document.removeEventListener('mousedown', handleOutside);
      window.removeEventListener('keydown', handleEsc);
    };
  }, [menuContaOpen]);

  if (!user) return null;

  const navItems: Array<{ to: string; label: string; icon: React.ReactNode }> = [];
  if (user.perfil === 'ADMIN') {
    navItems.push(
      { to: '/inicio', label: 'Início', icon: <LayoutDashboard className="h-4 w-4" /> },
      { to: '/admin', label: 'Administração', icon: <Shield className="h-4 w-4" /> },
      { to: '/recepcao', label: 'Recepção & Triagem', icon: <ClipboardList className="h-4 w-4" /> },
      { to: '/medico', label: 'Consultório', icon: <Stethoscope className="h-4 w-4" /> },
      { to: '/painel-chamada', label: 'Painel de Chamada', icon: <MonitorPlay className="h-4 w-4" /> },
    );
  } else if (user.perfil === 'RECEPCAO') {
    navItems.push(
      { to: '/inicio', label: 'Início', icon: <LayoutDashboard className="h-4 w-4" /> },
      { to: '/recepcao', label: 'Recepção & Triagem', icon: <ClipboardList className="h-4 w-4" /> },
      { to: '/painel-chamada', label: 'Painel de Chamada', icon: <MonitorPlay className="h-4 w-4" /> },
    );
  } else if (user.perfil === 'MEDICO') {
    navItems.push(
      { to: '/inicio', label: 'Início', icon: <LayoutDashboard className="h-4 w-4" /> },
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
      : formatarPerfil(user.perfil);
  const rotaInicial = navItems[0]?.to ?? '/';

  const abrirModalConta = (aba: 'PERFIL' | 'SENHA') => {
    setMenuContaOpen(false);
    setPerfilAba(aba);
    setPerfilOpen(true);
  };

  return (
    <div className="min-h-screen bg-[#F4F7F6] text-slate-800">
      {/* Linha institucional no topo para conectar identidade ao tema verde-petróleo */}
      <div className="no-print h-[3px] w-full bg-[#0D5C63]" />

      <header className="no-print sticky top-0 z-20 border-b border-slate-200 bg-white">
        <div className="mx-auto flex max-w-7xl flex-wrap items-center justify-between gap-3 px-4 sm:px-6">
          {/* Lado esquerdo mantido intacto */}
          <div className="flex items-center gap-5">
            <Link
              to={rotaInicial}
              className="nav-interactive tap-feedback flex h-14 items-center gap-1 text-slate-900 hover:opacity-85"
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
                    className={`nav-interactive tap-feedback relative inline-flex h-14 items-center gap-1.5 px-3 text-[13px] ${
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

          {/* Novo lado direito inspirado em SaaS clínicos modernos: sino minimalista + dropdown unificado de perfil */}
          <div className="flex h-14 items-center gap-2">
            <NotificationBell onBeforeOpen={() => setMenuContaOpen(false)} />

            <div className="hidden h-5 w-px bg-slate-200 sm:block" />

            <div className="relative" ref={menuContaRef}>
              <button
                type="button"
                onClick={() => setMenuContaOpen((v) => !v)}
                aria-expanded={menuContaOpen}
                aria-label="Menu da conta"
                className={`flex items-center gap-2.5 rounded-full sm:rounded-xl px-1.5 py-1 hover:bg-slate-100 ${
                  menuContaOpen ? 'bg-slate-100' : ''
                }`}
              >
                <div className="relative shrink-0">
                  <span className="flex h-8 w-8 items-center justify-center rounded-full bg-[#0D5C63] text-[11px] font-bold text-white ring-2 ring-[#0D5C63]/15">
                    {iniciaisNome(nomeUsuario)}
                  </span>
                  <span
                    className="absolute bottom-0 right-0 h-2.5 w-2.5 rounded-full bg-emerald-500 ring-2 ring-white"
                    title="Sessão ativa"
                  />
                </div>
                <span className="hidden sm:block text-left leading-tight">
                  <span className="block max-w-[155px] truncate text-xs font-semibold text-slate-800">
                    {nomeUsuario}
                  </span>
                  <span className="block max-w-[155px] truncate text-[10px] font-medium text-slate-500">
                    {subtituloPerfil}
                  </span>
                </span>
                <i
                  className={`bi bi-chevron-down hidden sm:inline-block text-[11px] text-slate-400 transition-transform duration-150 ${
                    menuContaOpen ? 'rotate-180 text-[#0D5C63]' : ''
                  }`}
                  aria-hidden="true"
                />
              </button>

              {menuContaOpen && (
                <div className="animate-dropdownOpen absolute right-0 z-40 mt-2 w-64 overflow-hidden rounded-2xl bg-white py-1.5 shadow-2xl ring-1 ring-slate-900/10">
                  <div className="border-b border-slate-100 px-4 py-3">
                    <div className="flex items-center justify-between gap-2">
                      <p className="truncate text-xs font-bold text-slate-900">{nomeUsuario}</p>
                      <span className="shrink-0 rounded-full bg-[#E6F2F3] px-2 py-0.5 text-[10px] font-semibold text-[#08474D]">
                        {formatarPerfil(user.perfil)}
                      </span>
                    </div>
                    <p className="mt-0.5 truncate text-[11px] text-slate-500">@{user.login}</p>
                    {user.email && (
                      <p className="mt-0.5 truncate text-[11px] text-slate-400">{user.email}</p>
                    )}
                  </div>

                  <div className="py-1">
                    <button
                      type="button"
                      onClick={() => abrirModalConta('PERFIL')}
                      className="flex w-full items-center gap-2.5 px-4 py-2 text-left text-xs font-medium text-slate-700 hover:bg-slate-50 hover:text-[#0D5C63]"
                    >
                      <i className="bi bi-person-vcard text-sm text-slate-400" aria-hidden="true" />
                      Meus Dados Cadastrais
                    </button>
                    <button
                      type="button"
                      onClick={() => abrirModalConta('SENHA')}
                      className="flex w-full items-center gap-2.5 px-4 py-2 text-left text-xs font-medium text-slate-700 hover:bg-slate-50 hover:text-[#0D5C63]"
                    >
                      <i className="bi bi-shield-lock text-sm text-slate-400" aria-hidden="true" />
                      Segurança e Senha
                    </button>
                  </div>

                  <div className="border-t border-slate-100 pt-1">
                    <button
                      type="button"
                      onClick={() => {
                        setMenuContaOpen(false);
                        logout();
                        navigate('/login');
                      }}
                      className="flex w-full items-center gap-2.5 px-4 py-2 text-left text-xs font-semibold text-red-600 hover:bg-red-50"
                    >
                      <i className="bi bi-box-arrow-right text-sm text-red-500" aria-hidden="true" />
                      Sair da conta
                    </button>
                  </div>
                </div>
              )}
            </div>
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
                className={`nav-interactive tap-feedback inline-flex shrink-0 items-center gap-1.5 rounded-lg px-2.5 py-1.5 text-xs ${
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

      <PerfilSecurityModal
        open={perfilOpen}
        onClose={() => setPerfilOpen(false)}
        initialTab={perfilAba}
      />
    </div>
  );
};
