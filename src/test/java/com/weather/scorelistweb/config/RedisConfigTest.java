package com.weather.scorelistweb.config;

import com.weather.scorelistweb.dto.WeatherResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.connection.ReactiveRedisConnectionFactory;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.data.redis.serializer.Jackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.StringRedisSerializer;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(MockitoExtension.class)
class RedisConfigTest {

    @Mock
    private ReactiveRedisConnectionFactory connectionFactory;

    private final RedisConfig redisConfig = new RedisConfig();

    @Test
    void reactiveRedisTemplate_ShouldBeCreatedWithCorrectConfiguration() {
        // When
        ReactiveRedisTemplate<String, WeatherResponse> template =
                redisConfig.reactiveRedisTemplate(connectionFactory);

        // Then
        assertThat(template).isNotNull();
        assertThat(template.getConnectionFactory()).isEqualTo(connectionFactory);
    }

    @Test
    void reactiveRedisTemplate_ShouldUseStringRedisSerializerForKeys() {
        // When
        ReactiveRedisTemplate<String, WeatherResponse> template =
                redisConfig.reactiveRedisTemplate(connectionFactory);

        // Then
        RedisSerializationContext<String, WeatherResponse> context = template.getSerializationContext();
        assertThat(context.getKeySerializationPair().getWriter())
                .isInstanceOf(StringRedisSerializer.class);
    }

    @Test
    void reactiveRedisTemplate_ShouldUseJackson2JsonRedisSerializerForValues() {
        // When
        ReactiveRedisTemplate<String, WeatherResponse> template =
                redisConfig.reactiveRedisTemplate(connectionFactory);

        // Then
        RedisSerializationContext<String, WeatherResponse> context = template.getSerializationContext();
        assertThat(context.getValueSerializationPair().getWriter())
                .isInstanceOf(Jackson2JsonRedisSerializer.class);
    }

    @Test
    void reactiveRedisTemplate_ShouldUseStringRedisSerializerForHashKeys() {
        // When
        ReactiveRedisTemplate<String, WeatherResponse> template =
                redisConfig.reactiveRedisTemplate(connectionFactory);

        // Then
        RedisSerializationContext<String, WeatherResponse> context = template.getSerializationContext();
        assertThat(context.getHashKeySerializationPair().getWriter())
                .isInstanceOf(StringRedisSerializer.class);
    }

    @Test
    void reactiveRedisTemplate_ShouldUseJackson2JsonRedisSerializerForHashValues() {
        // When
        ReactiveRedisTemplate<String, WeatherResponse> template =
                redisConfig.reactiveRedisTemplate(connectionFactory);

        // Then
        RedisSerializationContext<String, WeatherResponse> context = template.getSerializationContext();
        assertThat(context.getHashValueSerializationPair().getWriter())
                .isInstanceOf(Jackson2JsonRedisSerializer.class);
    }

    @Test
    void reactiveRedisTemplate_ShouldCreateNewInstanceEachTime() {
        // When
        ReactiveRedisTemplate<String, WeatherResponse> template1 =
                redisConfig.reactiveRedisTemplate(connectionFactory);
        ReactiveRedisTemplate<String, WeatherResponse> template2 =
                redisConfig.reactiveRedisTemplate(connectionFactory);

        // Then
        assertThat(template1).isNotSameAs(template2);
    }

    @Test
    void reactiveRedisTemplate_ShouldHandleWeatherResponseType() {
        // When
        ReactiveRedisTemplate<String, WeatherResponse> template =
                redisConfig.reactiveRedisTemplate(connectionFactory);

        // Then
        // Verify that the template is properly typed for WeatherResponse
        assertThat(template).isNotNull();
        RedisSerializationContext<String, WeatherResponse> context = template.getSerializationContext();
        assertThat(context).isNotNull();
    }
}
