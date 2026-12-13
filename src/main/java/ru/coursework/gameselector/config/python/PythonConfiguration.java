package ru.coursework.gameselector.config.python;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.*;
import ru.coursework.gameselector.client.python.PythonSelectionEngine;

/** Подключает реализацию расчётного модуля на Python к сервису подбора. */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(PythonProperties.class)
class PythonConfiguration {
    @Bean(destroyMethod = "close")
    PythonSelectionEngine pythonSelectionEngine(PythonProperties properties) {
        return new PythonSelectionEngine(properties);
    }
}
