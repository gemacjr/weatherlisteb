package com.weather.scorelistweb.config;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.stats.CacheStats;
import com.weather.scorelistweb.dto.WeatherResponse;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.binder.cache.CaffeineCacheMetrics;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

@Slf4j
@Configuration
public class CaffeineConfig {

    @Value("${weather.cache.l1.max-size:10000}")
    private long l1MaxSize;

    @Value("${weather.cache.l1.expire-after-write-minutes:10}")
    private long l1ExpireMinutes;

    @Bean(name = "weatherL1Cache")
    public Cache<String, WeatherResponse> weatherL1Cache(MeterRegistry meterRegistry) {
        log.info("Configuring Caffeine L1 cache: maxSize={}, expireAfterWrite={}min",
                l1MaxSize, l1ExpireMinutes);

        Cache<String, WeatherResponse> cache = Caffeine.newBuilder()
                .maximumSize(l1MaxSize)
                .expireAfterWrite(Duration.ofMinutes(l1ExpireMinutes))
                .recordStats()  // Enable statistics for monitoring
                .build();

        // Register cache metrics with Micrometer
        CaffeineCacheMetrics.monitor(meterRegistry, cache, "weatherL1Cache");

        // Log cache statistics periodically
        scheduleCacheStatsLogging(cache);

        return cache;
    }

    private void scheduleCacheStatsLogging(Cache<String, WeatherResponse> cache) {
        // Log stats every minute using a simple thread
        Thread statsThread = new Thread(() -> {
            while (!Thread.currentThread().isInterrupted()) {
                try {
                    Thread.sleep(60000); // 1 minute
                    CacheStats stats = cache.stats();
                    log.info("Caffeine L1 Cache Stats - HitRate: {}, HitCount: {}, MissCount: {}, Size: {}",
                            String.format("%.2f%%", stats.hitRate() * 100),
                            stats.hitCount(),
                            stats.missCount(),
                            cache.estimatedSize());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        });
        statsThread.setDaemon(true);
        statsThread.setName("caffeine-stats-logger");
        statsThread.start();
    }
}
