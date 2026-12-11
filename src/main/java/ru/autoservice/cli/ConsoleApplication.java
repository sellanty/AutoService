package ru.autoservice.cli;

import java.io.PrintStream;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Scanner;

public final class ConsoleApplication {
    private final Scanner input;
    private final PrintStream output;
    private final Map<String, Command> commands = new LinkedHashMap<>();
    private boolean running = true;

    public ConsoleApplication(Scanner input, PrintStream output) {
        this.input = input;
        this.output = output;
        register(new Command("help", "Список команд", this::help));
        register(new Command("exit", "Выход", () -> running = false));
    }

    public void register(Command command) {
        commands.put(command.name(), command);
    }

    public void registerAll(List<Command> entries) {
        entries.forEach(this::register);
    }

    private void help() {
        commands.values().forEach(command -> output.println(command.name() + " — " + command.description()));
    }

    public void run() {
        output.println("AutoService | help — список команд");
        while (running) {
            output.print("> ");
            if (!input.hasNextLine()) {
                break;
            }
            String name = input.nextLine().trim().toLowerCase(Locale.ROOT);
            if (name.isEmpty()) {
                continue;
            }
            Command command = commands.get(name);
            if (command == null) {
                output.println("Неизвестная команда. Введите help");
                continue;
            }
            try {
                command.execute();
            } catch (NumberFormatException e) {
                output.println("Ошибка: некорректное число");
            } catch (IllegalArgumentException | IllegalStateException e) {
                output.println("Ошибка: " + e.getMessage());
            }
        }
    }

    public String read(String prompt) {
        output.print(prompt + ": ");
        if (!input.hasNextLine()) {
            running = false;
            throw new IllegalStateException("Ввод завершён");
        }
        return input.nextLine().trim();
    }

    public long readId(String prompt) {
        return Long.parseLong(read(prompt));
    }

    public BigDecimal readMoney(String prompt) {
        return new BigDecimal(read(prompt).replace(',', '.'));
    }

    public void printList(List<?> values) {
        if (values.isEmpty()) {
            print("Нет записей");
        } else {
            values.forEach(this::print);
        }
    }

    public void print(Object value) {
        output.println(value);
    }
}
