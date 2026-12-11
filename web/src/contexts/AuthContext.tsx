import React, { createContext, useCallback, useContext, useEffect, useState } from 'react';
import { api, getToken, setToken } from '../services/api';
import type { MeResponse, MedicoResumo, TipoAcesso } from '../types';

/** Contrato de dados e ações expostos para toda a aplicação pelo contexto de autenticação. */
interface AuthContextValue {
  user: MeResponse | null;
  loading: boolean;
  medicos: MedicoResumo[];
  login: (login: string, senha: string, tipoAcesso?: TipoAcesso) => Promise<MeResponse>;
  logout: () => void;
  refreshMe: () => Promise<MeResponse | null>;
}

const AuthContext = createContext<AuthContextValue | null>(null);

/**
 * Provedor global responsável por manter o usuário autenticado,
 * restaurar a sessão ao recarregar a página e carregar a lista de médicos ativos.
 */
export const AuthProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const [user, setUser] = useState<MeResponse | null>(null);
  const [medicos, setMedicos] = useState<MedicoResumo[]>([]);
  const [loading, setLoading] = useState<boolean>(true);

  const carregarMedicos = useCallback(async () => {
    try {
      const lista = await api.listarMedicos();
      setMedicos(lista);
    } catch {
      setMedicos([]);
    }
  }, []);

  /** Consulta /me com o token salvo para validar se a sessão ainda é válida. */
  const refreshMe = useCallback(async (): Promise<MeResponse | null> => {
    const token = getToken();
    if (!token) {
      setUser(null);
      setLoading(false);
      return null;
    }
    try {
      const me = await api.me();
      setUser(me);
      if (!me.precisaTrocarSenha) {
        await carregarMedicos();
      }
      return me;
    } catch {
      setToken(null);
      setUser(null);
      return null;
    } finally {
      setLoading(false);
    }
  }, [carregarMedicos]);

  useEffect(() => {
    void refreshMe();
  }, [refreshMe]);

  /** Efetua login enviando o portal escolhido (Paciente ou Funcionário) e salva o JWT retornado. */
  const login = useCallback(
    async (username: string, senha: string, tipoAcesso?: TipoAcesso): Promise<MeResponse> => {
      const resp = await api.login(username, senha, tipoAcesso);
      setToken(resp.token);
      setUser(resp.usuario);
      if (!resp.usuario.precisaTrocarSenha) {
        await carregarMedicos();
      }
      return resp.usuario;
    },
    [carregarMedicos],
  );

  const logout = useCallback(() => {
    setToken(null);
    setUser(null);
    setMedicos([]);
  }, []);

  return (
    <AuthContext.Provider value={{ user, loading, medicos, login, logout, refreshMe }}>
      {children}
    </AuthContext.Provider>
  );
};

/** Hook auxiliar para acessar o usuário logado e funções de sessão em qualquer componente. */
export function useAuth(): AuthContextValue {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth deve ser utilizado dentro de AuthProvider');
  return ctx;
}
