package com.modulythe.framework.servlet.autoconfigure;

import com.modulythe.framework.servlet.exception.ServletApiExceptionHandler;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Registers {@link ServletApiExceptionHandler} unless the application defines its own
 * {@link ResponseEntityExceptionHandler}. Runs before Spring Boot's MVC auto-configuration so that its optional
 * problem details handler backs off.
 */
@AutoConfiguration(beforeName = "org.springframework.boot.webmvc.autoconfigure.WebMvcAutoConfiguration")
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@ConditionalOnClass(ResponseEntityExceptionHandler.class)
public class ServletErrorHandlingAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean(ResponseEntityExceptionHandler.class)
    public ServletApiExceptionHandler modulytheApiExceptionHandler() {
        return new ServletApiExceptionHandler();
    }
}
