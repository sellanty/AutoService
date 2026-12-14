package ru.autoservice;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import ru.autoservice.domain.Customer;
import ru.autoservice.domain.RepairOrder;
import ru.autoservice.domain.RepairStatus;
import ru.autoservice.domain.Vehicle;
import ru.autoservice.jdbc.Database;
import ru.autoservice.jdbc.JdbcCustomerRepository;
import ru.autoservice.jdbc.JdbcRepairOrderRepository;
import ru.autoservice.jdbc.JdbcVehicleRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@EnabledIfEnvironmentVariable(named = "TEST_DB_URL", matches = ".+")
class JdbcRepositoryTest {
    @Test
    void persistsDataAndEnforcesConstraints() {
        var database = new Database(System.getenv("TEST_DB_URL"),
                System.getenv().getOrDefault("TEST_DB_USER", "postgres"),
                System.getenv().getOrDefault("TEST_DB_PASSWORD", ""));
        database.initialize();
        var customers = new JdbcCustomerRepository(database);
        var vehicles = new JdbcVehicleRepository(database);
        var repairs = new JdbcRepairOrderRepository(database);
        long customerId = customers.nextId();
        long vehicleId = vehicles.nextId();
        long orderId = repairs.nextId();
        String plate = "TEST-" + UUID.randomUUID();
        var customer = new Customer(customerId, "Test customer", "+79991234567");
        var vehicle = new Vehicle(vehicleId, customerId, "BMW", "E46", 2003, plate);
        var order = new RepairOrder(orderId, vehicleId, "Oil change", new BigDecimal("8500.50"),
                LocalDate.now(), RepairStatus.CREATED);
        try {
            customers.save(customer);
            vehicles.save(vehicle);
            repairs.save(order);

            // Recreate repositories and run initialization again, as on restart.
            database.initialize();
            assertEquals(customer, new JdbcCustomerRepository(database).findById(customerId).orElseThrow());
            assertEquals(vehicle, new JdbcVehicleRepository(database).findById(vehicleId).orElseThrow());
            assertEquals(order, new JdbcRepairOrderRepository(database).findById(orderId).orElseThrow());
            assertTrue(customers.findAll().contains(customer));
            assertTrue(customers.nextId() > customerId);

            long duplicateVehicleId = vehicles.nextId();
            assertThrows(IllegalStateException.class, () -> vehicles.save(
                    new Vehicle(duplicateVehicleId, customerId, "Audi", "A4", 2010, plate)));
            long duplicateOrderId = repairs.nextId();
            assertThrows(IllegalStateException.class, () -> repairs.save(
                    new RepairOrder(duplicateOrderId, vehicleId, "Other repair", BigDecimal.ONE,
                            LocalDate.now(), RepairStatus.CREATED)));
            assertThrows(IllegalStateException.class, () -> vehicles.deleteById(vehicleId));

            var completed = order.changeStatus(RepairStatus.IN_PROGRESS).changeStatus(RepairStatus.COMPLETED);
            repairs.save(completed);
            assertEquals(completed, new JdbcRepairOrderRepository(database).findById(orderId).orElseThrow());
            repairs.deleteById(orderId);
            assertTrue(repairs.findById(orderId).isEmpty());
        } finally {
            repairs.deleteById(orderId);
            vehicles.deleteById(vehicleId);
            customers.deleteById(customerId);
        }
    }
}
