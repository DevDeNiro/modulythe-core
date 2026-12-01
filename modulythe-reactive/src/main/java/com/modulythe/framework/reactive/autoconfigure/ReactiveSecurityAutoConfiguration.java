package com.modulythe.framework.reactive.autoconfigure;

import com.modulythe.framework.application.security.UserMapper;
import com.modulythe.framework.infrastructure.security.AuthenticatedUserAuthentication;
import com.modulythe.framework.infrastructure.security.ModulytheSecurityProperties;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableReactiveMethodSecurity;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.oauth2.server.resource.web.server.authentication.ServerBearerTokenAuthenticationConverter;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.security.web.server.header.ReferrerPolicyServerHttpHeadersWriter.ReferrerPolicy;
import reactor.core.publisher.Mono;

/**
 * OAuth2 resource server security for WebFlux applications.
 * <p>
 * Binds {@link ModulytheSecurityProperties}, exposes a {@link UserMapper}, enables reactive method security and,
 * unless the application defines its own {@link SecurityWebFilterChain}, secures every exchange with bearer tokens
 * (JWT or opaque). Runs before Spring Boot's security auto-configuration, whose default chain then backs off.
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
    public UserMapper userMapper() {
        return new UserMapper();
    }

    @Configuration(proxyBeanMethods = false)
    @EnableWebFluxSecurity
    @ConditionalOnMissingBean(SecurityWebFilterChain.class)
    static class DefaultSecurityWebFilterChainConfiguration {

        @Bean
        SecurityWebFilterChain modulytheSecurityWebFilterChain(ServerHttpSecurity http,
                                                               ModulytheSecurityProperties properties,
                                                               UserMapper userMapper) {
            http.csrf(ServerHttpSecurity.CsrfSpec::disable)
                    .authorizeExchange(exchanges -> exchanges.anyExchange().authenticated())
                    .headers(headers -> headers
                            .referrerPolicy(referrer -> referrer.policy(ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN))
                            .permissionsPolicy(permissions -> permissions
                                    .policy("geolocation=(), microphone=(), camera=()")));
            if (properties.mode() == ModulytheSecurityProperties.Mode.OPAQUE) {
                http.oauth2ResourceServer(oauth2 -> oauth2.opaqueToken(opaque -> opaque
                        .introspectionUri(properties.introspectionUri())
                        .introspectionClientCredentials(properties.clientId(), properties.clientSecret())
                        .authenticationConverter((token, principal) -> Mono.just(
                                AuthenticatedUserAuthentication.of(userMapper, principal.getAttributes(), principal)))));
            } else {
                http.oauth2ResourceServer(oauth2 -> oauth2.jwt(jwt -> jwt.jwtAuthenticationConverter(
                        token -> Mono.just(AuthenticatedUserAuthentication.of(userMapper, token.getClaims(), token)))));
            }
            return http.build();
        }
    }
}
