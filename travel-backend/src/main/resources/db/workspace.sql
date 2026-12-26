-- 现有安装只需执行此增量脚本，原表和历史数据保持不变。
CREATE TABLE IF NOT EXISTS workspace_tasks (
    id CHAR(36) PRIMARY KEY,
    owner_id BIGINT NOT NULL,
    task_date DATE NOT NULL,
    title VARCHAR(120) NOT NULL,
    done BOOLEAN NOT NULL DEFAULT FALSE,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    INDEX idx_workspace_day (owner_id, task_date, created_at),
    FOREIGN KEY (owner_id) REFERENCES users(id) ON DELETE CASCADE
);
