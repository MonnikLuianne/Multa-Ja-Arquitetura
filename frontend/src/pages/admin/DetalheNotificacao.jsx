import { useCallback, useEffect, useState } from 'react';
import { Link, useLocation, useParams } from 'react-router-dom';
import StatusBadge from '../../components/StatusBadge';
import { buscarNotificacao } from '../../services/notificacaoApi';
import { formatarData, formatarDataHora } from '../../utils/formatacao';
import './admin.css';

/**
 * RF-A04: detalhe da notificação com a contestação associada, se houver.
 *
 * Integrante 3: os botões de aceitar/rejeitar (RF-A05) entram pela prop `acoesContestacao`,
 * uma função que recebe { notificacao, contestacao, recarregar } e devolve JSX. Ela só é
 * chamada quando existe contestação. Depois de responder, chame `recarregar()` para a tela
 * mostrar o novo status. Exemplo na rota:
 *   <DetalheNotificacao acoesContestacao={(p) => <ResponderContestacao {...p} />} />
 */
export default function DetalheNotificacao({ acoesContestacao, voltarPara = '/admin/notificacoes' }) {
  const { id } = useParams();
  const location = useLocation();
  const [notificacao, setNotificacao] = useState(null);
  const [erro, setErro] = useState('');
  const [carregando, setCarregando] = useState(true);

  const recarregar = useCallback(() => {
    setCarregando(true);
    setErro('');
    return buscarNotificacao(id)
      .then(setNotificacao)
      .catch((e) => setErro(e.message))
      .finally(() => setCarregando(false));
  }, [id]);

  useEffect(() => {
    recarregar();
  }, [recarregar]);

  const voltar = (
    <Link to={voltarPara} className="voltar">
      ← Voltar para a lista
    </Link>
  );

  if (carregando && !notificacao) {
    return (
      <div className="admin-pagina">
        {voltar}
        <p className="texto-suave">Carregando...</p>
      </div>
    );
  }

  if (!notificacao) {
    return (
      <div className="admin-pagina">
        {voltar}
        <div className="alerta alerta-erro">{erro || 'Notificação não encontrada.'}</div>
      </div>
    );
  }

  const { contestacao } = notificacao;

  return (
    <div className="admin-pagina">
      {voltar}

      {location.state?.mensagem && <div className="alerta alerta-sucesso">{location.state.mensagem}</div>}
      {erro && <div className="alerta alerta-erro">{erro}</div>}

      <div className="admin-cabecalho">
        <h1>Notificação #{notificacao.id}</h1>
        <StatusBadge status={notificacao.status} />
      </div>

      <section className="cartao">
        <dl className="detalhes">
          <dt>Unidade</dt>
          <dd>{notificacao.unidade.identificacao}</dd>
          <dt>Tipo de infração</dt>
          <dd>{notificacao.tipoInfracaoDescricao}</dd>
          <dt>Data da infração</dt>
          <dd>{formatarData(notificacao.dataInfracao)}</dd>
          <dt>Registrada em</dt>
          <dd>{formatarDataHora(notificacao.dataRegistro)}</dd>
          <dt>Prazo para contestar</dt>
          <dd>
            {formatarDataHora(notificacao.prazoContestacao)}
            {notificacao.status === 'PENDENTE' && !notificacao.contestavel && (
              <span className="texto-suave"> (vencido)</span>
            )}
          </dd>
          <dt>Descrição</dt>
          <dd className="descricao">{notificacao.descricao}</dd>
        </dl>
      </section>

      <section className="cartao">
        <h2>Contestação</h2>
        {notificacao.contestacaoIndisponivel ? (
          <div className="alerta alerta-aviso">
            Contestações indisponíveis no momento. Tente novamente em instantes.
          </div>
        ) : !contestacao ? (
          <p className="texto-suave">Nenhuma contestação registrada para esta notificação.</p>
        ) : (
          <>
            <dl className="detalhes">
              <dt>Situação</dt>
              <dd>
                <StatusBadge status={contestacao.status} />
              </dd>
              <dt>Enviada em</dt>
              <dd>{formatarDataHora(contestacao.dataContestacao)}</dd>
              <dt>Argumento do proprietário</dt>
              <dd className="descricao">{contestacao.texto}</dd>
              {contestacao.justificativa && (
                <>
                  <dt>Justificativa do síndico</dt>
                  <dd className="descricao">{contestacao.justificativa}</dd>
                  <dt>Respondida em</dt>
                  <dd>{formatarDataHora(contestacao.dataResposta)}</dd>
                </>
              )}
            </dl>
            {acoesContestacao?.({ notificacao, contestacao, recarregar })}
          </>
        )}
      </section>
    </div>
  );
}
