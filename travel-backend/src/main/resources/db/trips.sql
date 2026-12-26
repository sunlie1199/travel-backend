-- 独立旅行实例。相同目的地可以重复出行，公开足迹不随私人行程变化。
CREATE TABLE IF NOT EXISTS trips (
    id CHAR(36) PRIMARY KEY,
    owner_id BIGINT NOT NULL,
    title VARCHAR(80) NOT NULL,
    origin VARCHAR(80) NOT NULL,
    destination VARCHAR(100) NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    companions VARCHAR(200) NOT NULL,
    preferences VARCHAR(1000) NOT NULL,
    budget DECIMAL(12,2) NOT NULL,
    status VARCHAR(16) NOT NULL,
    revision INT NOT NULL DEFAULT 1,
    INDEX idx_trips_owner (owner_id,start_date,id),
    FOREIGN KEY (owner_id) REFERENCES users(id) ON DELETE CASCADE
) DEFAULT CHARSET=utf8mb4;

-- 保留地点名称快照。公开地点被移除后，旧行程依然可读。
CREATE TABLE IF NOT EXISTS trip_stops (
    trip_id CHAR(36) NOT NULL,
    stop_date DATE NOT NULL,
    position_no INT NOT NULL,
    start_time CHAR(5) NOT NULL,
    place VARCHAR(120) NOT NULL,
    destination_id VARCHAR(64),
    notes VARCHAR(1000) NOT NULL,
    status VARCHAR(16) NOT NULL,
    PRIMARY KEY (trip_id,stop_date,position_no),
    FOREIGN KEY (trip_id) REFERENCES trips(id) ON DELETE CASCADE
) DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS trip_expenses (
    id CHAR(36) PRIMARY KEY,
    trip_id CHAR(36) NOT NULL,
    spent_on DATE NOT NULL,
    category VARCHAR(16) NOT NULL,
    description VARCHAR(120) NOT NULL,
    amount DECIMAL(12,2) NOT NULL,
    INDEX idx_expenses_trip (trip_id,spent_on),
    FOREIGN KEY (trip_id) REFERENCES trips(id) ON DELETE CASCADE
) DEFAULT CHARSET=utf8mb4;

-- 删除旅行只解除关联，不删除原日记和照片。
CREATE TABLE IF NOT EXISTS trip_journals (
    entry_id CHAR(36) PRIMARY KEY,
    trip_id CHAR(36) NOT NULL,
    INDEX idx_trip_entries (trip_id),
    FOREIGN KEY (entry_id) REFERENCES journal_entries(id) ON DELETE CASCADE,
    FOREIGN KEY (trip_id) REFERENCES trips(id) ON DELETE CASCADE
) DEFAULT CHARSET=utf8mb4;
