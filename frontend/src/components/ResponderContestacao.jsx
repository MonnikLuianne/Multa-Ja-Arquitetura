import { useState } from 'react';
import { responderContestacao } from '../services/contestacaoApi';
import './ResponderContestacao.css';

const MAX_JUSTIFICATIVA = 2000;

/**
 * RF-A05: botões de aceitar e rejeitar no detalhe da notificação do síndico.
 * Entra pela prop `acoesContestacao` de pages/admin/DetalheNotificacao.jsx, que passa
 * { contestacao, recarregar }. Só aparece para contestação Aguardando análise.
 * A justificativa é obrigatória para rejeitar e opcional para aceitar.
 */
export default function ResponderContestacao({ contestacao, recarregar }) {
  const [justificativa, setJustificativa] = useState('');
  const [erroCampo, setErroCampo] = useState('');
  const [erro, setErro] = useState('');
  const [enviando, setEnviando] = useState(null); // 'ACEITAR' | 'REJEITAR' | null
  const [sucesso, setSucesso] = useState('');

  if (contestacao.status !== 'AGUARDANDO_ANALISE') {
    return sucesso ? <div className="alerta alerta-sucesso responder-sucesso">{sucesso}</div> : null;
  }

  async function responder(decisao) {
    setErro('');
    setErroCampo('');
    const texto = justificativa.trim();
    if (decisao === 'REJEITAR' && !texto) {
      setErroCampo('Informe a justificativa para rejeitar a contestação.');
      return;
    }
    setEnviando(decisao);
    try {
      await responderContestacao(contestacao.id, decisao, texto || null);
      setSucesso(
        decisao === 'ACEITAR'
          ? 'Contestação aceita. A notificação foi encerrada.'
          : 'Contestação rejeitada. A notificação foi encerrada.',
      );
      await recarregar();
    } catch (err) {
      setErro(err.message);
      setErroCampo(err.campos?.justificativa || '');
      // 409: outra pessoa já respondeu. Recarrega para mostrar o estado atual.
      if (err.status === 409) recarregar();
    } finally {
      setEnviando(null);
    }
  }

  return (
    <div className="responder">
      <h3>Responder contestação</h3>
      {erro && <div className="alerta alerta-erro">{erro}</div>}

      <label className="responder-campo">
        <span>
          Justificativa <span className="texto-suave">(obrigatória para rejeitar)</span>
        </span>
        <textarea
          rows={4}
          maxLength={MAX_JUSTIFICATIVA}
          value={justificativa}
          onChange={(e) => {
            setJustificativa(e.target.value);
            setErroCampo('');
          }}
          placeholder="Explique a decisão para o proprietário."
        />
        <span className="contador">
          {justificativa.length}/{MAX_JUSTIFICATIVA}
        </span>
        {erroCampo && <span className="erro-campo">{erroCampo}</span>}
      </label>

      <div className="acoes">
        <button
          type="button"
          className="botao botao-rejeitar"
          disabled={enviando !== null}
          onClick={() => responder('REJEITAR')}
        >
          {enviando === 'REJEITAR' ? 'Rejeitando...' : 'Rejeitar contestação'}
        </button>
        <button
          type="button"
          className="botao botao-aceitar"
          disabled={enviando !== null}
          onClick={() => responder('ACEITAR')}
        >
          {enviando === 'ACEITAR' ? 'Aceitando...' : 'Aceitar contestação'}
        </button>
      </div>
    </div>
  );
}
