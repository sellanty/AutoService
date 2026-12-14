package ru.autoservice.cli;

import ru.autoservice.service.CustomerService;

import java.util.List;

public record CustomerCommands(ConsoleApplication cli, CustomerService customers) {
    public List<Command> commands() {
        return List.of(
                new Command("customer-add", "Добавить клиента", this::add),
                new Command("customer-list", "Список клиентов", () -> cli.printList(customers.list()))
        );
    }

    private void add() {
        cli.print(customers.add(cli.read("ФИО"), cli.read("Телефон")));
    }
}
