package vti.dtn.authservice.config;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import com.nimbusds.jose.jwk.source.JWKSource;
import com.nimbusds.jose.proc.SecurityContext;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.oauth2.server.authorization.OAuth2AuthorizationServerConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.security.oauth2.core.oidc.OidcScopes;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.security.oauth2.core.oidc.StandardClaimNames;
import org.springframework.security.oauth2.core.oidc.OidcUserInfo;
import org.springframework.security.oauth2.core.oidc.endpoint.OidcParameterNames;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.authorization.OAuth2TokenType;
import org.springframework.security.oauth2.server.authorization.JdbcOAuth2AuthorizationConsentService;
import org.springframework.security.oauth2.server.authorization.JdbcOAuth2AuthorizationService;
import org.springframework.security.oauth2.server.authorization.OAuth2AuthorizationConsentService;
import org.springframework.security.oauth2.server.authorization.OAuth2AuthorizationService;
import org.springframework.security.oauth2.server.authorization.client.JdbcRegisteredClientRepository;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClient;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClientRepository;
import org.springframework.security.oauth2.server.authorization.settings.AuthorizationServerSettings;
import org.springframework.security.oauth2.server.authorization.settings.ClientSettings;
import org.springframework.security.oauth2.server.authorization.settings.TokenSettings;
import org.springframework.security.oauth2.server.authorization.token.JwtEncodingContext;
import org.springframework.security.oauth2.server.authorization.token.OAuth2TokenCustomizer;
import org.springframework.security.oauth2.server.authorization.oidc.authentication.OidcUserInfoAuthenticationContext;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;
import org.springframework.security.web.util.matcher.MediaTypeRequestMatcher;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.core.Authentication;
import org.springframework.util.StringUtils;
import vti.dtn.authservice.dtos.AuthProperties;
import vti.dtn.authservice.services.GithubOauth2UserService;
import vti.dtn.authservice.services.SigningKeyStore;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Configuration
public class AuthorizationServerConfig {

    @Bean
    PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    @Bean
    RegisteredClientRepository registeredClientRepository(JdbcTemplate jdbcTemplate) {
        return new JdbcRegisteredClientRepository(jdbcTemplate);
    }

    @Bean
    OAuth2AuthorizationService authorizationService(JdbcTemplate jdbcTemplate,
                                                    RegisteredClientRepository registeredClients) {
        return new JdbcOAuth2AuthorizationService(jdbcTemplate, registeredClients);
    }

    @Bean
    OAuth2AuthorizationConsentService authorizationConsentService(JdbcTemplate jdbcTemplate,
                                                                  RegisteredClientRepository registeredClients) {
        return new JdbcOAuth2AuthorizationConsentService(jdbcTemplate, registeredClients);
    }

