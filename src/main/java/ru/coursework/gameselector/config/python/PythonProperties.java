package ru.coursework.gameselector.config.python;

import java.nio.file.*;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Задаёт команду запуска Python, время ожидания и ограничения на число процессов и размер передаваемых
 * данных.
 */
@ConfigurationProperties("app.python")
public record PythonProperties(
        String executable,
        String script,
        Duration timeout,
        int maxStdinBytes,
        int maxStdoutBytes,
        int maxStderrBytes,
        int maxProcesses) {
    public PythonProperties {
        if (executable == null
                || executable.isBlank()
                || script == null
                || script.isBlank()
                || !Files.isRegularFile(Path.of(script))
                || timeout == null
                || timeout.isNegative()
                || timeout.isZero()
                || timeout.compareTo(Duration.ofSeconds(5)) > 0
                || maxStdinBytes < 1
                || maxStdinBytes > 16777216
                || maxStdoutBytes < 1
                || maxStdoutBytes > 16777216
                || maxStderrBytes < 1
                || maxStderrBytes > 65536
                || maxProcesses < 1
                || maxProcesses > 8) {
            throw new IllegalArgumentException("Invalid Python engine configuration");
        }
    }
}
