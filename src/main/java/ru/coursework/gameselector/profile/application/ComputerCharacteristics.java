package ru.coursework.gameselector.profile.application;

import java.math.BigDecimal;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Size;

public record ComputerCharacteristics(
        @Size(max = 120) String cpu,
        @Size(max = 120) String gpu,
        @DecimalMin("0") @DecimalMax("1048576") BigDecimal ramGb,
        @DecimalMin("0") @DecimalMax("1048576") BigDecimal diskGb) {
}
