package ru.autoservice.web.dto;

import jakarta.validation.constraints.NotNull;
import ru.autoservice.domain.RepairStatus;

public record StatusRequest(@NotNull RepairStatus status) {}
