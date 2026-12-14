package ru.autoservice.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record RepairOrder(long id, long vehicleId, String description, BigDecimal cost,
                          LocalDate date, RepairStatus status) {
    public RepairOrder changeStatus(RepairStatus next) {
        if (next == null || !allowedStatuses().contains(next)) {
            throw new IllegalStateException("Недопустимый переход статуса");
        }
        return new RepairOrder(id, vehicleId, description, cost, date, next);
    }

    public boolean isActive() {
        return !allowedStatuses().isEmpty();
    }

    public List<RepairStatus> allowedStatuses() {
        return switch (status) {
            case CREATED -> List.of(RepairStatus.IN_PROGRESS, RepairStatus.CANCELLED);
            case IN_PROGRESS -> List.of(RepairStatus.COMPLETED, RepairStatus.CANCELLED);
            case COMPLETED, CANCELLED -> List.of();
        };
    }
}
