package com.modulythe.framework.reactive.autoconfigure;

import com.modulythe.framework.reactive.rest.ReactiveTechnicalRestClient;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.web.reactive.function.client.WebClient;

/**
 * Exposes a {@link ReactiveTechnicalRestClient} built from the application's {@link WebClient.Builder}, typically the
 * instrumented one auto-configured by {@code spring-boot-starter-webclient}.
 */
@AutoConfiguration(afterName = "org.springframework.boot.webclient.autoconfigure.WebClientAutoConfiguration")
@ConditionalOnClass(WebClient.class)
public class ReactiveRestClientAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    @ConditionalOnBean(WebClient.Builder.class)
    public ReactiveTechnicalRestClient reactiveTechnicalRestClient(WebClient.Builder webClientBuilder) {
        return new ReactiveTechnicalRestClient(webClientBuilder);
    }
}
