package ru.autoservice.cli;

import ru.autoservice.service.VehicleService;

import java.util.List;

public record VehicleCommands(ConsoleApplication cli, VehicleService vehicles) {
    public List<Command> commands() {
        return List.of(
                new Command("vehicle-add", "Добавить автомобиль", this::add),
                new Command("vehicle-list", "Список автомобилей", () -> cli.printList(vehicles.list())),
                new Command("vehicle-get", "Найти автомобиль", () -> cli.print(vehicles.get(cli.readId("ID автомобиля")))),
                new Command("vehicle-delete", "Удалить автомобиль", this::delete)
        );
    }

    private void add() {
        cli.print(vehicles.add(cli.readId("ID клиента"), cli.read("Марка"), cli.read("Модель"),
                Integer.parseInt(cli.read("Год выпуска")), cli.read("Госномер")));
    }

    private void delete() {
        vehicles.delete(cli.readId("ID автомобиля"));
        cli.print("Автомобиль удалён");
    }
}
