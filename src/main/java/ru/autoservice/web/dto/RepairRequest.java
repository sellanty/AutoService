package ru.autoservice.web.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;

public record RepairRequest(@NotNull @Positive Long vehicleId, String description, BigDecimal cost) {}
