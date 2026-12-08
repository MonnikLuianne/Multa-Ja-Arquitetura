import { useEffect, useState } from 'react';
import { Link, useLocation, useSearchParams } from 'react-router-dom';
import StatusBadge from '../../components/StatusBadge';
import { listarNotificacoes, listarUnidades } from '../../services/notificacaoApi';
import { STATUS_NOTIFICACAO, formatarData, formatarDataHora } from '../../utils/formatacao';
import './admin.css';

/**
 * RF-A03: listagem de notificações do síndico, com filtro por unidade e por status.
 * Os filtros ficam na URL (?unidadeId=&status=), então voltar do detalhe mantém a busca.
 */
export default function NotificacoesAdmin() {
  const [searchParams, setSearchParams] = useSearchParams();
  const unidadeId = searchParams.get('unidadeId') || '';
  const status = searchParams.get('status') || '';
  const location = useLocation();

  const [unidades, setUnidades] = useState([]);
  const [notificacoes, setNotificacoes] = useState([]);
  const [carregando, setCarregando] = useState(true);
  const [erro, setErro] = useState('');

  useEffect(() => {
    listarUnidades()
      .then(setUnidades)
      .catch((e) => setErro(e.message));
  }, []);

  useEffect(() => {
    let ativo = true;
    setCarregando(true);
    setErro('');
    listarNotificacoes({ unidadeId, status })
      .then((dados) => ativo && setNotificacoes(dados))
      .catch((e) => ativo && setErro(e.message))
      .finally(() => ativo && setCarregando(false));
    return () => {
      ativo = false;
    };
  }, [unidadeId, status]);

  function alterarFiltro(campo, valor) {
    const novos = new URLSearchParams(searchParams);
    if (valor) novos.set(campo, valor);
    else novos.delete(campo);
    setSearchParams(novos);
  }

  return (
    <div className="admin-pagina">
      <div className="admin-cabecalho">
        <h1>Notificações</h1>
        <Link to="/admin/notificacoes/nova" className="botao botao-primario">
          + Nova notificação
        </Link>
      </div>

      {location.state?.mensagem && <div className="alerta alerta-sucesso">{location.state.mensagem}</div>}

      <div className="filtros">
        <label>
          Unidade
          <select value={unidadeId} onChange={(e) => alterarFiltro('unidadeId', e.target.value)}>
            <option value="">Todas</option>
            {unidades.map((u) => (
              <option key={u.id} value={u.id}>
                {u.identificacao}
              </option>
            ))}
          </select>
        </label>
        <label>
          Status
          <select value={status} onChange={(e) => alterarFiltro('status', e.target.value)}>
            <option value="">Todos</option>
            {Object.entries(STATUS_NOTIFICACAO).map(([valor, rotulo]) => (
              <option key={valor} value={valor}>
                {rotulo}
              </option>
            ))}
          </select>
        </label>
        {(unidadeId || status) && (
          <button type="button" className="botao botao-link" onClick={() => setSearchParams({})}>
            Limpar filtros
          </button>
        )}
      </div>

      {erro && <div className="alerta alerta-erro">{erro}</div>}

      {carregando ? (
        <p className="texto-suave">Carregando...</p>
      ) : notificacoes.length === 0 ? (
        <p className="texto-suave">Nenhuma notificação encontrada.</p>
      ) : (
        <table className="tabela">
          <thead>
            <tr>
              <th>#</th>
              <th>Unidade</th>
              <th>Infração</th>
              <th>Data da infração</th>
              <th>Registrada em</th>
              <th>Status</th>
              <th>Contestação</th>
              <th></th>
            </tr>
          </thead>
          <tbody>
            {notificacoes.map((n) => (
              <tr key={n.id}>
                <td>{n.id}</td>
                <td>{n.unidade.identificacao}</td>
                <td>{n.tipoInfracaoDescricao}</td>
                <td>{formatarData(n.dataInfracao)}</td>
                <td>{formatarDataHora(n.dataRegistro)}</td>
                <td>
                  <StatusBadge status={n.status} />
                </td>
                <td>
                  {/* RF-A03: indicação de contestação aberta (aguardando a análise do síndico) */}
                  {n.status === 'CONTESTADA' ? (
                    <span className="contestacao-aberta">● Aberta</span>
                  ) : (
                    <span className="texto-suave">—</span>
                  )}
                </td>
                <td>
                  <Link to={`/admin/notificacoes/${n.id}`}>Ver detalhes</Link>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </div>
  );
}
