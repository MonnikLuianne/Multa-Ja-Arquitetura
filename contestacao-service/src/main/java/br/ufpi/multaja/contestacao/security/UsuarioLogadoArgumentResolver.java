package br.ufpi.multaja.contestacao.security;

import org.springframework.core.MethodParameter;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

import br.ufpi.multaja.contestacao.exception.NaoAutenticadoException;

/**
 * Permite declarar {@code UsuarioLogado usuario} como parâmetro nos controllers.
 * Se os cabeçalhos faltarem ou forem inválidos, responde 401.
 */
public class UsuarioLogadoArgumentResolver implements HandlerMethodArgumentResolver {

    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return parameter.getParameterType().equals(UsuarioLogado.class);
    }

    @Override
    public UsuarioLogado resolveArgument(MethodParameter parameter, ModelAndViewContainer mavContainer,
                                         NativeWebRequest request, WebDataBinderFactory binderFactory) {
        String id = request.getHeader(UsuarioLogado.HEADER_ID);
        String perfil = request.getHeader(UsuarioLogado.HEADER_PERFIL);
        if (id == null || id.isBlank() || perfil == null || perfil.isBlank()) {
            throw new NaoAutenticadoException("Usuário não autenticado.");
        }
        try {
            return new UsuarioLogado(Long.valueOf(id.trim()), Perfil.valueOf(perfil.trim().toUpperCase()));
        } catch (IllegalArgumentException e) {
            throw new NaoAutenticadoException("Cabeçalhos de usuário inválidos.");
        }
    }
}
