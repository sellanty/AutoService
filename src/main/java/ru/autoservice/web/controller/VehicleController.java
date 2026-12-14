package ru.autoservice.web.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import ru.autoservice.domain.Vehicle;
import ru.autoservice.service.RepairService;
import ru.autoservice.service.VehicleService;
import ru.autoservice.web.dto.RepairResponse;
import ru.autoservice.web.dto.VehicleRequest;

import java.util.List;

@RestController
@RequestMapping("/api/vehicles")
public class VehicleController {
    private final VehicleService vehicles;
    private final RepairService repairs;

    public VehicleController(VehicleService vehicles, RepairService repairs) {
        this.vehicles = vehicles;
        this.repairs = repairs;
    }

    @GetMapping
    public List<Vehicle> listVehicles() {
        return vehicles.list();
    }

    @GetMapping("/{id}")
    public Vehicle getVehicle(@PathVariable("id") long id) {
        return vehicles.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Vehicle createVehicle(@Valid @RequestBody VehicleRequest request) {
        return vehicles.add(request.customerId(), request.brand(), request.model(), request.year(), request.plate());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteVehicle(@PathVariable("id") long id) {
        vehicles.delete(id);
    }

    @GetMapping("/{id}/history")
    public List<RepairResponse> getVehicleHistory(@PathVariable("id") long id) {
        return repairs.history(id).stream().map(RepairResponse::from).toList();
    }
}
