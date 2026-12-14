package ru.autoservice.jdbc;

import java.sql.SQLException;

public final class StorageException extends IllegalStateException {
    private static final long serialVersionUID = 1L;
    private final String sqlState;

    public StorageException(SQLException cause) {
        super("Ошибка работы с PostgreSQL", cause);
        this.sqlState = cause.getSQLState();
    }

    public boolean isConstraintViolation() {
        return sqlState != null && sqlState.startsWith("23");
    }
}
