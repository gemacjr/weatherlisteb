package com.weather.scorelistweb.config;

import io.micrometer.core.aop.TimedAspect;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.binder.jvm.JvmMemoryMetrics;
import io.micrometer.core.instrument.binder.jvm.JvmThreadMetrics;
import io.micrometer.core.instrument.binder.system.ProcessorMetrics;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class MetricsConfigTest {

    private MetricsConfig metricsConfig;
    private MeterRegistry meterRegistry;

    @BeforeEach
    void setUp() {
        metricsConfig = new MetricsConfig();
        meterRegistry = new SimpleMeterRegistry();
    }

    @Test
    void timedAspect_ShouldReturnConfiguredTimedAspect() {
        // When
        TimedAspect timedAspect = metricsConfig.timedAspect(meterRegistry);

        // Then
        assertThat(timedAspect).isNotNull();
    }

    @Test
    void timedAspect_ShouldCreateNewInstanceEachTime() {
        // When
        TimedAspect aspect1 = metricsConfig.timedAspect(meterRegistry);
        TimedAspect aspect2 = metricsConfig.timedAspect(meterRegistry);

        // Then
        assertThat(aspect1).isNotSameAs(aspect2);
    }

    @Test
    void jvmMemoryMetrics_ShouldReturnConfiguredMetrics() {
        // When
        JvmMemoryMetrics jvmMemoryMetrics = metricsConfig.jvmMemoryMetrics();

        // Then
        assertThat(jvmMemoryMetrics).isNotNull();
    }

    @Test
    void jvmMemoryMetrics_ShouldBindToRegistry() {
        // Given
        JvmMemoryMetrics jvmMemoryMetrics = metricsConfig.jvmMemoryMetrics();

        // When
        jvmMemoryMetrics.bindTo(meterRegistry);

        // Then
        assertThat(meterRegistry.getMeters()).isNotEmpty();
        assertThat(meterRegistry.getMeters().stream()
                .anyMatch(meter -> meter.getId().getName().startsWith("jvm.memory")))
                .isTrue();
    }

    @Test
    void jvmThreadMetrics_ShouldReturnConfiguredMetrics() {
        // When
        JvmThreadMetrics jvmThreadMetrics = metricsConfig.jvmThreadMetrics();

        // Then
        assertThat(jvmThreadMetrics).isNotNull();
    }

    @Test
    void jvmThreadMetrics_ShouldBindToRegistry() {
        // Given
        JvmThreadMetrics jvmThreadMetrics = metricsConfig.jvmThreadMetrics();

        // When
        jvmThreadMetrics.bindTo(meterRegistry);

        // Then
        assertThat(meterRegistry.getMeters()).isNotEmpty();
        assertThat(meterRegistry.getMeters().stream()
                .anyMatch(meter -> meter.getId().getName().startsWith("jvm.threads")))
                .isTrue();
    }

    @Test
    void processorMetrics_ShouldReturnConfiguredMetrics() {
        // When
        ProcessorMetrics processorMetrics = metricsConfig.processorMetrics();

        // Then
        assertThat(processorMetrics).isNotNull();
    }

    @Test
    void processorMetrics_ShouldBindToRegistry() {
        // Given
        ProcessorMetrics processorMetrics = metricsConfig.processorMetrics();

        // When
        processorMetrics.bindTo(meterRegistry);

        // Then
        assertThat(meterRegistry.getMeters()).isNotEmpty();
        assertThat(meterRegistry.getMeters().stream()
                .anyMatch(meter -> meter.getId().getName().startsWith("system.cpu")))
                .isTrue();
    }

    @Test
    void allMetricBinders_ShouldCreateNewInstancesEachTime() {
        // When
        JvmMemoryMetrics memory1 = metricsConfig.jvmMemoryMetrics();
        JvmMemoryMetrics memory2 = metricsConfig.jvmMemoryMetrics();
        JvmThreadMetrics thread1 = metricsConfig.jvmThreadMetrics();
        JvmThreadMetrics thread2 = metricsConfig.jvmThreadMetrics();
        ProcessorMetrics processor1 = metricsConfig.processorMetrics();
        ProcessorMetrics processor2 = metricsConfig.processorMetrics();

        // Then
        assertThat(memory1).isNotSameAs(memory2);
        assertThat(thread1).isNotSameAs(thread2);
        assertThat(processor1).isNotSameAs(processor2);
    }

    @Test
    void allMetricBinders_ShouldWorkTogether() {
        // Given
        JvmMemoryMetrics jvmMemoryMetrics = metricsConfig.jvmMemoryMetrics();
        JvmThreadMetrics jvmThreadMetrics = metricsConfig.jvmThreadMetrics();
        ProcessorMetrics processorMetrics = metricsConfig.processorMetrics();

        // When
        jvmMemoryMetrics.bindTo(meterRegistry);
        jvmThreadMetrics.bindTo(meterRegistry);
        processorMetrics.bindTo(meterRegistry);

        // Then
        assertThat(meterRegistry.getMeters()).hasSizeGreaterThan(3);

        // Verify all metric types are present
        boolean hasMemoryMetrics = meterRegistry.getMeters().stream()
                .anyMatch(meter -> meter.getId().getName().startsWith("jvm.memory"));
        boolean hasThreadMetrics = meterRegistry.getMeters().stream()
                .anyMatch(meter -> meter.getId().getName().startsWith("jvm.threads"));
        boolean hasProcessorMetrics = meterRegistry.getMeters().stream()
                .anyMatch(meter -> meter.getId().getName().startsWith("system.cpu"));

        assertThat(hasMemoryMetrics).isTrue();
        assertThat(hasThreadMetrics).isTrue();
        assertThat(hasProcessorMetrics).isTrue();
    }
}
