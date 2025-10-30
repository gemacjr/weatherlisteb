package com.weather.scorelistweb.service;

import com.github.benmanes.caffeine.cache.Cache;
import com.weather.scorelistweb.client.OpenWeatherMapClient;
import com.weather.scorelistweb.dto.BulkWeatherRequest;
import com.weather.scorelistweb.dto.BulkWeatherResponse;
import com.weather.scorelistweb.dto.WeatherRequest;
import com.weather.scorelistweb.dto.WeatherResponse;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@Service
public class WeatherService {

    private final OpenWeatherMapClient weatherClient;
    private final ReactiveRedisTemplate<String, WeatherResponse> redisTemplate;
    private final MeterRegistry meterRegistry;
    private final Cache<String, WeatherResponse> l1Cache;

    public WeatherService(
            OpenWeatherMapClient weatherClient,
            ReactiveRedisTemplate<String, WeatherResponse> redisTemplate,
            MeterRegistry meterRegistry,
            @Qualifier("weatherL1Cache") Cache<String, WeatherResponse> l1Cache) {
        this.weatherClient = weatherClient;
        this.redisTemplate = redisTemplate;
        this.meterRegistry = meterRegistry;
        this.l1Cache = l1Cache;
    }

    private static final String CACHE_PREFIX = "weather:";
    private static final Duration CACHE_TTL = Duration.ofMinutes(10);

    public Mono<WeatherResponse> getWeather(WeatherRequest request) {
        String cacheKey = generateCacheKey(request.getCity(), request.getUnits());

        Timer.Sample sample = Timer.start(meterRegistry);

        // Step 1: Check L1 cache (Caffeine - in-memory, < 1ms)
        WeatherResponse l1Result = l1Cache.getIfPresent(cacheKey);
        if (l1Result != null) {
            log.debug("L1 Cache HIT for key: {}", cacheKey);
            meterRegistry.counter("weather.cache.l1.hit").increment();
            meterRegistry.counter("weather.cache.hit").increment();
            l1Result.setSource("L1 Cache");
            sample.stop(Timer.builder("weather.request")
                    .tag("source", "l1-cache")
                    .register(meterRegistry));
            return Mono.just(l1Result);
        }

        log.debug("L1 Cache MISS for key: {}", cacheKey);
        meterRegistry.counter("weather.cache.l1.miss").increment();

        // Step 2: Check L2 cache (Redis - network, ~5-10ms)
        return getFromL2Cache(cacheKey)
                .doOnNext(response -> {
                    log.debug("L2 Cache HIT for key: {}", cacheKey);
                    meterRegistry.counter("weather.cache.l2.hit").increment();
                    meterRegistry.counter("weather.cache.hit").increment();
                    response.setSource("L2 Cache");

                    // Store in L1 for future requests
                    l1Cache.put(cacheKey, response);

                    sample.stop(Timer.builder("weather.request")
                            .tag("source", "l2-cache")
                            .register(meterRegistry));
                })
                .switchIfEmpty(Mono.defer(() -> {
                    // Step 3: Both caches miss, call external API
                    log.debug("L2 Cache MISS for key: {}", cacheKey);
                    meterRegistry.counter("weather.cache.l2.miss").increment();
                    meterRegistry.counter("weather.cache.miss").increment();

                    return weatherClient.getCurrentWeather(request.getCity(), request.getUnits())
                            .flatMap(response -> saveToBothCaches(cacheKey, response))
                            .doOnSuccess(response -> sample.stop(Timer.builder("weather.request")
                                    .tag("source", "api")
                                    .register(meterRegistry)));
                }));
    }

