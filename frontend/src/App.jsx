import { Navigate, Route, Routes } from 'react-router-dom';
import { useAuth } from './auth/AuthContext';
import { paginaInicial } from './auth/sessao';
import Layout from './components/Layout';
import RotaProtegida from './components/RotaProtegida';
import Login from './pages/Login';
import { rotasNotificacoesAdmin } from './pages/admin/rotasNotificacoes';
import MinhasNotificacoes from './pages/proprietario/MinhasNotificacoes';
import DetalheProprietario from './pages/proprietario/DetalheProprietario';

/**
 * Rotas da aplicação.
 *
 *  /login                              público
 *  /admin/notificacoes[/nova|/:id]     ADMIN        (telas do Integrante 2)
 *  /proprietario/notificacoes[/:id]    PROPRIETARIO (telas do Integrante 3)
 */
export default function App() {
  const { sessao } = useAuth();
  const inicio = sessao ? paginaInicial(sessao.perfil) : '/login';

  return (
    <Routes>
      <Route path="/login" element={sessao ? <Navigate to={inicio} replace /> : <Login />} />

      <Route element={<Layout />}>
        {/* Área do síndico */}
        <Route element={<RotaProtegida perfil="ADMIN" />}>
          <Route path="/admin" element={<Navigate to="/admin/notificacoes" replace />} />
          {rotasNotificacoesAdmin}
        </Route>

        {/* Área do proprietário */}
        <Route element={<RotaProtegida perfil="PROPRIETARIO" />}>
          <Route path="/proprietario" element={<Navigate to="/proprietario/notificacoes" replace />} />
          <Route path="/proprietario/notificacoes" element={<MinhasNotificacoes />} />
          <Route path="/proprietario/notificacoes/:id" element={<DetalheProprietario />} />
        </Route>
      </Route>

      <Route path="*" element={<Navigate to={inicio} replace />} />
    </Routes>
  );
}
