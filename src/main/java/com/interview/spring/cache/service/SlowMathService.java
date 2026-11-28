package com.interview.spring.cache.service;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

/**
 * TOPIC: Spring Cache abstraction.
 *
 * <ul>
 *   <li>{@code @Cacheable}: look in the cache first; on a miss run the method and store the result.</li>
 *   <li>{@code @CachePut}: always run and update the cache (see EmployeeService#update).</li>
 *   <li>{@code @CacheEvict}: remove entries (one key or allEntries).</li>
 * </ul>
 * Default provider: ConcurrentMapCacheManager (in-memory). Swap to Caffeine / Redis by adding the
 * dependency + spring.cache.type - no code change. Like @Transactional, it is proxy based (no self-invocation).
 */
@Service
public class SlowMathService {

    /** Simulates an expensive call (1 second). "unless" skips caching for negative results. */
    @Cacheable(cacheNames = "squares", key = "#p0", unless = "#result < 0")
    public long slowSquare(long n) {
        try {
            Thread.sleep(1000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return n * n;
    }

    @CacheEvict(cacheNames = "squares", allEntries = true)
    public void clear() {
        // annotation does the work
    }
}
