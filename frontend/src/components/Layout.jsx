import { NavLink, Outlet, useNavigate } from 'react-router-dom';
import { useAuth } from '../auth/AuthContext';
import { paginaInicial } from '../auth/sessao';
import './Layout.css';

/** Cabeçalho com a marca, o menu do perfil, o nome do usuário e o botão Sair. */
export default function Layout() {
  const { sessao, sair } = useAuth();
  const navigate = useNavigate();
  const admin = sessao?.perfil === 'ADMIN';

  function sairDoSistema() {
    sair();
    navigate('/login', { replace: true });
  }

  return (
    <div className="layout">
      <header className="topo">
        <div className="topo-conteudo">
          <NavLink to={sessao ? paginaInicial(sessao.perfil) : '/login'} className="marca">
            Multa<span>Já</span>
          </NavLink>

          {sessao && (
            <nav className="menu">
              {admin ? (
                <>
                  <NavLink to="/admin/notificacoes" end>Notificações</NavLink>
                  <NavLink to="/admin/notificacoes/nova">Nova notificação</NavLink>
                </>
              ) : (
                <NavLink to="/proprietario/notificacoes">Minhas notificações</NavLink>
              )}
            </nav>
          )}

          {sessao && (
            <div className="usuario">
              <span className="usuario-nome">{sessao.nome}</span>
              <span className="usuario-perfil">{admin ? 'Administrador' : 'Proprietário'}</span>
              <button type="button" className="sair" onClick={sairDoSistema}>Sair</button>
            </div>
          )}
        </div>
      </header>

      <main>
        <Outlet />
      </main>
    </div>
  );
}
