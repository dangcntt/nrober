-- Khoa chinh tuyen o NV 28 (id 29 la moc ket thuc '..')
-- Chay voi: mysql --default-character-set=utf8mb4 nro -e "SOURCE ..."
SET NAMES utf8mb4;

DELETE FROM `task_main_template` WHERE `id` >= 30;
INSERT INTO `task_main_template` (`id`, `NAME`, `detail`) VALUES
(29, '..', '...')
ON DUPLICATE KEY UPDATE `NAME` = VALUES(`NAME`), `detail` = VALUES(`detail`);

DELETE FROM `task_sub_template` WHERE `task_main_id` >= 29;
INSERT INTO `task_sub_template` (`task_main_id`, `ducvupro`, `NAME`, `max_count`, `notify`, `npc_id`, `map`) VALUES
(29, 125, 'bạn đã xong nhiệm vụ rồi', -1, '', -1, -1);

SELECT id, NAME FROM `task_main_template` WHERE id >= 28 ORDER BY id;
SELECT COUNT(*) AS total_main_tasks FROM `task_main_template`;
