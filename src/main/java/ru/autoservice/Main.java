package ru.autoservice;

import ru.autoservice.cli.ConsoleApplication;
import ru.autoservice.cli.ServiceCommands;
import ru.autoservice.domain.Customer;
import ru.autoservice.domain.Vehicle;
import ru.autoservice.domain.RepairOrder;
import ru.autoservice.inmemory.InMemoryRepository;
import ru.autoservice.jdbc.Database;
import ru.autoservice.jdbc.JdbcCustomerRepository;
import ru.autoservice.jdbc.JdbcVehicleRepository;
import ru.autoservice.jdbc.JdbcRepairOrderRepository;
import ru.autoservice.repository.Repository;
import ru.autoservice.service.CustomerService;
import ru.autoservice.service.VehicleService;
import ru.autoservice.service.RepairService;

import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        if (args.length == 1 && args[0].equals("--memory")) {
            run(new InMemoryRepository<>(Customer::id), new InMemoryRepository<>(Vehicle::id),
                    new InMemoryRepository<>(RepairOrder::id));
            return;
        }
        if (args.length != 0) {
            System.err.println("Использование: Main [--memory]");
            return;
        }
        Database database;
        try {
            database = Database.fromEnvironment();
            database.initialize();
        } catch (IllegalStateException e) {
            System.err.println(e.getMessage());
            return;
        }
        run(new JdbcCustomerRepository(database), new JdbcVehicleRepository(database),
                new JdbcRepairOrderRepository(database));
    }

    private static void run(Repository<Customer> customers, Repository<Vehicle> vehicles,
                            Repository<RepairOrder> repairs) {
        var customerService = new CustomerService(customers);
        var vehicleService = new VehicleService(vehicles, repairs, customerService);
        var repairService = new RepairService(repairs, vehicleService);
        try (Scanner scanner = new Scanner(System.in)) {
            var cli = new ConsoleApplication(scanner, System.out);
            new ServiceCommands(cli, customerService, vehicleService, repairService).register();
            cli.run();
        }
    }
}
