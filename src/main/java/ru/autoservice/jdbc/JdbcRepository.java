package ru.autoservice.jdbc;

import ru.autoservice.repository.Repository;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public abstract class JdbcRepository<T> implements Repository<T> {
    private final Database database;
    private final Queries queries;

    protected record Queries(String save, String findById, String findAll, String delete, String nextId) {}

    protected JdbcRepository(Database database, Queries queries) {
        this.database = database;
        this.queries = queries;
    }

    protected abstract void bind(PreparedStatement statement, T entity) throws SQLException;
    protected abstract T map(ResultSet row) throws SQLException;

    @Override
    public T save(T entity) {
        try (var connection = database.open(); var statement = connection.prepareStatement(queries.save())) {
            bind(statement, entity);
            statement.executeUpdate();
            return entity;
        } catch (SQLException e) {
            throw failure(e);
        }
    }

    @Override
    public Optional<T> findById(long id) {
        try (var connection = database.open(); var statement = connection.prepareStatement(queries.findById())) {
            statement.setLong(1, id);
            try (var rows = statement.executeQuery()) {
                return rows.next() ? Optional.of(map(rows)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw failure(e);
        }
    }

    @Override
    public List<T> findAll() {
        try (var connection = database.open(); var statement = connection.prepareStatement(queries.findAll());
             var rows = statement.executeQuery()) {
            List<T> result = new ArrayList<>();
            while (rows.next()) {
                result.add(map(rows));
            }
            return result;
        } catch (SQLException e) {
            throw failure(e);
        }
    }

    @Override
    public void deleteById(long id) {
        try (var connection = database.open(); var statement = connection.prepareStatement(queries.delete())) {
            statement.setLong(1, id);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw failure(e);
        }
    }

    @Override
    public long nextId() {
        try (var connection = database.open(); var statement = connection.prepareStatement(queries.nextId());
             var rows = statement.executeQuery()) {
            if (!rows.next()) {
                throw new IllegalStateException("Не удалось получить ID");
            }
            return rows.getLong(1);
        } catch (SQLException e) {
            throw failure(e);
        }
    }

    private IllegalStateException failure(SQLException e) {
        return new IllegalStateException("Ошибка работы с PostgreSQL: " + e.getMessage(), e);
    }
}
