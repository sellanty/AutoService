package ru.autoservice.jdbc;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public final class Database {
    private static final String SCHEMA = "/db/schema.sql";
    private final String url;
    private final String user;
    private final String password;

    public Database(String url, String user, String password) {
        this.url = url;
        this.user = user;
        this.password = password;
    }

    public static Database fromEnvironment() {
        String password = System.getenv("DB_PASSWORD");
        if (password == null) {
            throw new IllegalStateException("Укажите DB_PASSWORD в настройках запуска");
        }
        Properties defaults = new Properties();
        try (var input = Database.class.getResourceAsStream("/db/defaults.properties")) {
            if (input == null) {
                throw new IllegalStateException("Не найден файл настроек базы данных");
            }
            defaults.load(input);
        } catch (IOException e) {
            throw new IllegalStateException("Не удалось прочитать настройки базы данных", e);
        }
        return new Database(
                System.getenv().getOrDefault("DB_URL", defaults.getProperty("db.default.url")),
                System.getenv().getOrDefault("DB_USER", defaults.getProperty("db.default.user")), password);
    }

    public Connection open() throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }

    public void initialize() {
        try (var input = Database.class.getResourceAsStream(SCHEMA)) {
            if (input == null) {
                throw new IllegalStateException("Не найден файл " + SCHEMA);
            }
            String sql = new String(input.readAllBytes(), StandardCharsets.UTF_8);
            try (var connection = open(); var statement = connection.createStatement()) {
                connection.setAutoCommit(false);
                try {
                    for (String command : sql.split(";")) {
                        if (!command.isBlank()) {
                            statement.execute(command);
                        }
                    }
                    connection.commit();
                } catch (SQLException e) {
                    connection.rollback();
                    throw e;
                }
            }
        } catch (IOException | SQLException e) {
            throw new IllegalStateException("Не удалось подготовить PostgreSQL: " + e.getMessage(), e);
        }
    }
}
