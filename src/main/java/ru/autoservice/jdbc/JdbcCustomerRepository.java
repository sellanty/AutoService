package ru.autoservice.jdbc;

import ru.autoservice.domain.Customer;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public final class JdbcCustomerRepository extends JdbcRepository<Customer> {
    private static final String SAVE = """
            INSERT INTO customers (id, name, phone)
            VALUES (?, ?, ?)
            ON CONFLICT (id) DO UPDATE SET
                name = EXCLUDED.name,
                phone = EXCLUDED.phone
            """;
    private static final String FIND_BY_ID = "SELECT id, name, phone FROM customers WHERE id = ?";
    private static final String FIND_ALL = "SELECT id, name, phone FROM customers ORDER BY id";
    private static final String DELETE = "DELETE FROM customers WHERE id = ?";
    private static final String NEXT_ID = "SELECT nextval('customers_id_seq')";

    public JdbcCustomerRepository(Database database) {
        super(database, new Queries(SAVE, FIND_BY_ID, FIND_ALL, DELETE, NEXT_ID));
    }

    @Override
    protected void bind(PreparedStatement statement, Customer entity) throws SQLException {
        statement.setLong(1, entity.id());
        statement.setString(2, entity.name());
        statement.setString(3, entity.phone());
    }

    @Override
    protected Customer map(ResultSet row) throws SQLException {
        return new Customer(row.getLong("id"), row.getString("name"), row.getString("phone"));
    }
}
