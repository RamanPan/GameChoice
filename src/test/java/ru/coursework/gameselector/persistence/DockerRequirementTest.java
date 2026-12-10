package ru.coursework.gameselector.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.testcontainers.DockerClientFactory;

class DockerRequirementTest {

    @Test
    @EnabledIfSystemProperty(named = "requireDocker", matches = "true")
    void dockerMustBeAvailableWhenExplicitlyRequired() {
        assertThat(DockerClientFactory.instance().isDockerAvailable())
                .as("PostgreSQL acceptance requires a working Docker daemon")
                .isTrue();
    }
}
