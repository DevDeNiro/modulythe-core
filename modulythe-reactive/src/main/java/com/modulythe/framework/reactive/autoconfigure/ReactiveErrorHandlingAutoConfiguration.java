package com.modulythe.framework.reactive.autoconfigure;

import com.modulythe.framework.reactive.exception.ReactiveApiExceptionHandler;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.web.reactive.result.method.annotation.ResponseEntityExceptionHandler;

/**
 * Registers {@link ReactiveApiExceptionHandler} unless the application defines its own
 * {@link ResponseEntityExceptionHandler}. Runs before Spring Boot's WebFlux auto-configuration so that its optional
 * problem details handler backs off.
 */
@AutoConfiguration(beforeName = "org.springframework.boot.webflux.autoconfigure.WebFluxAutoConfiguration")
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.REACTIVE)
@ConditionalOnClass(ResponseEntityExceptionHandler.class)
public class ReactiveErrorHandlingAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean(ResponseEntityExceptionHandler.class)
    public ReactiveApiExceptionHandler modulytheApiExceptionHandler() {
        return new ReactiveApiExceptionHandler();
    }
}
