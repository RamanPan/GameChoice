package ru.coursework.gameselector.scenario.application;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ScenarioCopyRequest(@Size(max = 200) @Pattern(regexp = "(?s).*\\S.*") String name) { }
