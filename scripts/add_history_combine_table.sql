-- Bảng lưu lịch sử đập đồ nhân vật (tất cả 31 loại CombineService)
-- Chạy an toàn nhiều lần (idempotent)
CREATE TABLE IF NOT EXISTS history_combine (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    player_id BIGINT NOT NULL,
    player_name VARCHAR(64) NOT NULL,
    account_id INT NOT NULL DEFAULT 0,
    combine_type INT NOT NULL,
    combine_name VARCHAR(100) NOT NULL,
    status VARCHAR(16) NOT NULL,
    attempts INT NOT NULL DEFAULT 1,
    item_id INT NOT NULL DEFAULT -1,
    item_name VARCHAR(120) NOT NULL DEFAULT '',
    before_summary TEXT,
    after_summary TEXT,
    gold_spent BIGINT NOT NULL DEFAULT 0,
    gem_spent INT NOT NULL DEFAULT 0,
    ruby_spent INT NOT NULL DEFAULT 0,
    ratio FLOAT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_hc_player_time (player_id, created_at),
    KEY idx_hc_name_time (player_name, created_at),
    KEY idx_hc_type_status_time (combine_type, status, created_at),
    KEY idx_hc_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
