package ru.autoservice.web.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record VehicleRequest(
        @NotNull @Positive Long customerId,
        String brand,
        String model,
        @NotNull Integer year,
        String plate) {}
