import { useEffect, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import StatusBadge from '../../components/StatusBadge';
import { listarNotificacoes, listarUnidades } from '../../services/notificacaoApi';
import { STATUS_NOTIFICACAO, formatarData, formatarDataHora } from '../../utils/formatacao';
import '../admin/admin.css';
import './proprietario.css';

/** Frase curta sobre o que o proprietário ainda pode fazer com a notificação. */
function situacao(n) {
  if (n.contestavel) {
    return <span className="prazo-aberto">Pode contestar até {formatarDataHora(n.prazoContestacao)}</span>;
  }
  if (n.status === 'PENDENTE') return <span className="texto-suave">Prazo para contestar encerrado</span>;
  if (n.status === 'CONTESTADA') return <span className="texto-suave">Contestação em análise pelo síndico</span>;
  return <span className="texto-suave">Encerrada</span>;
}

/**
 * RF-P02: notificações das unidades do proprietário. O servidor já devolve só as dele
 * (o filtro pelo id do usuário é aplicado no notificacao-service). Os filtros ficam na URL.
 */
export default function MinhasNotificacoes() {
  const [searchParams, setSearchParams] = useSearchParams();
  const unidadeId = searchParams.get('unidadeId') || '';
  const status = searchParams.get('status') || '';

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
    <div className="prop-pagina">
      <div className="admin-cabecalho">
        <h1>Minhas notificações</h1>
      </div>
      <p className="texto-suave prop-intro">
        Notificações das suas unidades. Uma notificação Pendente pode ser contestada uma única vez, em até 5 dias
        corridos após o registro.
      </p>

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
        <ul className="prop-lista">
          {notificacoes.map((n) => (
            <li key={n.id} className="prop-item">
              <div className="prop-item-topo">
                <div>
                  <h2 className="prop-item-titulo">
                    #{n.id} · {n.tipoInfracaoDescricao}
                  </h2>
                  <span className="prop-item-unidade">{n.unidade.identificacao}</span>
                </div>
                <StatusBadge status={n.status} />
              </div>

              <p className="prop-item-descricao">{n.descricao}</p>

              <div className="prop-item-rodape">
                <span className="prop-item-datas">
                  Infração em {formatarData(n.dataInfracao)} · Registrada em {formatarDataHora(n.dataRegistro)}
                </span>
                <div className="prop-item-acoes">
                  {situacao(n)}
                  <Link
                    to={`/proprietario/notificacoes/${n.id}`}
                    className={n.contestavel ? 'botao botao-primario' : 'botao'}
                  >
                    {n.contestavel ? 'Contestar' : 'Ver detalhes'}
                  </Link>
                </div>
              </div>
            </li>
          ))}
        </ul>
      )}
    </div>
  );
}
