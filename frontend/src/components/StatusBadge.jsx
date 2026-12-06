import { STATUS_CONTESTACAO, STATUS_NOTIFICACAO } from '../utils/formatacao';
import './StatusBadge.css';

/**
 * Etiqueta colorida de status. Serve para notificação (PENDENTE, CONTESTADA, ENCERRADA)
 * e para contestação (AGUARDANDO_ANALISE, ACEITA, REJEITADA).
 */
export default function StatusBadge({ status }) {
  const rotulo = STATUS_NOTIFICACAO[status] || STATUS_CONTESTACAO[status] || status;
  return <span className={`status-badge status-${String(status).toLowerCase()}`}>{rotulo}</span>;
}
