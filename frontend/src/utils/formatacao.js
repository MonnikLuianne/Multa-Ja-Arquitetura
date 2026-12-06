// Formatação de datas e rótulos usados nas telas de notificação.

export const STATUS_NOTIFICACAO = {
  PENDENTE: 'Pendente',
  CONTESTADA: 'Contestada',
  ENCERRADA: 'Encerrada',
};

export const STATUS_CONTESTACAO = {
  AGUARDANDO_ANALISE: 'Aguardando análise',
  ACEITA: 'Aceita',
  REJEITADA: 'Rejeitada',
};

/** '2026-12-06' -> '06/12/2026' (sem passar por Date, para não mudar o dia por fuso). */
export function formatarData(iso) {
  if (!iso) return '—';
  const [ano, mes, dia] = iso.slice(0, 10).split('-');
  return `${dia}/${mes}/${ano}`;
}

/** '2026-12-06T14:30:00' -> '06/12/2026 14:30' */
export function formatarDataHora(iso) {
  if (!iso) return '—';
  return `${formatarData(iso)} ${iso.slice(11, 16)}`;
}

/** Data de hoje no fuso local, no formato do input type="date". */
export function hojeIso() {
  const d = new Date();
  const mes = String(d.getMonth() + 1).padStart(2, '0');
  const dia = String(d.getDate()).padStart(2, '0');
  return `${d.getFullYear()}-${mes}-${dia}`;
}
