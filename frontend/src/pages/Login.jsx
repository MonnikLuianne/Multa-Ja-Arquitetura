import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useAuth } from '../auth/AuthContext';
import { paginaInicial } from '../auth/sessao';
import { login } from '../services/authApi';
import './Login.css';

/** RF-A01 / RF-P01: login com e-mail e senha para os dois perfis. */
export default function Login() {
  const [email, setEmail] = useState('');
  const [senha, setSenha] = useState('');
  const [erro, setErro] = useState('');
  const [enviando, setEnviando] = useState(false);
  const { entrar } = useAuth();
  const navigate = useNavigate();

  async function enviar(e) {
    e.preventDefault();
    setErro('');
    setEnviando(true);
    try {
      const dados = await login(email.trim(), senha);
      entrar(dados);
      navigate(paginaInicial(dados.perfil), { replace: true });
    } catch (err) {
      setErro(err.message);
      setEnviando(false);
    }
  }

  return (
    <div className="login-pagina">
      <form className="login-cartao" onSubmit={enviar}>
        <h1 className="login-marca">Multa<span>Já</span></h1>
        <p className="login-subtitulo">Notificações de infração do condomínio</p>

        <label>
          E-mail
          <input type="email" value={email} onChange={(e) => setEmail(e.target.value)}
                 autoComplete="username" required autoFocus />
        </label>

        <label>
          Senha
          <input type="password" value={senha} onChange={(e) => setSenha(e.target.value)}
                 autoComplete="current-password" required />
        </label>

        {erro && <div className="login-erro">{erro}</div>}

        <button type="submit" disabled={enviando}>{enviando ? 'Entrando...' : 'Entrar'}</button>
      </form>
    </div>
  );
}
