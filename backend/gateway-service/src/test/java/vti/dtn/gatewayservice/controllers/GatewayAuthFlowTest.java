package vti.dtn.gatewayservice.controllers;

import org.junit.jupiter.api.Test;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.server.WebFilterExchange;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;
import vti.dtn.gatewayservice.handler.OidcLogoutHandler;

import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class GatewayAuthFlowTest {

    private final GatewayController controller = new GatewayController("http://localhost:5173");

    @Test
    void meSupportsOidcUserWithMissingOptionalClaims() {
        OidcIdToken idToken = new OidcIdToken(
                "id-token-value",
                Instant.now(),
                Instant.now().plusSeconds(300),
                Map.of("sub", "user-123", "preferred_username", "huy"));
        DefaultOidcUser principal = new DefaultOidcUser(
                List.of(new SimpleGrantedAuthority("ROLE_USER"), new SimpleGrantedAuthority("ROLE_ADMIN")),
                idToken,
                "sub");
        var auth = new TestingAuthenticationToken(principal, null, principal.getAuthorities());

        Map<String, Object> body = controller.me(auth);

        assertThat(body)
                .containsEntry("id", "user-123")
                .containsEntry("username", "huy")
                .containsEntry("name", "huy")
                .containsEntry("picture", "")
                .containsEntry("roles", List.of("ADMIN", "USER"));
    }

    @Test
    void meSupportsBearerJwtPrincipal() {
        Jwt jwt = Jwt.withTokenValue("access-token")
                .header("alg", "RS256")
                .subject("user-456")
                .claim("preferred_username", "postman-user")
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(300))
                .build();
        var auth = new JwtAuthenticationToken(jwt, List.of(new SimpleGrantedAuthority("ROLE_USER")));

        Map<String, Object> body = controller.me(auth);

        assertThat(body)
                .containsEntry("id", "user-456")
                .containsEntry("username", "postman-user")
                .containsEntry("name", "postman-user")
                .containsEntry("picture", "")
                .containsEntry("roles", List.of("USER"));
    }

    @Test
    void oidcLogoutHandlerRedirectsToAuthServiceWithEncodedPostLogoutUri() {
        OidcLogoutHandler handler = new OidcLogoutHandler(
                URI.create("http://localhost:9000/connect/logout"),
                "http://localhost:8080/");

        OidcIdToken idToken = new OidcIdToken(
                "my-id-token",
                Instant.now(),
                Instant.now().plusSeconds(300),
                Map.of("sub", "user-123"));
        DefaultOidcUser principal = new DefaultOidcUser(List.of(), idToken, "sub");
        var auth = new TestingAuthenticationToken(principal, null);

        MockServerWebExchange exchange = MockServerWebExchange.from(MockServerHttpRequest.post("/logout").build());
        WebFilterChain chain = ex -> Mono.empty();

        handler.onLogoutSuccess(new WebFilterExchange(exchange, chain), auth).block();

        URI location = exchange.getResponse().getHeaders().getLocation();
        assertThat(location).isNotNull();
        assertThat(location.toString()).isEqualTo(
                "http://localhost:9000/connect/logout?id_token_hint=my-id-token&post_logout_redirect_uri=http://localhost:8080/");
    }

    @Test
    void rootRedirectsToFrontendDevServerWhenStaticIndexIsAbsent() {
        var request = MockServerHttpRequest.get("/?loginError").build();

        var response = controller.index(request);

        assertThat(response.getStatusCode().value()).isEqualTo(302);
        assertThat(response.getHeaders().getLocation()).isEqualTo(URI.create("http://localhost:5173/?loginError"));
    }
}
