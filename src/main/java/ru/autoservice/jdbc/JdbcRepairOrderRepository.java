package ru.autoservice.jdbc;

import ru.autoservice.domain.RepairOrder;
import ru.autoservice.domain.RepairStatus;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;

public final class JdbcRepairOrderRepository extends JdbcRepository<RepairOrder> {
    private static final String SAVE = """
            INSERT INTO repair_orders (id, vehicle_id, description, cost, repair_date, status)
            VALUES (?, ?, ?, ?, ?, ?)
            ON CONFLICT (id) DO UPDATE SET
                vehicle_id = EXCLUDED.vehicle_id,
                description = EXCLUDED.description,
                cost = EXCLUDED.cost,
                repair_date = EXCLUDED.repair_date,
                status = EXCLUDED.status
            """;
    private static final String FIND_BY_ID = "SELECT id, vehicle_id, description, cost, repair_date, status FROM repair_orders WHERE id = ?";
    private static final String FIND_ALL = "SELECT id, vehicle_id, description, cost, repair_date, status FROM repair_orders ORDER BY id";
    private static final String DELETE = "DELETE FROM repair_orders WHERE id = ?";
    private static final String NEXT_ID = "SELECT nextval('repair_orders_id_seq')";

    public JdbcRepairOrderRepository(Database database) {
        super(database, new Queries(SAVE, FIND_BY_ID, FIND_ALL, DELETE, NEXT_ID));
    }

    @Override
    protected void bind(PreparedStatement statement, RepairOrder entity) throws SQLException {
        statement.setLong(1, entity.id());
        statement.setLong(2, entity.vehicleId());
        statement.setString(3, entity.description());
        statement.setBigDecimal(4, entity.cost());
        statement.setObject(5, entity.date());
        statement.setString(6, entity.status().name());
    }

    @Override
    protected RepairOrder map(ResultSet row) throws SQLException {
        return new RepairOrder(row.getLong("id"), row.getLong("vehicle_id"), row.getString("description"),
                row.getBigDecimal("cost"), row.getObject("repair_date", LocalDate.class), RepairStatus.valueOf(row.getString("status")));
    }
}
