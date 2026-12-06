import { createContext, useCallback, useContext, useMemo, useState } from 'react';
import { limparSessao, lerSessao, salvarSessao } from './sessao';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [sessao, setSessao] = useState(lerSessao);

  const entrar = useCallback((dadosLogin) => {
    salvarSessao(dadosLogin);
    setSessao(lerSessao());
  }, []);

  const sair = useCallback(() => {
    limparSessao();
    setSessao(null);
  }, []);

  const valor = useMemo(() => ({ sessao, entrar, sair }), [sessao, entrar, sair]);
  return <AuthContext.Provider value={valor}>{children}</AuthContext.Provider>;
}

/** { sessao, entrar, sair } — sessao = { token, usuarioId, nome, perfil } ou null. */
export function useAuth() {
  return useContext(AuthContext);
}
