import { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { listarTiposInfracao, listarUnidades, registrarNotificacao } from '../../services/notificacaoApi';
import { hojeIso } from '../../utils/formatacao';
import './admin.css';

const VAZIO = { unidadeId: '', tipoInfracao: '', descricao: '', dataInfracao: '' };
const MAX_DESCRICAO = 1000;

function validar(form) {
  const erros = {};
  if (!form.unidadeId) erros.unidadeId = 'Informe a unidade.';
  if (!form.tipoInfracao) erros.tipoInfracao = 'Informe o tipo de infração.';
  if (!form.descricao.trim()) erros.descricao = 'Informe a descrição.';
  else if (form.descricao.length > MAX_DESCRICAO) erros.descricao = `Máximo de ${MAX_DESCRICAO} caracteres.`;
  if (!form.dataInfracao) erros.dataInfracao = 'Informe a data da infração.';
  else if (form.dataInfracao > hojeIso()) erros.dataInfracao = 'A data não pode estar no futuro.';
  return erros;
}

/** RF-A02: formulário de registro de notificação pelo síndico. */
export default function NovaNotificacao() {
  const navigate = useNavigate();
  const [unidades, setUnidades] = useState([]);
  const [tipos, setTipos] = useState([]);
  const [form, setForm] = useState(VAZIO);
  const [erros, setErros] = useState({});
  const [erroGeral, setErroGeral] = useState('');
  const [enviando, setEnviando] = useState(false);

  useEffect(() => {
    Promise.all([listarUnidades(), listarTiposInfracao()])
      .then(([u, t]) => {
        setUnidades(u);
        setTipos(t);
      })
      .catch((e) => setErroGeral(e.message));
  }, []);

  function alterar(e) {
    const { name, value } = e.target;
    setForm((f) => ({ ...f, [name]: value }));
    setErros((atual) => ({ ...atual, [name]: undefined }));
  }

  async function enviar(e) {
    e.preventDefault();
    const encontrados = validar(form);
    setErros(encontrados);
    if (Object.keys(encontrados).length > 0) return;

    setEnviando(true);
    setErroGeral('');
    try {
      const criada = await registrarNotificacao({
        unidadeId: Number(form.unidadeId),
        tipoInfracao: form.tipoInfracao,
        descricao: form.descricao.trim(),
        dataInfracao: form.dataInfracao,
      });
      navigate(`/admin/notificacoes/${criada.id}`, {
        state: { mensagem: 'Notificação registrada com sucesso.' },
      });
    } catch (err) {
      setErros(err.campos || {});
      setErroGeral(err.message);
      setEnviando(false);
    }
  }

  return (
    <div className="admin-pagina">
      <Link to="/admin/notificacoes" className="voltar">
        ← Voltar para a lista
      </Link>
      <h1>Nova notificação</h1>

      {erroGeral && <div className="alerta alerta-erro">{erroGeral}</div>}

      <form className="formulario" onSubmit={enviar} noValidate>
        <label>
          Unidade *
          <select name="unidadeId" value={form.unidadeId} onChange={alterar}>
            <option value="">Selecione...</option>
            {unidades.map((u) => (
              <option key={u.id} value={u.id}>
                {u.identificacao}
              </option>
            ))}
          </select>
          {erros.unidadeId && <span className="erro-campo">{erros.unidadeId}</span>}
        </label>

        <label>
          Tipo de infração *
          <select name="tipoInfracao" value={form.tipoInfracao} onChange={alterar}>
            <option value="">Selecione...</option>
            {tipos.map((t) => (
              <option key={t.codigo} value={t.codigo}>
                {t.descricao}
              </option>
            ))}
          </select>
          {erros.tipoInfracao && <span className="erro-campo">{erros.tipoInfracao}</span>}
        </label>

        <label>
          Data da infração *
          <input type="date" name="dataInfracao" max={hojeIso()} value={form.dataInfracao} onChange={alterar} />
          {erros.dataInfracao && <span className="erro-campo">{erros.dataInfracao}</span>}
        </label>

        <label>
          Descrição *
          <textarea
            name="descricao"
            rows={5}
            maxLength={MAX_DESCRICAO}
            value={form.descricao}
            onChange={alterar}
            placeholder="Descreva o que aconteceu, onde e em que horário."
          />
          <span className="contador">
            {form.descricao.length}/{MAX_DESCRICAO}
          </span>
          {erros.descricao && <span className="erro-campo">{erros.descricao}</span>}
        </label>

        <div className="acoes">
          <Link to="/admin/notificacoes" className="botao">
            Cancelar
          </Link>
          <button type="submit" className="botao botao-primario" disabled={enviando}>
            {enviando ? 'Registrando...' : 'Registrar notificação'}
          </button>
        </div>
      </form>
    </div>
  );
}
