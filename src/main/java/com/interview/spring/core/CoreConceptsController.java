package com.interview.spring.core;

import com.interview.spring.core.ScopedBeans.PrototypeBean;
import com.interview.spring.core.ScopedBeans.RequestContextBean;
import com.interview.spring.core.ScopedBeans.SingletonBean;
import com.interview.spring.core.events.OrderEventListeners;
import com.interview.spring.core.events.OrderPlacedEvent;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.core.env.Environment;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Hands-on endpoints for Spring Core: IoC/DI, qualifiers, scopes, lifecycle, configuration, profiles,
 * conditional beans and events. All endpoints are public (no login needed).
 *
 * <p>Notice: CONSTRUCTOR INJECTION everywhere (no @Autowired needed with a single constructor).
 * Dependencies are final, the class is easy to unit test, and circular dependencies fail fast.
 */
@RestController
@RequestMapping("/api/core")
@Tag(name = "01 Core - IoC, DI, scopes, lifecycle, config, events")
public class CoreConceptsController {

    private final GreetingService defaultGreeting;
    private final GreetingService hindiGreeting;
    private final List<GreetingService> allGreetings;
    private final SingletonBean singletonBean;
    private final ObjectProvider<PrototypeBean> prototypeProvider;
    private final PrototypeBean prototypeInjectedOnce;
    private final RequestContextBean requestBean;
    private final LifecycleDemoBean lifecycleBean;
    private final AppProperties appProperties;
    private final EnvironmentBanner environmentBanner;
    private final Environment environment;
    private final ApplicationEventPublisher publisher;
    private final OrderEventListeners listeners;
    private final BeanCountingPostProcessor beanCounter;
    private final ObjectProvider<FeatureToggleService> featureToggle;
    private final String appNameViaValue;

    public CoreConceptsController(GreetingService defaultGreeting,                      // @Primary wins
                                  @Qualifier("hindi") GreetingService hindiGreeting,   // @Qualifier wins
                                  List<GreetingService> allGreetings,                  // all implementations
                                  SingletonBean singletonBean,
                                  ObjectProvider<PrototypeBean> prototypeProvider,
                                  PrototypeBean prototypeInjectedOnce,
                                  RequestContextBean requestBean,
                                  LifecycleDemoBean lifecycleBean,
                                  AppProperties appProperties,
                                  EnvironmentBanner environmentBanner,
                                  Environment environment,
                                  ApplicationEventPublisher publisher,
                                  OrderEventListeners listeners,
                                  BeanCountingPostProcessor beanCounter,
                                  ObjectProvider<FeatureToggleService> featureToggle,
                                  @Value("${app.name:Unknown app}") String appNameViaValue) {
        this.defaultGreeting = defaultGreeting;
        this.hindiGreeting = hindiGreeting;
        this.allGreetings = allGreetings;
        this.singletonBean = singletonBean;
        this.prototypeProvider = prototypeProvider;
        this.prototypeInjectedOnce = prototypeInjectedOnce;
        this.requestBean = requestBean;
        this.lifecycleBean = lifecycleBean;
        this.appProperties = appProperties;
        this.environmentBanner = environmentBanner;
        this.environment = environment;
        this.publisher = publisher;
        this.listeners = listeners;
        this.beanCounter = beanCounter;
        this.featureToggle = featureToggle;
        this.appNameViaValue = appNameViaValue;
    }

    @Operation(summary = "@Primary vs @Qualifier vs injecting all implementations")
    @GetMapping("/greet")
    public Map<String, Object> greet(@RequestParam(name = "name", defaultValue = "Developer") String name,
                                     @RequestParam(name = "lang", defaultValue = "en") String lang) {
        GreetingService chosen = "hi".equalsIgnoreCase(lang) ? hindiGreeting : defaultGreeting;
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("message", chosen.greet(name));
        result.put("chosenBean", chosen.getClass().getSimpleName());
        result.put("primaryBean", defaultGreeting.getClass().getSimpleName());
        result.put("allImplementations", allGreetings.stream().map(g -> g.getClass().getSimpleName()).toList());
        return result;
    }

    @Operation(summary = "Singleton vs prototype vs request scope - call it twice and compare")
    @GetMapping("/scopes")
    public Map<String, Object> scopes() {
        PrototypeBean p1 = prototypeProvider.getObject();
        PrototypeBean p2 = prototypeProvider.getObject();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("singletonId (same on every call)", singletonBean.id());
        result.put("prototype via ObjectProvider #1", p1.instanceNumber());
        result.put("prototype via ObjectProvider #2", p2.instanceNumber());
        result.put("prototype injected into singleton (never changes!)", prototypeInjectedOnce.instanceNumber());
        result.put("requestScopedId (new per HTTP request)", requestBean.requestId());
        result.put("requestScopedId again in same request", requestBean.requestId());
        result.put("requestBean injected class (a CGLIB proxy)", requestBean.getClass().getSimpleName());
        return result;
    }

    @Operation(summary = "Order of bean lifecycle callbacks")
    @GetMapping("/lifecycle")
    public List<String> lifecycle() {
        return lifecycleBean.steps();
    }

    @Operation(summary = "@ConfigurationProperties, @Value, profiles and Environment")
    @GetMapping("/config")
    public Map<String, Object> config() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("activeProfiles", Arrays.asList(environment.getActiveProfiles()));
        result.put("profileBanner (@Profile bean)", environmentBanner.banner());
        result.put("environmentMessage (from application-<profile>.yml)", appProperties.environmentMessage());
        result.put("app.name via @Value", appNameViaValue);
        result.put("app.name via @ConfigurationProperties", appProperties.name());
        result.put("app.version", appProperties.version());
        result.put("app.jwt.expiry (Duration binding of '1h')", appProperties.jwt().expiry().toString());
        result.put("app.jwt.secret", "*** hidden ***");
        result.put("server.port via Environment", environment.getProperty("server.port"));
        return result;
    }

    @Operation(summary = "Which of our beans exist, and is the @ConditionalOnProperty bean present?")
    @GetMapping("/beans")
    public Map<String, Object> beans() {
        FeatureToggleService toggle = featureToggle.getIfAvailable();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("featureToggleBeanPresent", toggle != null);
        result.put("featureToggleMessage", toggle != null ? toggle.message() : "bean not created (property is false)");
        result.put("ourBeansSeenByBeanPostProcessor", beanCounter.ourBeans());
        return result;
    }

    @Operation(summary = "Publish an application event; see sync, conditional and @Async listeners")
    @PostMapping("/events/orders")
    public Map<String, Object> placeOrder(@RequestParam(name = "amount", defaultValue = "1500") BigDecimal amount)
            throws InterruptedException {
        String orderId = "ORD-" + UUID.randomUUID().toString().substring(0, 6);
        publisher.publishEvent(new OrderPlacedEvent(orderId, amount));
        Thread.sleep(200);   // give the @Async listener a moment, so its entry shows up in the response
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("published", orderId);
        result.put("publisherThread", Thread.currentThread().getName());
        result.put("listenerLog", listeners.received());
        return result;
    }
}
