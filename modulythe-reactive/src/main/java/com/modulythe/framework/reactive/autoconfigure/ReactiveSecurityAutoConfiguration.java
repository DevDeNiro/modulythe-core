package com.modulythe.framework.reactive.autoconfigure;

import com.modulythe.framework.application.security.UserMapper;
import com.modulythe.framework.infrastructure.security.AuthenticatedUserAuthentication;
import com.modulythe.framework.infrastructure.security.ModulytheSecurityProperties;
import com.modulythe.framework.infrastructure.security.SecurityProblem;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.security.config.annotation.method.configuration.EnableReactiveMethodSecurity;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.oauth2.server.resource.web.server.authentication.ServerBearerTokenAuthenticationConverter;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.security.web.server.ServerAuthenticationEntryPoint;
import org.springframework.security.web.server.authorization.ServerAccessDeniedHandler;
import org.springframework.security.web.server.context.NoOpServerSecurityContextRepository;
import org.springframework.security.web.server.header.ReferrerPolicyServerHttpHeadersWriter.ReferrerPolicy;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;

/**
 * OAuth2 resource server security for WebFlux applications.
 * <p>
 * Binds {@link ModulytheSecurityProperties}, exposes a {@link UserMapper}, enables reactive method security and,
 * unless the application defines its own {@link SecurityWebFilterChain}, statelessly secures every exchange but the
 * public paths with bearer tokens (JWT or opaque), answering rejections with problem details. Runs before Spring
 * Boot's security auto-configuration, whose default chain then backs off.
 */
@AutoConfiguration(beforeName = {
        "org.springframework.boot.security.autoconfigure.SecurityAutoConfiguration",
        "org.springframework.boot.security.autoconfigure.web.reactive.ReactiveWebSecurityAutoConfiguration"})
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.REACTIVE)
@ConditionalOnClass({ServerHttpSecurity.class, ServerBearerTokenAuthenticationConverter.class})
@EnableConfigurationProperties(ModulytheSecurityProperties.class)
@EnableReactiveMethodSecurity
public class ReactiveSecurityAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public UserMapper userMapper(ModulytheSecurityProperties properties) {
        return new UserMapper(properties.roleClaims());
    }

    @Configuration(proxyBeanMethods = false)
    @EnableWebFluxSecurity
    @ConditionalOnMissingBean(SecurityWebFilterChain.class)
    static class DefaultSecurityWebFilterChainConfiguration {

        private static final ServerAuthenticationEntryPoint UNAUTHORIZED =
                (exchange, exception) -> write(exchange, SecurityProblem.UNAUTHORIZED);

        private static final ServerAccessDeniedHandler FORBIDDEN =
                (exchange, exception) -> write(exchange, SecurityProblem.FORBIDDEN);

        @Bean
        SecurityWebFilterChain modulytheSecurityWebFilterChain(ServerHttpSecurity http,
                                                               ModulytheSecurityProperties properties,
                                                               UserMapper userMapper) {
            http.csrf(ServerHttpSecurity.CsrfSpec::disable)
                    .securityContextRepository(NoOpServerSecurityContextRepository.getInstance())
                    .authorizeExchange(exchanges -> {
                        if (!properties.publicPaths().isEmpty()) {
                            exchanges.pathMatchers(properties.publicPaths().toArray(String[]::new)).permitAll();
                        }
                        exchanges.anyExchange().authenticated();
                    })
                    .exceptionHandling(exceptions -> exceptions
                            .authenticationEntryPoint(UNAUTHORIZED)
                            .accessDeniedHandler(FORBIDDEN))
                    .headers(headers -> headers
                            .referrerPolicy(referrer -> referrer.policy(ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN))
                            .permissionsPolicy(permissions -> permissions
                                    .policy("geolocation=(), microphone=(), camera=()")))
                    .oauth2ResourceServer(oauth2 -> {
                        oauth2.authenticationEntryPoint(UNAUTHORIZED);
                        if (properties.mode() == ModulytheSecurityProperties.Mode.OPAQUE) {
                            oauth2.opaqueToken(opaque -> opaque
                                    .introspectionUri(properties.introspectionUri())
                                    .introspectionClientCredentials(properties.clientId(), properties.clientSecret())
                                    .authenticationConverter((token, principal) -> Mono.fromSupplier(
                                            () -> AuthenticatedUserAuthentication
                                                    .of(userMapper, principal.getAttributes(), principal))));
                        } else {
                            oauth2.jwt(jwt -> jwt.jwtAuthenticationConverter(token -> Mono.fromSupplier(
                                    () -> AuthenticatedUserAuthentication.of(userMapper, token.getClaims(), token))));
                        }
                    });
            return http.build();
        }

        private static Mono<Void> write(ServerWebExchange exchange, SecurityProblem problem) {
            ServerHttpResponse response = exchange.getResponse();
            response.setStatusCode(problem.status());
            response.getHeaders().addAll(problem.headers());
            byte[] body = problem.body().getBytes(StandardCharsets.UTF_8);
            return response.writeWith(Mono.just(response.bufferFactory().wrap(body)));
        }
    }
}
