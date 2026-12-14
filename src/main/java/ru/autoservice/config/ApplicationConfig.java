package ru.autoservice.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import ru.autoservice.domain.Customer;
import ru.autoservice.domain.RepairOrder;
import ru.autoservice.domain.Vehicle;
import ru.autoservice.inmemory.InMemoryRepository;
import ru.autoservice.jdbc.Database;
import ru.autoservice.jdbc.JdbcCustomerRepository;
import ru.autoservice.jdbc.JdbcRepairOrderRepository;
import ru.autoservice.jdbc.JdbcVehicleRepository;
import ru.autoservice.repository.Repository;
import ru.autoservice.service.CustomerService;
import ru.autoservice.service.RepairService;
import ru.autoservice.service.VehicleService;

@Configuration
public class ApplicationConfig {
    @Bean(initMethod = "initialize")
    @Profile("!memory")
    Database database(@Value("${autoservice.db.url}") String url,
                      @Value("${autoservice.db.user}") String user,
                      @Value("${autoservice.db.password}") String password) {
        if (password.isBlank()) {
            throw new IllegalStateException("Укажите DB_PASSWORD в настройках запуска");
        }
        return new Database(url, user, password);
    }

    @Bean
    @Profile("!memory")
    Repository<Customer> jdbcCustomers(Database database) {
        return new JdbcCustomerRepository(database);
    }

    @Bean
    @Profile("!memory")
    Repository<Vehicle> jdbcVehicles(Database database) {
        return new JdbcVehicleRepository(database);
    }

    @Bean
    @Profile("!memory")
    Repository<RepairOrder> jdbcRepairs(Database database) {
        return new JdbcRepairOrderRepository(database);
    }

    @Bean
    @Profile("memory")
    Repository<Customer> memoryCustomers() {
        return new InMemoryRepository<>(Customer::id);
    }

    @Bean
    @Profile("memory")
    Repository<Vehicle> memoryVehicles() {
        return new InMemoryRepository<>(Vehicle::id);
    }

    @Bean
    @Profile("memory")
    Repository<RepairOrder> memoryRepairs() {
        return new InMemoryRepository<>(RepairOrder::id);
    }

    @Bean
    CustomerService customerService(Repository<Customer> customers) {
        return new CustomerService(customers);
    }

    @Bean
    VehicleService vehicleService(Repository<Vehicle> vehicles, Repository<RepairOrder> repairs,
                                  CustomerService customers) {
        return new VehicleService(vehicles, repairs, customers);
    }

    @Bean
    RepairService repairService(Repository<RepairOrder> repairs, VehicleService vehicles) {
        return new RepairService(repairs, vehicles);
    }
}
