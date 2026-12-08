// Chamadas ao contestacao-service, sempre via Gateway (/api, repassado pelo Nginx/Vite).
//
// Segue o mesmo padrão de services/notificacaoApi.js: token JWT lido de localStorage["token"],
// 401 limpa a sessão e volta para /login, e os erros chegam como ApiError (com .status e .campos).

import { limparSessao } from '../auth/sessao';
import { ApiError } from './notificacaoApi';

async function request(path, { method = 'GET', body } = {}) {
  const headers = { Accept: 'application/json' };
  const token = localStorage.getItem('token');
  if (token) headers.Authorization = `Bearer ${token}`;
  if (body !== undefined) headers['Content-Type'] = 'application/json';

  let resp;
  try {
    resp = await fetch(`/api${path}`, {
      method,
      headers,
      body: body !== undefined ? JSON.stringify(body) : undefined,
    });
  } catch {
    throw new ApiError(0, 'Não foi possível conectar ao servidor.');
  }

  if (resp.status === 401) {
    limparSessao();
    window.location.assign('/login');
    throw new ApiError(401, 'Sessão expirada. Faça login novamente.');
  }

  const texto = await resp.text();
  let dados = null;
  try {
    dados = texto ? JSON.parse(texto) : null;
  } catch {
    // corpo que não é JSON (ex.: página de erro do Nginx quando o serviço está fora)
  }
  if (!resp.ok) {
    const mensagem =
      dados?.mensagem ||
      (resp.status === 403
        ? 'Você não tem permissão para esta ação.'
        : resp.status >= 500
          ? 'Serviço de contestações indisponível no momento. Tente novamente em instantes.'
          : 'Erro ao comunicar com o servidor.');
    throw new ApiError(resp.status, mensagem, dados?.campos);
  }
  return dados;
}

/** RF-P03: o proprietário contesta uma notificação Pendente, dentro do prazo. */
export function contestarNotificacao(notificacaoId, texto) {
  return request('/contestacoes', { method: 'POST', body: { notificacaoId: Number(notificacaoId), texto } });
}

/** RF-A05: decisao = 'ACEITAR' | 'REJEITAR' (justificativa obrigatória para rejeitar). */
export function responderContestacao(id, decisao, justificativa) {
  return request(`/contestacoes/${id}/resposta`, { method: 'PUT', body: { decisao, justificativa } });
}

/** RF-P04: consulta de uma contestação. */
export function buscarContestacao(id) {
  return request(`/contestacoes/${id}`);
}
