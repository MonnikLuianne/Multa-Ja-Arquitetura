package br.ufpi.multaja.gateway.filter;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

/**
 * "Recepção do prédio": valida o token JWT uma única vez, na entrada.
 * Se o token for válido, repassa a identidade aos microsserviços nos cabeçalhos
 * X-User-Id e X-User-Role, sempre apagando antes qualquer valor enviado pelo cliente.
 */
@Component
public class JwtAuthFilter implements GlobalFilter, Ordered {

    public static final String HEADER_ID = "X-User-Id";
    public static final String HEADER_PERFIL = "X-User-Role";

    /** Única rota que não exige token. */
    private static final String ROTA_LOGIN = "/api/auth/login";

    private final SecretKey chave;

    public JwtAuthFilter(@Value("${jwt.secret}") String segredo) {
        this.chave = Keys.hmacShaKeyFor(segredo.getBytes(StandardCharsets.UTF_8));
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest original = exchange.getRequest();
        String caminho = original.getURI().getPath();

        // Impede que o cliente se passe por outro usuário enviando os cabeçalhos por conta própria
        ServerHttpRequest.Builder req = original.mutate().headers(h -> {
            h.remove(HEADER_ID);
            h.remove(HEADER_PERFIL);
        });

        if (caminho.equals(ROTA_LOGIN) || HttpMethod.OPTIONS.equals(original.getMethod())) {
            return chain.filter(exchange.mutate().request(req.build()).build());
        }

        String auth = original.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (auth == null || !auth.startsWith("Bearer ")) {
            return naoAutorizado(exchange, "Token ausente. Faça login.");
        }

        try {
            Claims claims = Jwts.parser().verifyWith(chave).build()
                    .parseSignedClaims(auth.substring(7))
                    .getPayload();

            ServerHttpRequest comUsuario = req
                    .header(HEADER_ID, claims.getSubject())
                    .header(HEADER_PERFIL, claims.get("perfil", String.class))
                    .build();
            return chain.filter(exchange.mutate().request(comUsuario).build());
        } catch (JwtException | IllegalArgumentException e) {
            return naoAutorizado(exchange, "Token inválido ou expirado. Faça login novamente.");
        }
    }

    /** Responde 401 no mesmo formato de erro usado pelos microsserviços. */
    private Mono<Void> naoAutorizado(ServerWebExchange exchange, String mensagem) {
        ServerHttpResponse resp = exchange.getResponse();
        resp.setStatusCode(HttpStatus.UNAUTHORIZED);
        resp.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        String json = "{\"status\":401,\"erro\":\"Unauthorized\",\"mensagem\":\"" + mensagem
                + "\",\"timestamp\":\"" + LocalDateTime.now() + "\"}";
        DataBuffer buffer = resp.bufferFactory().wrap(json.getBytes(StandardCharsets.UTF_8));
        return resp.writeWith(Mono.just(buffer));
    }

    @Override
    public int getOrder() {
        return -1; // roda antes do roteamento
    }
}
