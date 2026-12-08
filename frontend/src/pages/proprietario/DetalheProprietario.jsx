import { useCallback, useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import StatusBadge from '../../components/StatusBadge';
import { contestarNotificacao } from '../../services/contestacaoApi';
import { buscarNotificacao } from '../../services/notificacaoApi';
import { formatarData, formatarDataHora } from '../../utils/formatacao';
import '../admin/admin.css';
import './proprietario.css';

const MAX_TEXTO = 2000;

const RESULTADO = {
  AGUARDANDO_ANALISE: { classe: 'alerta-aviso', texto: 'Sua contestação está aguardando a análise do síndico.' },
  ACEITA: { classe: 'alerta-sucesso', texto: 'Sua contestação foi aceita. A notificação foi encerrada.' },
  REJEITADA: { classe: 'alerta-erro', texto: 'Sua contestação foi rejeitada. A notificação foi encerrada.' },
};

/** RF-P04: status da contestação e, se já analisada, o resultado e a justificativa do síndico. */
function ResultadoContestacao({ contestacao }) {
  const resultado = RESULTADO[contestacao.status];
  const respondida = contestacao.status !== 'AGUARDANDO_ANALISE';
  return (
    <>
      {resultado && <div className={`alerta ${resultado.classe}`}>{resultado.texto}</div>}
      <dl className="detalhes">
        <dt>Situação</dt>
        <dd>
          <StatusBadge status={contestacao.status} />
        </dd>
        <dt>Enviada em</dt>
        <dd>{formatarDataHora(contestacao.dataContestacao)}</dd>
        <dt>Seu argumento</dt>
        <dd className="descricao">{contestacao.texto}</dd>
        {respondida && (
          <>
            <dt>Respondida em</dt>
            <dd>{formatarDataHora(contestacao.dataResposta)}</dd>
            <dt>Justificativa do síndico</dt>
            <dd className="descricao">
              {contestacao.justificativa || <span className="texto-suave">Sem justificativa.</span>}
            </dd>
          </>
        )}
      </dl>
    </>
  );
}

/** RF-P03: formulário de contestação (texto livre, uma única vez). */
function FormularioContestacao({ notificacao, onEnviada, onErro }) {
  const [texto, setTexto] = useState('');
  const [erroCampo, setErroCampo] = useState('');
  const [enviando, setEnviando] = useState(false);

  async function enviar(e) {
    e.preventDefault();
    if (!texto.trim()) {
      setErroCampo('Escreva o motivo da contestação.');
      return;
    }
    setEnviando(true);
    setErroCampo('');
    try {
      await contestarNotificacao(notificacao.id, texto.trim());
      onEnviada();
    } catch (err) {
      setErroCampo(err.campos?.texto || '');
      setEnviando(false);
      onErro(err.message);
    }
  }

  return (
    <form className="contestacao-form" onSubmit={enviar} noValidate>
      <p>
        Você pode contestar até <strong>{formatarDataHora(notificacao.prazoContestacao)}</strong>. Cada notificação
        admite uma única contestação, então revise o texto antes de enviar.
      </p>
      <label>
        Motivo da contestação *
        <textarea
          rows={6}
          maxLength={MAX_TEXTO}
          value={texto}
          onChange={(e) => {
            setTexto(e.target.value);
            setErroCampo('');
          }}
          placeholder="Explique por que a notificação não procede (ex.: não estava em casa no horário, há outro responsável...)."
        />
        <span className="contador">
          {texto.length}/{MAX_TEXTO}
        </span>
        {erroCampo && <span className="erro-campo">{erroCampo}</span>}
      </label>
      <div className="acoes">
        <button type="submit" className="botao botao-primario" disabled={enviando}>
          {enviando ? 'Enviando...' : 'Enviar contestação'}
        </button>
      </div>
    </form>
  );
}

/** Detalhe da notificação para o proprietário: dados, contestação (RF-P03) e resultado (RF-P04). */
export default function DetalheProprietario() {
  const { id } = useParams();
  const [notificacao, setNotificacao] = useState(null);
  const [erro, setErro] = useState('');
  const [carregando, setCarregando] = useState(true);
  const [aviso, setAviso] = useState(null); // { classe, texto } exibido no quadro da contestação

  const recarregar = useCallback(() => {
    setCarregando(true);
    setErro('');
    return buscarNotificacao(id)
      .then(setNotificacao)
      .catch((e) => setErro(e.message))
      .finally(() => setCarregando(false));
  }, [id]);

  useEffect(() => {
    setAviso(null);
    recarregar();
  }, [recarregar]);

  const voltar = (
    <Link to="/proprietario/notificacoes" className="voltar">
      ← Voltar para minhas notificações
    </Link>
  );

  if (carregando && !notificacao) {
    return (
      <div className="prop-pagina">
        {voltar}
        <p className="texto-suave">Carregando...</p>
      </div>
    );
  }

  if (!notificacao) {
    return (
      <div className="prop-pagina">
        {voltar}
        <div className="alerta alerta-erro">{erro || 'Notificação não encontrada.'}</div>
      </div>
    );
  }

  const { contestacao } = notificacao;
  // Depois de enviar ou de um erro, recarrega: a tela passa a refletir o estado real no servidor.
  const aoEnviar = () => {
    setAviso({ classe: 'alerta-sucesso', texto: 'Contestação enviada. Agora é só aguardar a análise do síndico.' });
    return recarregar();
  };
  const aoErrar = (mensagem) => {
    setAviso({ classe: 'alerta-erro', texto: mensagem });
    return recarregar();
  };

  let conteudoContestacao;
  if (notificacao.contestacaoIndisponivel) {
    conteudoContestacao = (
      <div className="alerta alerta-aviso">Contestações indisponíveis no momento. Tente novamente em instantes.</div>
    );
  } else if (contestacao) {
    conteudoContestacao = <ResultadoContestacao contestacao={contestacao} />;
  } else if (notificacao.contestavel) {
    conteudoContestacao = <FormularioContestacao notificacao={notificacao} onEnviada={aoEnviar} onErro={aoErrar} />;
  } else if (notificacao.status === 'PENDENTE') {
    conteudoContestacao = (
      <p className="texto-suave">
        O prazo para contestar terminou em {formatarDataHora(notificacao.prazoContestacao)}.
      </p>
    );
  } else {
    conteudoContestacao = <p className="texto-suave">Nenhuma contestação registrada para esta notificação.</p>;
  }

  return (
    <div className="prop-pagina">
      {voltar}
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
        {aviso && <div className={`alerta ${aviso.classe}`}>{aviso.texto}</div>}
        {conteudoContestacao}
      </section>
    </div>
  );
}
