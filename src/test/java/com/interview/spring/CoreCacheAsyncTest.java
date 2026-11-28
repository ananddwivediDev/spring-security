package com.interview.spring;

import com.interview.spring.async.service.ReportService;
import com.interview.spring.cache.service.SlowMathService;
import com.interview.spring.core.AppProperties;
import com.interview.spring.core.LifecycleDemoBean;
import com.interview.spring.core.ScopedBeans.PrototypeBean;
import com.interview.spring.core.ScopedBeans.SingletonBean;
import com.interview.spring.data.service.NPlusOneDemoService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** Spring Core (scopes, lifecycle, properties), caching, @Async and the N+1 measurement. */
@SpringBootTest
@AutoConfigureMockMvc   // same annotations as the other @SpringBootTest classes -> one cached, shared context
class CoreCacheAsyncTest {

    @Autowired
    private ApplicationContext context;

    @Autowired
    private SlowMathService slowMath;

    @Autowired
    private ReportService reports;

    @Autowired
    private LifecycleDemoBean lifecycle;

    @Autowired
    private AppProperties properties;

    @Autowired
    private NPlusOneDemoService nPlusOne;

    @Test
    void scopes() {
        assertThat(context.getBean(SingletonBean.class)).isSameAs(context.getBean(SingletonBean.class));
        assertThat(context.getBean(PrototypeBean.class)).isNotSameAs(context.getBean(PrototypeBean.class));
    }

    @Test
    void lifecycleOrder() {
        assertThat(lifecycle.steps().get(0)).startsWith("1. constructor");
        assertThat(lifecycle.steps().get(lifecycle.steps().size() - 1)).contains("customInit");
    }

    @Test
    void configurationProperties() {
        assertThat(properties.name()).isEqualTo("Spring Boot Interview Lab");
        assertThat(properties.jwt().expiry().toMinutes()).isEqualTo(60);
        assertThat(context.getEnvironment().getActiveProfiles()).contains("dev");
    }

    @Test
    void cacheableSecondCallIsFast() {
        slowMath.clear();
        long t1 = System.currentTimeMillis();
        assertThat(slowMath.slowSquare(12)).isEqualTo(144);
        long first = System.currentTimeMillis() - t1;
        long t2 = System.currentTimeMillis();
        assertThat(slowMath.slowSquare(12)).isEqualTo(144);
        long second = System.currentTimeMillis() - t2;
        assertThat(first).isGreaterThanOrEqualTo(900);
        assertThat(second).isLessThan(200);
    }

    @Test
    void asyncRunsOnPoolThread() {
        String result = reports.generate("Test").join();
        assertThat(result).contains("async-");
        assertThat(result).doesNotContain(Thread.currentThread().getName());
    }

    @Test
    void joinFetchUsesFewerQueriesThanLazyLoading() {
        Map<String, Object> result = nPlusOne.compare();
        long lazy = (Long) result.get("lazyLoading: SQL statements (1 + N)");
        long fetch = (Long) result.get("joinFetch: SQL statements");
        assertThat(fetch).isEqualTo(1);
        assertThat(lazy).isGreaterThan(fetch);
    }
}
