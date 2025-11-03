# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

High-performance, low-latency Spring Boot 3.2 weather API service that integrates with OpenWeatherMap. Built with reactive programming (Spring WebFlux), Redis caching, circuit breaker patterns, and comprehensive monitoring.

## API Endpoints

### REST API
- `GET /api/v1/weather/current?city={city}&units={units}` - Single city
- `POST /api/v1/weather/bulk` - Batch multiple cities
- `GET /api/v1/weather/coordinates?lat={lat}&lon={lon}` - By coordinates
- `DELETE /api/v1/weather/cache?city={city}` - Evict cache

### GraphQL API
- `POST /graphql` - GraphQL endpoint
- `GET /graphiql` - GraphiQL interactive UI

Example GraphQL queries:
```graphql
# Single city
query {
  weather(city: "London", units: "metric") {
    name
    main { temp humidity }
    source
  }
}

# Batch multiple cities (reduces HTTP overhead)
query {
  weatherBatch(cities: ["London", "Paris", "Tokyo"], units: "metric") {
    name
    main { temp }
    source
  }
}
```

## Build & Run Commands

### Building
```bash
# Build project
./gradlew clean build

# Build without tests
./gradlew clean build -x test

# Run tests
./gradlew test

# Run single test class
./gradlew test --tests WeatherServiceTest

# Build Docker image
docker build -t weather-api .
```

### Running Locally
```bash
# Start Redis only
docker-compose up -d redis

# Run application (requires WEATHER_API_KEY env var)
export WEATHER_API_KEY=your-api-key-here
./gradlew bootRun --args='--spring.profiles.active=dev'

# Run with custom port
./gradlew bootRun --args='--spring.profiles.active=dev --server.port=8081'
```

### Running with Docker Compose
```bash
# Start all services (app, redis, prometheus, grafana)
docker-compose up -d

# View logs
docker-compose logs -f app

# Stop all services
docker-compose down

# Restart just the app
docker-compose restart app
```

## Architecture

### High-Level Structure
```
Controller Layer (WeatherController)
    ↓
Service Layer (WeatherService)
    ↓ (checks Redis cache first)
    ↓
Client Layer (OpenWeatherMapClient with Circuit Breaker & Rate Limiter)
    ↓
External API (OpenWeatherMap)
```

### Key Components

**Controllers** (`controller/`)
- `WeatherController.java` - REST endpoints for weather operations
  - GET `/api/v1/weather/current` - Single city weather
  - POST `/api/v1/weather/bulk` - Multiple cities (max 50)
  - GET `/api/v1/weather/coordinates` - Weather by lat/lon
  - DELETE `/api/v1/weather/cache` - Cache eviction
- `GlobalExceptionHandler.java` - Centralized error handling

**GraphQL** (`graphql/`)
- `WeatherGraphQLController.java` - GraphQL query resolvers
  - `weather` - Single city query
  - `weatherBatch` - Batch multiple cities in one request
  - `weatherByCoordinates` - Query by coordinates
  - `weatherBatchByCoordinates` - Batch coordinate queries
- `WeatherDataLoader.java` - DataLoader for automatic request batching
- Schema: `resources/graphql/schema.graphqls` - GraphQL type definitions

**Services** (`service/`)
- `WeatherService.java` - Business logic with L1/L2 multi-level caching
  - L1 cache (Caffeine): < 1ms latency, 10,000 max entries
  - L2 cache (Redis): ~5-10ms latency, 10-minute TTL
  - Metrics collection (L1/L2 hit/miss rates, request timing)
  - Bulk operations with 10 concurrent requests

**Clients** (`client/`)
- `OpenWeatherMapClient.java` - Reactive WebClient for external API
  - Circuit breaker protection (50% failure threshold, 30s open state)
  - Rate limiting (60 requests/second)
  - Automatic retry with exponential backoff
  - 5-second timeout
  - Fallback responses on failure

**Configuration** (`config/`)
- `RedisConfig.java` - Reactive Redis template with Jackson serialization (L2 cache)
- `CaffeineConfig.java` - Caffeine in-memory cache configuration (L1 cache)
- `WebClientConfig.java` - Connection pool (500 max connections)
- `Resilience4jConfig.java` - Circuit breaker & rate limiter settings
- `MetricsConfig.java` - Micrometer metrics configuration
- `GraphQLConfig.java` - GraphQL runtime wiring and custom scalars

**DTOs** (`dto/`)
- `WeatherRequest/Response` - Single weather operation
- `BulkWeatherRequest/Response` - Batch operations

### Reactive Programming
All operations use Project Reactor (`Mono<T>` and `Flux<T>`):
- Non-blocking I/O for high throughput
- Backpressure handling
- Efficient resource utilization

### Caching Strategy (L1/L2 Multi-Level)
- **L1 Cache (Caffeine)**: In-memory, < 1ms latency, 10,000 max entries
- **L2 Cache (Redis)**: Distributed, ~5-10ms latency, 10-minute TTL
- **Cache key format**: `weather:{city}:{units}` or `weather:coords:{lat}:{lon}:{units}`
- **Multi-level cache flow**:
  1. Check L1 (Caffeine) → if hit, return (< 1ms)
  2. Check L2 (Redis) → if hit, populate L1 and return (~5-10ms)
  3. Call external API → populate both L1 and L2 (~200-500ms)

