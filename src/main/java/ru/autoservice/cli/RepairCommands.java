package ru.autoservice.cli;

import ru.autoservice.domain.RepairStatus;
import ru.autoservice.service.RepairService;

import java.util.List;

public record RepairCommands(ConsoleApplication cli, RepairService repairs) {
    public List<Command> commands() {
        return List.of(
                new Command("repair-create", "Создать заказ", this::create),
                new Command("repair-list", "Список заказов", () -> cli.printList(repairs.list())),
                new Command("repair-start", "Начать ремонт", () -> changeStatus(RepairStatus.IN_PROGRESS)),
                new Command("repair-complete", "Завершить ремонт", () -> changeStatus(RepairStatus.COMPLETED)),
                new Command("repair-cancel", "Отменить заказ", () -> changeStatus(RepairStatus.CANCELLED)),
                new Command("history", "История ремонта автомобиля", this::history),
                new Command("revenue", "Выручка по завершённым заказам", () -> cli.print(repairs.revenue() + " руб."))
        );
    }

    private void create() {
        cli.print(repairs.create(cli.readId("ID автомобиля"), cli.read("Описание работ"), cli.readMoney("Стоимость")));
    }

    private void history() {
        cli.printList(repairs.history(cli.readId("ID автомобиля")));
    }

    private void changeStatus(RepairStatus status) {
        cli.print(repairs.changeStatus(cli.readId("ID заказа"), status));
    }
}
