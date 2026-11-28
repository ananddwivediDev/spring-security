package com.interview.spring.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * TOPIC: HandlerInterceptor - Spring MVC level hook, runs INSIDE the DispatcherServlet, knows which
 * controller method (handler) will run. Registered in {@link WebConfig}.
 * preHandle -> controller -> postHandle -> view/response -> afterCompletion.
 */
public class RequestTimingInterceptor implements HandlerInterceptor {

    private static final Logger log = LoggerFactory.getLogger(RequestTimingInterceptor.class);
    private static final String START = "timing.start";

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        request.setAttribute(START, System.nanoTime());
        return true;   // false would stop the request here
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler,
                                Exception ex) {
        Object start = request.getAttribute(START);
        if (start instanceof Long startNanos && handler instanceof HandlerMethod method) {
            long millis = (System.nanoTime() - startNanos) / 1_000_000;
            log.debug("{} {} -> {}#{} status={} in {} ms", request.getMethod(), request.getRequestURI(),
                    method.getBeanType().getSimpleName(), method.getMethod().getName(), response.getStatus(), millis);
        }
    }
}
