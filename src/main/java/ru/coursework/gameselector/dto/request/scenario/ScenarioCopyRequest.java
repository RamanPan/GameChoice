package ru.coursework.gameselector.dto.request.scenario;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ScenarioCopyRequest(@Size(max = 200) @Pattern(regexp = "(?s).*\\S.*") String name) {}
