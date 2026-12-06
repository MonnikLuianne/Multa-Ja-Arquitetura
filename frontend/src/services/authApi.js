// RF-A01 / RF-P01: login no auth-service, passando pelo API Gateway.

export async function login(email, senha) {
  let resp;
  try {
    resp = await fetch('/api/auth/login', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', Accept: 'application/json' },
      body: JSON.stringify({ email, senha }),
    });
  } catch {
    throw new Error('Não foi possível conectar ao servidor.');
  }

  const texto = await resp.text();
  const dados = texto ? JSON.parse(texto) : null;
  if (!resp.ok) {
    throw new Error(dados?.mensagem || 'Não foi possível entrar. Tente novamente.');
  }
  return dados; // { token, usuarioId, nome, perfil }
}
