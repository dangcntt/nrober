-- ============================================================================
-- Brand-new 3-planet God of Destruction (Huy Diet #650-#662) Icon IDs
--   TD (Earth):  650->31870, 651->31871, 657->31872, 658->31873
--   NM (Namek):  652->31874, 653->31875, 659->31876, 660->31877
--   XD (Saiyan): 654->31878, 655->31879, 661->31880, 662->31881
--   Ring (All):  656->31882
-- Idempotent, UTF-8 no BOM, LF, zero USE statements.
-- ============================================================================

SET NAMES utf8mb4;

UPDATE `item_template` SET `icon_id` = 31870 WHERE `id` = 650;
UPDATE `item_template` SET `icon_id` = 31871 WHERE `id` = 651;
UPDATE `item_template` SET `icon_id` = 31872 WHERE `id` = 657;
UPDATE `item_template` SET `icon_id` = 31873 WHERE `id` = 658;

UPDATE `item_template` SET `icon_id` = 31874 WHERE `id` = 652;
UPDATE `item_template` SET `icon_id` = 31875 WHERE `id` = 653;
UPDATE `item_template` SET `icon_id` = 31876 WHERE `id` = 659;
UPDATE `item_template` SET `icon_id` = 31877 WHERE `id` = 660;

UPDATE `item_template` SET `icon_id` = 31878 WHERE `id` = 654;
UPDATE `item_template` SET `icon_id` = 31879 WHERE `id` = 655;
UPDATE `item_template` SET `icon_id` = 31880 WHERE `id` = 661;
UPDATE `item_template` SET `icon_id` = 31881 WHERE `id` = 662;

UPDATE `item_template` SET `icon_id` = 31882 WHERE `id` = 656;

SELECT `id`, `gender`, `NAME`, `icon_id`, `part`
FROM `item_template`
WHERE `id` BETWEEN 650 AND 662
ORDER BY `gender`, `TYPE`, `id`;
