// Chamadas ao notificacao-service, sempre via Gateway (/api, repassado pelo Nginx/Vite).
//
// O token JWT é lido do localStorage na chave "token". Se a base do frontend
// (Integrante 1) guardar o token em outro lugar ou tiver um cliente HTTP próprio,
// basta trocar a função `request` abaixo; as telas não mudam.

const TOKEN_KEY = 'token';

export class ApiError extends Error {
  constructor(status, mensagem, campos) {
    super(mensagem);
    this.status = status;
    this.campos = campos || {};
  }
}

async function request(path, { method = 'GET', body } = {}) {
  const headers = { Accept: 'application/json' };
  const token = localStorage.getItem(TOKEN_KEY);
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
    localStorage.removeItem(TOKEN_KEY);
    window.location.assign('/login');
    throw new ApiError(401, 'Sessão expirada. Faça login novamente.');
  }

  const texto = await resp.text();
  const dados = texto ? JSON.parse(texto) : null;
  if (!resp.ok) {
    const mensagem =
      dados?.mensagem ||
      (resp.status === 403 ? 'Você não tem permissão para esta ação.' : 'Erro ao comunicar com o servidor.');
    throw new ApiError(resp.status, mensagem, dados?.campos);
  }
  return dados;
}

/** RF-A03 / RF-P02. filtros: { unidadeId, status } (vazios são ignorados). */
export function listarNotificacoes(filtros = {}) {
  const params = new URLSearchParams();
  Object.entries(filtros).forEach(([chave, valor]) => {
    if (valor !== undefined && valor !== null && valor !== '') params.set(chave, valor);
  });
  const qs = params.toString();
  return request(`/notificacoes${qs ? `?${qs}` : ''}`);
}

/** RF-A04 / RF-P04. Inclui `contestacao` (ou null) e `contestacaoIndisponivel`. */
export function buscarNotificacao(id) {
  return request(`/notificacoes/${id}`);
}

/** RF-A02. dados: { unidadeId, tipoInfracao, descricao, dataInfracao: 'AAAA-MM-DD' } */
export function registrarNotificacao(dados) {
  return request('/notificacoes', { method: 'POST', body: dados });
}

export function listarUnidades() {
  return request('/unidades');
}

export function listarTiposInfracao() {
  return request('/notificacoes/tipos-infracao');
}
