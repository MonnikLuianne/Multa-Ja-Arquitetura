package br.ufpi.multaja.contestacao.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import br.ufpi.multaja.contestacao.dto.AtualizarStatusNotificacaoRequest;
import br.ufpi.multaja.contestacao.dto.NotificacaoInterna;
import br.ufpi.multaja.contestacao.exception.ConflitoException;
import br.ufpi.multaja.contestacao.exception.RecursoNaoEncontradoException;
import br.ufpi.multaja.contestacao.exception.ServicoIndisponivelException;
import feign.FeignException;

/**
 * Fallback do Circuit Breaker. Traduz a falha da chamada Feign em uma exceção deste serviço:
 * <ul>
 *   <li>404 do notificacao-service: a notificação não existe (404 aqui também);</li>
 *   <li>409: o status atual não permite a mudança (409 aqui também);</li>
 *   <li>qualquer outra falha (serviço fora do ar, timeout, circuito aberto): 503 (fail-fast).</li>
 * </ul>
 */
@Component
public class NotificacaoClientFallbackFactory implements FallbackFactory<NotificacaoClient> {

    static final String MENSAGEM_INDISPONIVEL =
            "O serviço de notificações está indisponível no momento. Tente novamente em instantes.";

    private static final Logger log = LoggerFactory.getLogger(NotificacaoClientFallbackFactory.class);

    private final ObjectMapper objectMapper;

    public NotificacaoClientFallbackFactory(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public NotificacaoClient create(Throwable causa) {
        return new NotificacaoClient() {
            @Override
            public NotificacaoInterna buscar(Long id) {
                throw traduzir(causa, id);
            }

            @Override
            public NotificacaoInterna atualizarStatus(Long id, AtualizarStatusNotificacaoRequest req) {
                throw traduzir(causa, id);
            }
        };
    }

    RuntimeException traduzir(Throwable causa, Long notificacaoId) {
        FeignException feign = encontrarFeignException(causa);
        int status = feign != null ? feign.status() : -1;

        if (status == HttpStatus.NOT_FOUND.value()) {
            return new RecursoNaoEncontradoException("Notificação " + notificacaoId + " não encontrada.");
        }
        if (status == HttpStatus.CONFLICT.value()) {
            return new ConflitoException(mensagemDoCorpo(feign,
                    "A notificação " + notificacaoId + " não está em um status que permita esta operação."));
        }
        log.warn("notificacao-service indisponível (notificação {}): {}", notificacaoId, causa.toString());
        return new ServicoIndisponivelException(MENSAGEM_INDISPONIVEL, causa);
    }

    /** A FeignException pode vir embrulhada pelo Circuit Breaker. */
    private static FeignException encontrarFeignException(Throwable causa) {
        for (Throwable t = causa; t != null; t = t.getCause()) {
            if (t instanceof FeignException feign) {
                return feign;
            }
            if (t.getCause() == t) {
                break;
            }
        }
        return null;
    }

    /** Reaproveita a "mensagem" do corpo de erro do notificacao-service, se houver. */
    private String mensagemDoCorpo(FeignException feign, String padrao) {
        try {
            String corpo = feign.contentUTF8();
            if (corpo != null && !corpo.isBlank()) {
                JsonNode mensagem = objectMapper.readTree(corpo).get("mensagem");
                if (mensagem != null && !mensagem.asText().isBlank()) {
                    return mensagem.asText();
                }
            }
        } catch (Exception e) {
            // corpo fora do formato esperado: fica a mensagem padrão
        }
        return padrao;
    }
}
