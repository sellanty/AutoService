CREATE TABLE IF NOT EXISTS customers (
    id BIGSERIAL PRIMARY KEY,
    name TEXT NOT NULL CHECK (btrim(name) <> ''),
    phone TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS vehicles (
    id BIGSERIAL PRIMARY KEY,
    customer_id BIGINT NOT NULL REFERENCES customers(id),
    brand TEXT NOT NULL,
    model TEXT NOT NULL,
    year INTEGER NOT NULL CHECK (year >= 1886),
    plate TEXT NOT NULL UNIQUE
);

CREATE TABLE IF NOT EXISTS repair_orders (
    id BIGSERIAL PRIMARY KEY,
    vehicle_id BIGINT NOT NULL REFERENCES vehicles(id),
    description TEXT NOT NULL,
    cost NUMERIC NOT NULL CHECK (cost >= 0 AND scale(cost) <= 2),
    repair_date DATE NOT NULL,
    status TEXT NOT NULL CHECK (status IN ('CREATED', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED'))
);

CREATE UNIQUE INDEX IF NOT EXISTS one_active_repair_per_vehicle
    ON repair_orders (vehicle_id) WHERE status IN ('CREATED', 'IN_PROGRESS');
