package ru.coursework.gameselector.selection.infrastructure;
import org.springframework.context.annotation.*;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(PythonProperties.class)
class PythonConfiguration {
    @Bean(destroyMethod = "close") PythonSelectionEngine pythonSelectionEngine(PythonProperties properties) {
        return new PythonSelectionEngine(properties);
    }
}
