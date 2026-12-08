import { Route } from 'react-router-dom';
import ResponderContestacao from '../../components/ResponderContestacao';
import DetalheNotificacao from './DetalheNotificacao';
import NotificacoesAdmin from './NotificacoesAdmin';
import NovaNotificacao from './NovaNotificacao';

/**
 * Rotas das telas de notificação do síndico. Para ligar no roteador da base do frontend,
 * dentro da área protegida do perfil ADMIN:
 *
 *   import { rotasNotificacoesAdmin } from './pages/admin/rotasNotificacoes';
 *   <Route path="/admin" element={<RotaAdmin />}>{rotasNotificacoesAdmin}</Route>
 *
 * Os caminhos são absolutos (/admin/notificacoes...), então também funcionam fora de um
 * <Route> pai.
 */
export const rotasNotificacoesAdmin = [
  <Route key="lista" path="/admin/notificacoes" element={<NotificacoesAdmin />} />,
  <Route key="nova" path="/admin/notificacoes/nova" element={<NovaNotificacao />} />,
  <Route
    key="detalhe"
    path="/admin/notificacoes/:id"
    // Integrante 3: botões de aceitar/rejeitar a contestação (RF-A05)
    element={<DetalheNotificacao acoesContestacao={(props) => <ResponderContestacao {...props} />} />}
  />,
];
