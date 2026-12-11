package ru.autoservice.cli;

import ru.autoservice.service.CustomerService;
import ru.autoservice.service.VehicleService;
import ru.autoservice.service.RepairService;

public class ServiceCommands {
    private final ConsoleApplication cli;
    private final CustomerService customers;
    private final VehicleService vehicles;
    private final RepairService repairs;

    public ServiceCommands(ConsoleApplication cli, CustomerService customers, VehicleService vehicles,
                           RepairService repairs) {
        this.cli = cli;
        this.customers = customers;
        this.vehicles = vehicles;
        this.repairs = repairs;
    }

    public void register() {
        cli.registerAll(new CustomerCommands(cli, customers).commands());
        cli.registerAll(new VehicleCommands(cli, vehicles).commands());
        cli.registerAll(new RepairCommands(cli, repairs).commands());
    }
}
