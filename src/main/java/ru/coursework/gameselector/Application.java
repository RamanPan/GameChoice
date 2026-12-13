package ru.coursework.gameselector;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;

/**
 * Запускает приложение подбора игр с аутентификацией по учётным записям из базы данных.
 * Автоматическое создание стандартного пользователя Spring Security отключено.
 */
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class Application {

    /**
     * Запускает контекст Spring Boot и встроенный веб-сервер.
     *
     * @param args параметры командной строки, передаваемые Spring Boot
     */
    public static void main(String[] args) {
        SpringApplication.run(Application.class, args);
    }
}