### Resilience Patterns
- **Circuit Breaker**: Opens after 50% failures in 10 requests, stays open 30s
- **Rate Limiter**: 60 requests/second limit to protect external API
- **Retry**: 2 retries with 100ms backoff (except 404s)
- **Timeout**: 5-second timeout on all external calls

## Configuration

### Required Environment Variables
- `WEATHER_API_KEY` - OpenWeatherMap API key (required)
- `REDIS_HOST` - Redis hostname (default: localhost)
- `REDIS_PORT` - Redis port (default: 6379)

### Spring Profiles
- `dev` - Development mode with verbose logging
- `prod` - Production mode with INFO logging

### Key Configuration Values
- L1 cache max size: 10,000 entries (in `application.yml:36`)
- L1 cache TTL: 10 minutes (in `application.yml:37`)
- L2 cache TTL: 10 minutes (in `WeatherService.java:44`)
- Connection pool: 500 max connections (in `WebClientConfig.java:23`)
- Bulk concurrency: 10 parallel requests (in `WeatherService.java:147`)
- Rate limit: 60 requests/second (in `application.yml`)

## Testing

Tests use:
- JUnit 5
- Mockito for mocking
- Reactor Test (`StepVerifier`) for reactive testing

Example tests:
- `WeatherServiceTest.java` - Basic cache hit/miss scenarios
- `WeatherServiceL1L2CacheTest.java` - Comprehensive L1/L2 multi-level cache testing

## Monitoring & Observability

### Actuator Endpoints
- `/actuator/health` - Health checks (Redis, circuit breaker state)
- `/actuator/metrics` - All application metrics
- `/actuator/prometheus` - Prometheus-formatted metrics
- `/actuator/circuitbreakers` - Circuit breaker states
- `/actuator/ratelimiters` - Rate limiter states

### Custom Metrics
- `weather.cache.hit` - Overall cache hit counter
- `weather.cache.miss` - Overall cache miss counter
- `weather.cache.l1.hit` - L1 (Caffeine) cache hit counter
- `weather.cache.l1.miss` - L1 cache miss counter
- `weather.cache.l2.hit` - L2 (Redis) cache hit counter
- `weather.cache.l2.miss` - L2 cache miss counter
- `weather.cache.evicted` - Cache eviction counter
- `weather.request` - Request timer (tagged by source: l1-cache/l2-cache/api)
- `weather.bulk.requests` - Bulk request counter (tagged by total)
- `weatherL1Cache.*` - Caffeine cache statistics (hit rate, evictions, size)

### Monitoring Stack
- Prometheus scrapes `/actuator/prometheus` every 15s
- Grafana dashboards (default admin/admin)
- Application exports JVM, thread, and processor metrics

## Common Development Patterns

### Adding a New Endpoint
1. Add DTO in `dto/` package
2. Add method in `WeatherService` with caching logic
3. Add controller endpoint in `WeatherController`
4. Add test in `src/test/java/.../service/`

### Modifying Cache Behavior
L1 cache configuration in `application.yml`:
```yaml
weather:
  cache:
    l1:
      max-size: 10000  # Maximum entries
      expire-after-write-minutes: 10  # TTL
```

L2 cache TTL in `WeatherService.java:44`:
```java
private static final Duration CACHE_TTL = Duration.ofMinutes(10);
```

### Adjusting Rate Limits
Modify `application.yml`:
```yaml
resilience4j:
  ratelimiter:
    instances:
      weatherApi:
        limit-for-period: 60  # Requests per period
        limit-refresh-period: 1s
```

### Adding Metrics
Inject `MeterRegistry` and use:
```java
meterRegistry.counter("my.custom.metric", "tag", "value").increment();
Timer.Sample sample = Timer.start(meterRegistry);
// ... operation ...
sample.stop(Timer.builder("my.timer").register(meterRegistry));
```

### Adding GraphQL Queries
1. Update schema in `resources/graphql/schema.graphqls`
2. Add resolver method in `WeatherGraphQLController`
3. Use `@QueryMapping` annotation
4. Return `Mono<T>` or `Flux<T>` for reactive queries

## Dependencies

Major dependencies:
- Spring Boot 3.2.0 (WebFlux, Data Redis Reactive, Actuator, GraphQL)
- Resilience4j 2.1.0 (Circuit Breaker, Rate Limiter)
- Micrometer + Prometheus (Metrics)
- Lettuce (Redis client)
- Caffeine 3.1.8 (L1 cache)
- GraphQL Java (Query batching)
- Project Reactor (Reactive streams)
- Lombok (Boilerplate reduction)

## Performance Characteristics

- L1 cache hit response: < 1ms (in-memory Caffeine)
- L2 cache hit response: ~5-10ms (Redis network call)
- Cache miss response: 200-500ms (external API + caching)
- Max throughput: 60 requests/second (rate limited to external API)
- Connection pool: 500 concurrent connections
- Bulk request concurrency: 10 parallel external calls
- L1 cache capacity: 10,000 entries
- Cache eviction: LRU policy with size-based eviction
