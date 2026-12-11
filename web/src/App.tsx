import React from 'react';
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { AuthProvider, useAuth } from './contexts/AuthContext';
import type { PerfilUsuario } from './types';
import { LoginPage, rotaInicialPerfil } from './pages/LoginPage';
import { TrocarSenhaPage } from './pages/TrocarSenhaPage';
import { RecepcaoPage } from './pages/RecepcaoPage';
import { PainelChamadaPage } from './pages/PainelChamadaPage';
import { MedicoPage } from './pages/MedicoPage';
import { PacientePage } from './pages/PacientePage';
import { AdminPage } from './pages/AdminPage';

/**
 * Componente de proteção de rotas.
 * Redireciona para /login se não houver sessão ativa, para /trocar-senha se o usuário
 * ainda estiver usando senha provisória, ou para sua página inicial se o perfil não tiver permissão.
 */
const ProtectedRoute: React.FC<{
  perfisPermitidos?: PerfilUsuario[];
  children: React.ReactElement;
}> = ({ perfisPermitidos, children }) => {
  const { user, loading } = useAuth();
  if (loading) {
    return (
      <div className="flex min-h-screen items-center justify-center bg-[#F4F7F6] text-sm font-medium text-[#0D5C63]">
        Carregando sessão segura...
      </div>
    );
  }
  if (!user) return <Navigate to="/login" replace />;
  if (user.precisaTrocarSenha) return <Navigate to="/trocar-senha" replace />;
  if (perfisPermitidos && !perfisPermitidos.includes(user.perfil)) {
    return <Navigate to={rotaInicialPerfil(user.perfil)} replace />;
  }
  return children;
};

const HomeRedirect: React.FC = () => {
  const { user, loading } = useAuth();
  if (loading) return null;
  if (!user) return <Navigate to="/login" replace />;
  if (user.precisaTrocarSenha) return <Navigate to="/trocar-senha" replace />;
  return <Navigate to={rotaInicialPerfil(user.perfil)} replace />;
};

const AppRoutes: React.FC = () => {
  const { user } = useAuth();
  return (
    <Routes>
      <Route path="/login" element={<LoginPage />} />
      <Route
        path="/trocar-senha"
        element={user ? <TrocarSenhaPage /> : <Navigate to="/login" replace />}
      />
      <Route
        path="/recepcao"
        element={
          <ProtectedRoute perfisPermitidos={['RECEPCAO', 'ADMIN']}>
            <RecepcaoPage />
          </ProtectedRoute>
        }
      />
      <Route
        path="/painel-chamada"
        element={
          <ProtectedRoute perfisPermitidos={['RECEPCAO', 'MEDICO', 'ADMIN']}>
            <PainelChamadaPage />
          </ProtectedRoute>
        }
      />
      <Route
        path="/medico"
        element={
          <ProtectedRoute perfisPermitidos={['MEDICO', 'ADMIN']}>
            <MedicoPage />
          </ProtectedRoute>
        }
      />
      <Route
        path="/paciente"
        element={
          <ProtectedRoute perfisPermitidos={['PACIENTE', 'ADMIN']}>
            <PacientePage />
          </ProtectedRoute>
        }
      />
      <Route
        path="/admin"
        element={
          <ProtectedRoute perfisPermitidos={['ADMIN']}>
            <AdminPage />
          </ProtectedRoute>
        }
      />
      <Route path="*" element={<HomeRedirect />} />
    </Routes>
  );
};

export const App: React.FC = () => (
  <BrowserRouter>
    <AuthProvider>
      <AppRoutes />
    </AuthProvider>
  </BrowserRouter>
);

export default App;
