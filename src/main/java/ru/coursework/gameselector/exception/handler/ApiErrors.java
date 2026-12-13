package ru.coursework.gameselector.exception.handler;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Clock;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import ru.coursework.gameselector.dto.response.ApiError;

/** Формирует единое представление ошибок REST API и записывает его в HTTP-ответ. */
@Component
public class ApiErrors {
    private final ObjectMapper mapper;
    private final Clock clock;

    public ApiErrors(ObjectMapper mapper, Clock clock) {
        this.mapper = mapper;
        this.clock = clock;
    }

    public ApiError body(String code, String message, String path, Map<String, String> fields) {
        return new ApiError(code, message, clock.instant(), path, fields);
    }

    public void write(
            HttpServletRequest request, HttpServletResponse response, HttpStatus status, String code, String message)
            throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setHeader("Cache-Control", "no-store");
        mapper.writeValue(response.getOutputStream(), body(code, message, request.getRequestURI(), Map.of()));
    }
}
