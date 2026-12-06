// Onde a sessão fica guardada no navegador.
//
// IMPORTANTE: as telas de notificação (Integrante 2) leem o JWT de localStorage["token"]
// e, ao receber 401, apagam essa chave e voltam para /login. Por isso o token fica
// nessa chave, e os dados do usuário ficam separados em "usuario".

const CHAVE_TOKEN = 'token';
const CHAVE_USUARIO = 'usuario';

function ler(chave) {
  try {
    return localStorage.getItem(chave);
  } catch {
    return null;
  }
}

/** Lê o "exp" (expiração, em segundos) do JWT sem validar a assinatura. */
function tokenExpirado(token) {
  try {
    const payload = JSON.parse(atob(token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/')));
    return typeof payload.exp === 'number' && payload.exp * 1000 <= Date.now();
  } catch {
    return true;
  }
}

/** Devolve { token, usuarioId, nome, perfil } ou null se não houver sessão válida. */
export function lerSessao() {
  const token = ler(CHAVE_TOKEN);
  const usuario = ler(CHAVE_USUARIO);
  if (!token || !usuario || tokenExpirado(token)) {
    limparSessao();
    return null;
  }
  try {
    return { token, ...JSON.parse(usuario) };
  } catch {
    limparSessao();
    return null;
  }
}

export function salvarSessao({ token, usuarioId, nome, perfil }) {
  try {
    localStorage.setItem(CHAVE_TOKEN, token);
    localStorage.setItem(CHAVE_USUARIO, JSON.stringify({ usuarioId, nome, perfil }));
  } catch {
    // navegador sem localStorage: a sessão dura só enquanto a página estiver aberta
  }
}

export function limparSessao() {
  try {
    localStorage.removeItem(CHAVE_TOKEN);
    localStorage.removeItem(CHAVE_USUARIO);
  } catch {
    // nada a fazer
  }
}

/** Página inicial de cada perfil depois do login. */
export function paginaInicial(perfil) {
  return perfil === 'ADMIN' ? '/admin/notificacoes' : '/proprietario/notificacoes';
}
