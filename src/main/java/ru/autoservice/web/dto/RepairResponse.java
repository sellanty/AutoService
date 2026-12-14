package ru.autoservice.web.dto;

import ru.autoservice.domain.RepairOrder;
import ru.autoservice.domain.RepairStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record RepairResponse(long id, long vehicleId, String description, BigDecimal cost,
                             LocalDate date, RepairStatus status, boolean active, List<RepairStatus> allowedStatuses) {
    public static RepairResponse from(RepairOrder order) {
        return new RepairResponse(order.id(), order.vehicleId(), order.description(), order.cost(),
                order.date(), order.status(), order.isActive(), order.allowedStatuses());
    }
}
