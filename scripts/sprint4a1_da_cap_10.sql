-- ============================================================================
-- Sprint 4A.1: Da nang cap +10 (item_template id = 1960, icon_id = 10195)
-- Idempotent - MySQL 8 / MariaDB 10 compatible (UTF-8mb4)
-- Luu y: tinh nang ep +9 -> +10 & roi Da +10 duoc kiem soat live boi co
--        FEATURE_UPGRADE_PLUS_10 (mac dinh = false trong event_config.properties).
-- ============================================================================

UPDATE item_template
SET TYPE = 14,
    gender = 3,
    NAME = 'Đá nâng cấp +10',
    description = 'Dùng nâng cấp trang bị từ +9 lên +10 tại Bà Hạt Mít',
    level = 0,
    icon_id = 10195,
    part = -1,
    is_up_to_up = 1,
    power_require = 0,
    gold = 0,
    gem = 0,
    head = -1,
    body = -1,
    leg = -1
WHERE id = 1960;