    @Bean
    ApplicationRunner registerGatewayClient(RegisteredClientRepository repository,
                                            PasswordEncoder passwordEncoder,
                                            AuthProperties properties) {
        return args -> {
            AuthProperties.GatewayClient gateway = properties.gateway();
            if (gateway == null || !StringUtils.hasText(gateway.clientId())
                    || !StringUtils.hasText(gateway.clientSecret())
                    || !StringUtils.hasText(gateway.redirectUri())) {
                throw new IllegalStateException("Gateway OAuth client settings are incomplete");
            }
            RegisteredClient existing = repository.findByClientId(gateway.clientId());
            RegisteredClient.Builder builder = RegisteredClient
                    .withId(existing != null ? existing.getId() : gateway.clientId())
                    .clientId(gateway.clientId())
                    .clientSecret(passwordEncoder.encode(gateway.clientSecret()))
                    .clientName("Huy Store API Gateway")
                    .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_BASIC)
                    .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                    .authorizationGrantType(AuthorizationGrantType.REFRESH_TOKEN)
                    .redirectUri(gateway.redirectUri())
                    .scope(OidcScopes.OPENID)
                    .scope(OidcScopes.PROFILE)
                    .scope(OidcScopes.EMAIL)
                    .clientSettings(ClientSettings.builder()
                            .requireProofKey(true)
                            .requireAuthorizationConsent(false)
                            .build())
                    .tokenSettings(TokenSettings.builder()
                            .accessTokenTimeToLive(Duration.ofMinutes(10))
                            .refreshTokenTimeToLive(Duration.ofHours(8))
                            .reuseRefreshTokens(false)
                            .build());
            if (existing != null && existing.getClientIdIssuedAt() != null) {
                builder.clientIdIssuedAt(existing.getClientIdIssuedAt());
            }
            if (StringUtils.hasText(gateway.postLogoutRedirectUri())) {
                builder.postLogoutRedirectUri(gateway.postLogoutRedirectUri());
            }
            repository.save(builder.build());
        };
    }

    @Bean
    AuthorizationServerSettings authorizationServerSettings(AuthProperties properties) {
        return AuthorizationServerSettings.builder().issuer(properties.issuer()).build();
    }

    @Bean
    RSAKey signingKey(SigningKeyStore signingKeyStore) {
        return signingKeyStore.loadOrCreate();
    }

    @Bean
    JWKSource<SecurityContext> jwkSource(RSAKey signingKey) {
        return new ImmutableJWKSet<>(new JWKSet(signingKey));
    }

    @Bean
    JwtDecoder jwtDecoder(RSAKey signingKey, AuthProperties properties) throws JOSEException {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withPublicKey(signingKey.toRSAPublicKey())
                .build();
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(properties.issuer()));
        return decoder;
    }

    @Bean
    OAuth2TokenCustomizer<JwtEncodingContext> jwtCustomizer() {
        return context -> {
            Authentication authentication = context.getPrincipal();
            context.getClaims().subject(authentication.getName());
            List<String> roles = authentication.getAuthorities().stream()
                    .map(authority -> authority.getAuthority())
                    .filter(authority -> authority.startsWith("ROLE_"))
                    .map(authority -> authority.substring("ROLE_".length()))
                    .distinct()
                    .sorted()
                    .collect(Collectors.toCollection(ArrayList::new));
            context.getClaims().claim("roles", roles);

            if (authentication.getPrincipal() instanceof OAuth2User user) {
                Map<String, Object> attributes = user.getAttributes();
                if (OAuth2TokenType.ACCESS_TOKEN.equals(context.getTokenType())) {
                    copyClaim(attributes, context.getClaims()::claim, "preferred_username");
                }
                if (OidcParameterNames.ID_TOKEN.equals(context.getTokenType().getValue())) {
                    copyClaim(attributes, context.getClaims()::claim, "preferred_username");
                    copyClaim(attributes, context.getClaims()::claim, "name");
                    copyClaim(attributes, context.getClaims()::claim, "picture");
                    copyClaim(attributes, context.getClaims()::claim, "email");
                }
            }
        };
    }

    @Bean
    @Order(1)
    SecurityFilterChain authorizationServerSecurityFilterChain(HttpSecurity http,
                                                               RegisteredClientRepository clients,
                                                               OAuth2AuthorizationService authorizations,
                                                               OAuth2AuthorizationConsentService consents,
                                                               AuthorizationServerSettings settings) throws Exception {
        MediaTypeRequestMatcher htmlMatcher = new MediaTypeRequestMatcher(MediaType.TEXT_HTML);
        htmlMatcher.setIgnoredMediaTypes(Set.of(MediaType.ALL));
        OAuth2AuthorizationServerConfigurer authorizationServer = new OAuth2AuthorizationServerConfigurer();
        http.securityMatcher(authorizationServer.getEndpointsMatcher())
                .with(authorizationServer, server -> server
                        .registeredClientRepository(clients)
                        .authorizationService(authorizations)
                        .authorizationConsentService(consents)
                        .authorizationServerSettings(settings)
                        .oidc(oidc -> oidc.userInfoEndpoint(endpoint ->
                                endpoint.userInfoMapper(AuthorizationServerConfig::mapUserInfo))))
                .authorizeHttpRequests(authorize -> authorize.anyRequest().authenticated())
                .exceptionHandling(exceptions -> exceptions.defaultAuthenticationEntryPointFor(
                        new LoginUrlAuthenticationEntryPoint("/oauth2/authorization/github"),
                        htmlMatcher))
                .oauth2ResourceServer(resourceServer -> resourceServer.jwt(Customizer.withDefaults()));
        return http.build();
    }

    @Bean
    @Order(2)
    SecurityFilterChain apiSecurityFilterChain(HttpSecurity http) throws Exception {
        http.securityMatcher("/api/**")
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        .anyRequest().authenticated())
                .oauth2ResourceServer(resourceServer -> resourceServer
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter())));
        return http.build();
    }

    @Bean
    @Order(3)
    SecurityFilterChain loginSecurityFilterChain(HttpSecurity http,
                                                GithubOauth2UserService githubUserService) throws Exception {
        http.authorizeHttpRequests(authorize -> authorize
                        .requestMatchers("/oauth2/authorization/**", "/login/**", "/error",
                                "/actuator/health/**", "/actuator/prometheus").permitAll()
                        .anyRequest().authenticated())
                .oauth2Login(login -> login.userInfoEndpoint(userInfo ->
                        userInfo.userService(githubUserService)));
        return http.build();
    }

    private static JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter authoritiesConverter = new JwtGrantedAuthoritiesConverter();
        authoritiesConverter.setAuthoritiesClaimName("roles");
        authoritiesConverter.setAuthorityPrefix("ROLE_");
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(authoritiesConverter);
        return converter;
    }

    private static OidcUserInfo mapUserInfo(OidcUserInfoAuthenticationContext context) {
        var idTokenHolder = context.getAuthorization().getToken(OidcIdToken.class);
        if (idTokenHolder == null) {
            return OidcUserInfo.builder()
                    .subject(context.getAuthorization().getPrincipalName())
                    .build();
        }
        OidcIdToken idToken = idTokenHolder.getToken();
        Set<String> scopes = context.getAccessToken().getScopes();
        Map<String, Object> claims = new HashMap<>();
        claims.put(StandardClaimNames.SUB, idToken.getSubject());
        if (scopes.contains(OidcScopes.PROFILE)) {
            copyClaim(idToken.getClaims(), claims::put, "preferred_username");
            copyClaim(idToken.getClaims(), claims::put, "name");
            copyClaim(idToken.getClaims(), claims::put, "picture");
        }
        if (scopes.contains(OidcScopes.EMAIL)) {
            copyClaim(idToken.getClaims(), claims::put, "email");
        }
        return new OidcUserInfo(claims);
    }

    private static void copyClaim(Map<String, Object> source,
                                  java.util.function.BiConsumer<String, Object> target,
                                  String name) {
        Object value = source.get(name);
        if (value != null) {
            target.accept(name, value);
        }
    }
}
