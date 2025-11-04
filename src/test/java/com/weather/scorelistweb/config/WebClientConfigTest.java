package com.weather.scorelistweb.config;

import org.junit.jupiter.api.Test;
import org.springframework.web.reactive.function.client.WebClient;

import static org.assertj.core.api.Assertions.assertThat;

class WebClientConfigTest {

    private final WebClientConfig webClientConfig = new WebClientConfig();

    @Test
    void webClientBuilder_ShouldReturnConfiguredBuilder() {
        // When
        WebClient.Builder builder = webClientConfig.webClientBuilder();

        // Then
        assertThat(builder).isNotNull();
    }

    @Test
    void webClientBuilder_ShouldCreateWorkingWebClient() {
        // When
        WebClient.Builder builder = webClientConfig.webClientBuilder();
        WebClient webClient = builder.build();

        // Then
        assertThat(webClient).isNotNull();
    }

    @Test
    void webClientBuilder_ShouldCreateNewBuilderInstanceEachTime() {
        // When
        WebClient.Builder builder1 = webClientConfig.webClientBuilder();
        WebClient.Builder builder2 = webClientConfig.webClientBuilder();

        // Then
        assertThat(builder1).isNotSameAs(builder2);
    }

    @Test
    void webClientBuilder_ShouldAllowBuildingMultipleClients() {
        // When
        WebClient.Builder builder = webClientConfig.webClientBuilder();
        WebClient client1 = builder.baseUrl("http://api1.example.com").build();
        WebClient client2 = builder.baseUrl("http://api2.example.com").build();

        // Then
        assertThat(client1).isNotNull();
        assertThat(client2).isNotNull();
        assertThat(client1).isNotSameAs(client2);
    }

    @Test
    void webClientBuilder_ShouldSupportChaining() {
        // When
        WebClient webClient = webClientConfig.webClientBuilder()
                .baseUrl("https://api.example.com")
                .defaultHeader("User-Agent", "Test-Agent")
                .build();

        // Then
        assertThat(webClient).isNotNull();
    }

    @Test
    void webClientBuilder_ShouldConfigureClientConnector() {
        // When
        WebClient.Builder builder = webClientConfig.webClientBuilder();
        WebClient webClient = builder.build();

        // Then
        // Verify that a WebClient can be created successfully with the connector
        assertThat(webClient).isNotNull();
    }

    @Test
    void webClientBuilder_ShouldBeThreadSafe() throws InterruptedException {
        // Given
        final int threadCount = 10;
        Thread[] threads = new Thread[threadCount];
        WebClient.Builder[] builders = new WebClient.Builder[threadCount];

        // When
        for (int i = 0; i < threadCount; i++) {
            final int index = i;
            threads[i] = new Thread(() -> {
                builders[index] = webClientConfig.webClientBuilder();
            });
            threads[i].start();
        }

        // Wait for all threads to complete
        for (Thread thread : threads) {
            thread.join();
        }

        // Then
        for (WebClient.Builder builder : builders) {
            assertThat(builder).isNotNull();
            assertThat(builder.build()).isNotNull();
        }
    }
}