    public Mono<WeatherResponse> getWeatherByCoordinates(Double lat, Double lon, String units) {
        String cacheKey = generateCacheKey(lat, lon, units);

        Timer.Sample sample = Timer.start(meterRegistry);

        // Step 1: Check L1 cache (Caffeine)
        WeatherResponse l1Result = l1Cache.getIfPresent(cacheKey);
        if (l1Result != null) {
            log.debug("L1 Cache HIT for coordinates key: {}", cacheKey);
            meterRegistry.counter("weather.cache.l1.hit").increment();
            meterRegistry.counter("weather.cache.hit").increment();
            l1Result.setSource("L1 Cache");
            sample.stop(Timer.builder("weather.request")
                    .tag("source", "l1-cache")
                    .register(meterRegistry));
            return Mono.just(l1Result);
        }

        log.debug("L1 Cache MISS for coordinates key: {}", cacheKey);
        meterRegistry.counter("weather.cache.l1.miss").increment();

        // Step 2: Check L2 cache (Redis)
        return getFromL2Cache(cacheKey)
                .doOnNext(response -> {
                    log.debug("L2 Cache HIT for coordinates key: {}", cacheKey);
                    meterRegistry.counter("weather.cache.l2.hit").increment();
                    meterRegistry.counter("weather.cache.hit").increment();
                    response.setSource("L2 Cache");

                    // Store in L1 for future requests
                    l1Cache.put(cacheKey, response);

                    sample.stop(Timer.builder("weather.request")
                            .tag("source", "l2-cache")
                            .register(meterRegistry));
                })
                .switchIfEmpty(Mono.defer(() -> {
                    // Step 3: Both caches miss, call external API
                    log.debug("L2 Cache MISS for coordinates key: {}", cacheKey);
                    meterRegistry.counter("weather.cache.l2.miss").increment();
                    meterRegistry.counter("weather.cache.miss").increment();

                    return weatherClient.getCurrentWeatherByCoordinates(lat, lon, units)
                            .flatMap(response -> saveToBothCaches(cacheKey, response))
                            .doOnSuccess(response -> sample.stop(Timer.builder("weather.request")
                                    .tag("source", "api")
                                    .register(meterRegistry)));
                }));
    }

    public Mono<BulkWeatherResponse> getBulkWeather(BulkWeatherRequest request) {
        long startTime = System.currentTimeMillis();
        Map<String, String> errors = new HashMap<>();

        return Flux.fromIterable(request.getCities())
                .flatMap(city -> {
                    WeatherRequest weatherRequest = new WeatherRequest(city, null, request.getUnits());
                    return getWeather(weatherRequest)
                            .onErrorResume(e -> {
                                log.error("Error fetching weather for city: {}", city, e);
                                errors.put(city, e.getMessage());
                                return Mono.empty();
                            });
                }, 10) // Concurrency of 10 for high throughput
                .collectList()
                .map(results -> {
                    long processingTime = System.currentTimeMillis() - startTime;
                    BulkWeatherResponse response = new BulkWeatherResponse();
                    response.setResults(results);
                    response.setErrors(errors);
                    response.setTotalRequested(request.getCities().size());
                    response.setTotalSuccessful(results.size());
                    response.setTotalFailed(errors.size());
                    response.setProcessingTimeMs(processingTime);

                    meterRegistry.counter("weather.bulk.requests",
                            "total", String.valueOf(request.getCities().size())).increment();

                    return response;
                });
    }

    public Mono<Boolean> evictCache(String city, String units) {
        String cacheKey = generateCacheKey(city, units);

        // Evict from both L1 and L2 caches
        l1Cache.invalidate(cacheKey);
        log.debug("Evicted L1 cache for key: {}", cacheKey);

        return redisTemplate.delete(cacheKey)
                .map(count -> count > 0)
                .doOnSuccess(deleted -> {
                    if (deleted) {
                        log.info("Evicted L2 cache for key: {}", cacheKey);
                        meterRegistry.counter("weather.cache.evicted").increment();
                    }
                });
    }

    public void evictAllL1Cache() {
        l1Cache.invalidateAll();
        log.info("Evicted all entries from L1 cache");
    }

    public long getL1CacheSize() {
        return l1Cache.estimatedSize();
    }

    private Mono<WeatherResponse> getFromL2Cache(String key) {
        return redisTemplate.opsForValue()
                .get(key);
    }

    private Mono<WeatherResponse> saveToBothCaches(String key, WeatherResponse response) {
        // Save to L1 cache (synchronous, in-memory)
        l1Cache.put(key, response);
        log.debug("Saved to L1 cache for key: {}", key);

        // Save to L2 cache (async, Redis)
        return redisTemplate.opsForValue()
                .set(key, response, CACHE_TTL)
                .thenReturn(response)
                .doOnSuccess(r -> log.debug("Saved to L2 cache for key: {}", key));
    }

    private String generateCacheKey(String city, String units) {
        return CACHE_PREFIX + city.toLowerCase() + ":" + units;
    }

    private String generateCacheKey(Double lat, Double lon, String units) {
        return CACHE_PREFIX + "coords:" + lat + ":" + lon + ":" + units;
    }
}
