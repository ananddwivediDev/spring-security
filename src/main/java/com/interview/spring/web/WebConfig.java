package com.interview.spring.web;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * TOPIC: customising Spring MVC with WebMvcConfigurer (interceptors, CORS, formatters, message converters,
 * resource handlers, ...) WITHOUT losing Spring Boot's auto-configuration.
 * (Adding @EnableWebMvc would switch Boot's MVC auto-configuration off - a common mistake.)
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new RequestTimingInterceptor()).addPathPatterns("/api/**");
    }
}
