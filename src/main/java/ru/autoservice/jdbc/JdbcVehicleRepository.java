package ru.autoservice.jdbc;

import ru.autoservice.domain.Vehicle;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public final class JdbcVehicleRepository extends JdbcRepository<Vehicle> {
    private static final String SAVE = """
            INSERT INTO vehicles (id, customer_id, brand, model, year, plate)
            VALUES (?, ?, ?, ?, ?, ?)
            ON CONFLICT (id) DO UPDATE SET
                customer_id = EXCLUDED.customer_id,
                brand = EXCLUDED.brand,
                model = EXCLUDED.model,
                year = EXCLUDED.year,
                plate = EXCLUDED.plate
            """;
    private static final String FIND_BY_ID = "SELECT id, customer_id, brand, model, year, plate FROM vehicles WHERE id = ?";
    private static final String FIND_ALL = "SELECT id, customer_id, brand, model, year, plate FROM vehicles ORDER BY id";
    private static final String DELETE = "DELETE FROM vehicles WHERE id = ?";
    private static final String NEXT_ID = "SELECT nextval('vehicles_id_seq')";

    public JdbcVehicleRepository(Database database) {
        super(database, new Queries(SAVE, FIND_BY_ID, FIND_ALL, DELETE, NEXT_ID));
    }

    @Override
    protected void bind(PreparedStatement statement, Vehicle entity) throws SQLException {
        statement.setLong(1, entity.id());
        statement.setLong(2, entity.customerId());
        statement.setString(3, entity.brand());
        statement.setString(4, entity.model());
        statement.setInt(5, entity.year());
        statement.setString(6, entity.plate());
    }

    @Override
    protected Vehicle map(ResultSet row) throws SQLException {
        return new Vehicle(row.getLong("id"), row.getLong("customer_id"), row.getString("brand"),
                row.getString("model"), row.getInt("year"), row.getString("plate"));
    }
}
