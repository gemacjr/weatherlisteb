package com.weather.scorelistweb.config;

import graphql.scalars.ExtendedScalars;
import graphql.schema.GraphQLScalarType;
import graphql.schema.idl.RuntimeWiring;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.graphql.execution.RuntimeWiringConfigurer;

import static org.assertj.core.api.Assertions.assertThat;

class GraphQLConfigTest {

    private GraphQLConfig graphQLConfig;

    @BeforeEach
    void setUp() {
        graphQLConfig = new GraphQLConfig();
    }

    @Test
    void runtimeWiringConfigurer_ShouldReturnConfiguredConfigurer() {
        // When
        RuntimeWiringConfigurer configurer = graphQLConfig.runtimeWiringConfigurer();

        // Then
        assertThat(configurer).isNotNull();
    }

    @Test
    void runtimeWiringConfigurer_ShouldRegisterGraphQLLongScalar() {
        // Given
        RuntimeWiringConfigurer configurer = graphQLConfig.runtimeWiringConfigurer();
        RuntimeWiring.Builder builder = RuntimeWiring.newRuntimeWiring();

        // When
        configurer.configure(builder);
        RuntimeWiring runtimeWiring = builder.build();

        // Then
        GraphQLScalarType longScalar = runtimeWiring.getScalars().get("Long");
        assertThat(longScalar).isNotNull();
        assertThat(longScalar).isEqualTo(ExtendedScalars.GraphQLLong);
    }

    @Test
    void runtimeWiringConfigurer_ShouldConfigureScalarWithCorrectName() {
        // Given
        RuntimeWiringConfigurer configurer = graphQLConfig.runtimeWiringConfigurer();
        RuntimeWiring.Builder builder = RuntimeWiring.newRuntimeWiring();

        // When
        configurer.configure(builder);
        RuntimeWiring runtimeWiring = builder.build();

        // Then
        GraphQLScalarType longScalar = runtimeWiring.getScalars().get("Long");
        assertThat(longScalar.getName()).isEqualTo("Long");
    }

    @Test
    void runtimeWiringConfigurer_ShouldCreateNewInstanceEachTime() {
        // When
        RuntimeWiringConfigurer configurer1 = graphQLConfig.runtimeWiringConfigurer();
        RuntimeWiringConfigurer configurer2 = graphQLConfig.runtimeWiringConfigurer();

        // Then
        assertThat(configurer1).isNotSameAs(configurer2);
    }

    @Test
    void runtimeWiringConfigurer_ShouldBeApplicableToRuntimeWiringBuilder() {
        // Given
        RuntimeWiringConfigurer configurer = graphQLConfig.runtimeWiringConfigurer();
        RuntimeWiring.Builder builder = RuntimeWiring.newRuntimeWiring();

        // When
        configurer.configure(builder);
        RuntimeWiring runtimeWiring = builder.build();

        // Then
        assertThat(runtimeWiring).isNotNull();
        assertThat(runtimeWiring.getScalars()).isNotEmpty();
    }

    @Test
    void runtimeWiringConfigurer_ScalarsShouldIncludeExtendedScalarsLong() {
        // Given
        RuntimeWiringConfigurer configurer = graphQLConfig.runtimeWiringConfigurer();
        RuntimeWiring.Builder builder = RuntimeWiring.newRuntimeWiring();

        // When
        configurer.configure(builder);
        RuntimeWiring runtimeWiring = builder.build();

        // Then
        assertThat(runtimeWiring.getScalars()).containsKey("Long");
        GraphQLScalarType longScalar = runtimeWiring.getScalars().get("Long");
        assertThat(longScalar.getCoercing()).isNotNull();
    }

    @Test
    void runtimeWiringConfigurer_ShouldAllowMultipleConfigurationsOnSameBuilder() {
        // Given
        RuntimeWiringConfigurer configurer1 = graphQLConfig.runtimeWiringConfigurer();
        RuntimeWiringConfigurer configurer2 = graphQLConfig.runtimeWiringConfigurer();
        RuntimeWiring.Builder builder = RuntimeWiring.newRuntimeWiring();

        // When
        configurer1.configure(builder);
        configurer2.configure(builder);
        RuntimeWiring runtimeWiring = builder.build();

        // Then
        assertThat(runtimeWiring.getScalars()).containsKey("Long");
    }

    @Test
    void graphQLLongScalar_ShouldBeExtendedScalarsLongType() {
        // Given
        RuntimeWiringConfigurer configurer = graphQLConfig.runtimeWiringConfigurer();
        RuntimeWiring.Builder builder = RuntimeWiring.newRuntimeWiring();

        // When
        configurer.configure(builder);
        RuntimeWiring runtimeWiring = builder.build();
        GraphQLScalarType registeredScalar = runtimeWiring.getScalars().get("Long");

        // Then
        // Verify it's the Extended Scalars Long type
        assertThat(registeredScalar).isSameAs(ExtendedScalars.GraphQLLong);
    }
}
