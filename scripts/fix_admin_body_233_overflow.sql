-- ============================================================================
-- Remove overflow #233 Ao jean Calic ([2,200000000]) from admin (#1367)
-- items_body slot #0 (caused 32-bit int overflow in NPoint -> hpMax=0 on login!).
-- Leaves the safe max #233 ([47,32767],[0,32767],[2,32767],[30,0]) in items_bag untouched.
-- Idempotent, MariaDB 10.4 & MySQL 8.0 compatible, UTF-8 no BOM, LF, zero USE.
-- ============================================================================

SET NAMES utf8mb4;

UPDATE `player` p
INNER JOIN `account` a ON a.`id` = p.`account_id`
SET p.`items_body` = CONCAT(
  LEFT(p.`items_body`, LOCATE('"[233,1,', p.`items_body`) - 1),
  '"[-1,0,\\"[]\\",0]"',
  SUBSTRING(
    p.`items_body`,
    LOCATE(']"', p.`items_body`, LOCATE('"[233,1,', p.`items_body`) + 7) + 2
  )
)
WHERE (p.`id` = 1367 OR a.`username` = '1')
  AND LOCATE('200000000', p.`items_body`) > 0
  AND LOCATE('"[233,1,', p.`items_body`) > 0;

SELECT p.`id`, p.`name`, a.`username`,
       LOCATE('200000000', p.`items_body`) > 0 AS has_overflow_body
FROM `player` p
INNER JOIN `account` a ON a.`id` = p.`account_id`
WHERE p.`id` = 1367 OR a.`username` = '1';
