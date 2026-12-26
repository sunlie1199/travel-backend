-- 可重复执行。记录发生的本地日期和分钟与数据库写入时间分开，便于补记。
CREATE TABLE IF NOT EXISTS journal_entries (
    id CHAR(36) PRIMARY KEY,
    owner_id BIGINT NOT NULL,
    entry_date DATE NOT NULL,
    entry_time CHAR(5) NOT NULL,
    category VARCHAR(12) NOT NULL,
    title VARCHAR(100) NOT NULL,
    content TEXT NOT NULL,
    revision INT NOT NULL DEFAULT 1,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    INDEX idx_journal_owner_date (owner_id, entry_date, entry_time, id),
    FOREIGN KEY (owner_id) REFERENCES users(id) ON DELETE CASCADE
) DEFAULT CHARSET=utf8mb4;

-- 独立于公开 MinIO 桶。附件无外链，归属以关联日记为准，删除记录时一并清理。
CREATE TABLE IF NOT EXISTS journal_photos (
    id CHAR(36) PRIMARY KEY,
    entry_id CHAR(36) NOT NULL,
    position_no INT NOT NULL,
    mime_type VARCHAR(20) NOT NULL,
    image_bytes MEDIUMBLOB NOT NULL,
    thumbnail MEDIUMBLOB NOT NULL,
    INDEX idx_journal_entry (entry_id, position_no),
    FOREIGN KEY (entry_id) REFERENCES journal_entries(id) ON DELETE CASCADE
) DEFAULT CHARSET=utf8mb4;
