import { Navigate, Outlet } from 'react-router-dom';
import { useAuth } from '../auth/AuthContext';
import { paginaInicial } from '../auth/sessao';

/**
 * Libera as rotas filhas só para quem está logado com o perfil pedido.
 * Sem login → /login. Perfil errado → página inicial do próprio perfil.
 * (A proteção de verdade está no backend; aqui é só para a navegação.)
 */
export default function RotaProtegida({ perfil }) {
  const { sessao } = useAuth();
  if (!sessao) return <Navigate to="/login" replace />;
  if (perfil && sessao.perfil !== perfil) return <Navigate to={paginaInicial(sessao.perfil)} replace />;
  return <Outlet />;
}
