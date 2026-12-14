package ru.autoservice.web.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import ru.autoservice.service.RepairService;
import ru.autoservice.web.dto.RepairRequest;
import ru.autoservice.web.dto.RepairResponse;
import ru.autoservice.web.dto.StatusRequest;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/repairs")
public class RepairController {
    private final RepairService repairs;

    public RepairController(RepairService repairs) {
        this.repairs = repairs;
    }

    @GetMapping
    public List<RepairResponse> listRepairs() {
        return repairs.list().stream().map(RepairResponse::from).toList();
    }

    @GetMapping("/{id}")
    public RepairResponse getRepair(@PathVariable("id") long id) {
        return RepairResponse.from(repairs.get(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RepairResponse createRepair(@Valid @RequestBody RepairRequest request) {
        return RepairResponse.from(repairs.create(request.vehicleId(), request.description(), request.cost()));
    }

    @PatchMapping("/{id}/status")
    public RepairResponse changeRepairStatus(@PathVariable("id") long id, @Valid @RequestBody StatusRequest request) {
        return RepairResponse.from(repairs.changeStatus(id, request.status()));
    }

    @GetMapping("/revenue")
    public RevenueResponse getRevenue() {
        return new RevenueResponse(repairs.revenue());
    }

    public record RevenueResponse(BigDecimal revenue) {}
}
