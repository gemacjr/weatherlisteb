package com.weather.scorelistweb.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.support.WebExchangeBindException;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler globalExceptionHandler;

    @BeforeEach
    void setUp() {
        globalExceptionHandler = new GlobalExceptionHandler();
    }

    @Test
    void handleValidationException_ShouldReturnBadRequestWithFieldErrors() {
        // Given
        Object target = new Object();
        BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(target, "testObject");
        bindingResult.addError(new FieldError("testObject", "city", "City name is required"));
        bindingResult.addError(new FieldError("testObject", "units", "Invalid units"));

        WebExchangeBindException exception = new WebExchangeBindException(null, bindingResult);

        // When
        Mono<ResponseEntity<Map<String, Object>>> result =
                globalExceptionHandler.handleValidationException(exception);

        // Then
        StepVerifier.create(result)
                .assertNext(response -> {
                    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
                    assertThat(response.getBody()).isNotNull();

                    Map<String, Object> body = response.getBody();
                    assertThat(body.get("status")).isEqualTo(400);
                    assertThat(body.get("error")).isEqualTo("Validation Failed");
                    assertThat(body.get("timestamp")).isNotNull();

                    @SuppressWarnings("unchecked")
                    Map<String, String> fieldErrors = (Map<String, String>) body.get("fieldErrors");
                    assertThat(fieldErrors).hasSize(2);
                    assertThat(fieldErrors.get("city")).isEqualTo("City name is required");
                    assertThat(fieldErrors.get("units")).isEqualTo("Invalid units");
                })
                .verifyComplete();
    }

    @Test
    void handleValidationException_WithSingleFieldError_ShouldReturnCorrectResponse() {
        // Given
        Object target = new Object();
        BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(target, "weatherRequest");
        bindingResult.addError(new FieldError("weatherRequest", "city", "must not be blank"));

        WebExchangeBindException exception = new WebExchangeBindException(null, bindingResult);

        // When
        Mono<ResponseEntity<Map<String, Object>>> result =
                globalExceptionHandler.handleValidationException(exception);

        // Then
        StepVerifier.create(result)
                .assertNext(response -> {
                    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);

                    @SuppressWarnings("unchecked")
                    Map<String, String> fieldErrors =
                            (Map<String, String>) response.getBody().get("fieldErrors");
                    assertThat(fieldErrors).hasSize(1);
                    assertThat(fieldErrors.get("city")).isEqualTo("must not be blank");
                })
                .verifyComplete();
    }

    @Test
    void handleWebClientException_NotFound_ShouldReturn404() {
        // Given
        WebClientResponseException exception = WebClientResponseException.create(
                404,
                "Not Found",
                null,
                "City not found".getBytes(StandardCharsets.UTF_8),
                StandardCharsets.UTF_8
        );

        // When
        Mono<ResponseEntity<Map<String, Object>>> result =
                globalExceptionHandler.handleWebClientException(exception);

        // Then
        StepVerifier.create(result)
                .assertNext(response -> {
                    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
                    assertThat(response.getBody()).isNotNull();

                    Map<String, Object> body = response.getBody();
                    assertThat(body.get("status")).isEqualTo(404);
                    assertThat(body.get("error")).isEqualTo("External API Error");
                    assertThat(body.get("timestamp")).isNotNull();
                    assertThat(body.get("message")).isNotNull();
                })
                .verifyComplete();
    }

    @Test
    void handleWebClientException_ServiceUnavailable_ShouldReturn503() {
        // Given
        WebClientResponseException exception = WebClientResponseException.create(
                503,
                "Service Unavailable",
                null,
                "External service is down".getBytes(StandardCharsets.UTF_8),
                StandardCharsets.UTF_8
        );

        // When
        Mono<ResponseEntity<Map<String, Object>>> result =
                globalExceptionHandler.handleWebClientException(exception);

        // Then
        StepVerifier.create(result)
                .assertNext(response -> {
                    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
                    assertThat(response.getBody()).isNotNull();

                    Map<String, Object> body = response.getBody();
                    assertThat(body.get("status")).isEqualTo(503);
                    assertThat(body.get("error")).isEqualTo("External API Error");
                })
                .verifyComplete();
    }

    @Test
    void handleWebClientException_Unauthorized_ShouldReturn401() {
        // Given
        WebClientResponseException exception = WebClientResponseException.create(
                401,
                "Unauthorized",
                null,
                "Invalid API key".getBytes(StandardCharsets.UTF_8),
                StandardCharsets.UTF_8
        );

        // When
        Mono<ResponseEntity<Map<String, Object>>> result =
                globalExceptionHandler.handleWebClientException(exception);

        // Then
        StepVerifier.create(result)
                .assertNext(response -> {
                    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
                    assertThat(response.getBody().get("status")).isEqualTo(401);
                })
                .verifyComplete();
    }

    @Test
    void handleGenericException_ShouldReturn500() {
        // Given
        Exception exception = new RuntimeException("Unexpected error occurred");

        // When
        Mono<ResponseEntity<Map<String, Object>>> result =
                globalExceptionHandler.handleGenericException(exception);

        // Then
        StepVerifier.create(result)
                .assertNext(response -> {
                    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
                    assertThat(response.getBody()).isNotNull();

                    Map<String, Object> body = response.getBody();
                    assertThat(body.get("status")).isEqualTo(500);
                    assertThat(body.get("error")).isEqualTo("Internal Server Error");
                    assertThat(body.get("message")).isEqualTo("An unexpected error occurred");
                    assertThat(body.get("timestamp")).isNotNull();
                })
                .verifyComplete();
    }

    @Test
    void handleGenericException_NullPointerException_ShouldReturn500() {
        // Given
        Exception exception = new NullPointerException("Null value encountered");

        // When
        Mono<ResponseEntity<Map<String, Object>>> result =
                globalExceptionHandler.handleGenericException(exception);

        // Then
        StepVerifier.create(result)
                .assertNext(response -> {
                    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
                    assertThat(response.getBody().get("error")).isEqualTo("Internal Server Error");
                })
                .verifyComplete();
    }

    @Test
    void handleGenericException_IllegalArgumentException_ShouldReturn500() {
        // Given
        Exception exception = new IllegalArgumentException("Invalid argument provided");

        // When
        Mono<ResponseEntity<Map<String, Object>>> result =
                globalExceptionHandler.handleGenericException(exception);

        // Then
        StepVerifier.create(result)
                .assertNext(response -> {
                    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
                    Map<String, Object> body = response.getBody();
                    assertThat(body.get("message")).isEqualTo("An unexpected error occurred");
                })
                .verifyComplete();
    }
}
