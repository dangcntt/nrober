-- ============================================================================
-- Grant #233 Ao jean Calic with MAX wire-safe stats (zero short/int overflow)
-- Target: player id=1367 / name='admin' / account username='1'
-- Options:
--   #47 Giap+#         = 32767  (max signed 16-bit short for writeShort)
--   #0  Tan cong+#     = 32767  (max signed 16-bit short for writeShort)
--   #2  HP, KI+#000    = 32767  (+32,767,000 HP/KI, safe under int max 2.14B)
--   #30 Khong the giao dich = 0
-- Idempotent, MariaDB 10.4 & MySQL 8.0 compatible, UTF-8 no BOM, LF, zero USE.
-- ============================================================================

SET NAMES utf8mb4;

-- 1. Inject directly into the first empty bag slot of admin (#1367 / username='1')
UPDATE `player` p
INNER JOIN `account` a ON a.`id` = p.`account_id`
SET p.`items_bag` = CONCAT(
  LEFT(p.`items_bag`, LOCATE('"[-1,0,\\"[]\\",', p.`items_bag`) - 1),
  '"[233,1,\\"[\\\\\\"[47,32767]\\\\\\",\\\\\\"[0,32767]\\\\\\",\\\\\\"[2,32767]\\\\\\",\\\\\\"[30,0]\\\\\\"]\\",1798535000000]"',
  SUBSTRING(
    p.`items_bag`,
    LOCATE(']"', p.`items_bag`, LOCATE('"[-1,0,\\"[]\\",', p.`items_bag`) + 14) + 2
  )
)
WHERE (p.`id` = 1367 OR a.`username` = '1')
  AND LOCATE('"[233,1,\\"[\\\\\\"[47,32767]', p.`items_bag`) = 0
  AND LOCATE('"[-1,0,\\"[]\\",', p.`items_bag`) > 0;

-- 2. Verify row for confirmation
SELECT p.`id`, p.`name`, a.`username`,
       LOCATE('"[233,1,\\"[\\\\\\"[47,32767]', p.`items_bag`) > 0 AS has_ao_233_max_safe
FROM `player` p
INNER JOIN `account` a ON a.`id` = p.`account_id`
WHERE p.`id` = 1367 OR a.`username` = '1';
