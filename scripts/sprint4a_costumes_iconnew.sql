-- ============================================================================
-- Sprint 4A: Assemble 24 IconNew Costumes (Broly/Gogeta/Hearts/Vegito CC)
-- part: 2099..2165 (67 rows) | head_avatar: 24 rows | array_head_2_frames: 52..70
-- item_template: 1871..1894 (TYPE=5) | Idempotent - MySQL 8 / MariaDB 10
-- ============================================================================

SET NAMES utf8mb4;

-- 1. Parts (2099..2165)
DELETE FROM `part` WHERE `id` BETWEEN 2099 AND 2165;
INSERT INTO `part` (`id`, `TYPE`, `DATA`) VALUES
(2099,0,'[[14788,-8,-33],[14791,-9,-34],[2955,0,0]]'),
(2100,0,'[[14789,-8,-33],[14792,-9,-34],[2955,0,0]]'),
(2101,0,'[[14790,-8,-33],[14793,-9,-34],[2955,0,0]]'),
(2102,0,'[[25941,-17,-29],[25944,-18,-26],[2955,0,0]]'),
(2103,0,'[[25942,-17,-29],[25945,-18,-26],[2955,0,0]]'),
(2104,0,'[[25943,-17,-29],[25946,-18,-26],[2955,0,0]]'),
(2105,0,'[[28186,-17,-29],[28189,-18,-26],[2955,0,0]]'),
(2106,0,'[[28187,-17,-29],[28190,-18,-26],[2955,0,0]]'),
(2107,0,'[[28188,-17,-29],[28191,-18,-26],[2955,0,0]]'),
(2108,1,'[[28194,-6,-29],[28195,-15,-24],[28196,-13,-21],[28197,-14,-22],[28198,-9,-19],[28199,-5,-18],[28200,-6,-18],[28201,-9,-30],[28202,-8,-32],[28203,-6,-31],[28204,-9,-28],[28205,-15,-28],[28206,-22,-34],[28207,-21,-20],[28208,-11,-26],[28209,-11,-32],[2955,0,0]]'),
(2109,2,'[[28210,0,-1],[28211,-9,-7],[28212,-4,-8],[28213,-4,-11],[28214,-6,-9],[28215,-6,-12],[28216,-3,-9],[28217,-4,-9],[28218,-6,-8],[28219,-11,-10],[28220,-4,-15],[28221,-7,-16],[28222,-2,-11],[2955,0,0]]'),
(2110,0,'[[29210,-4,-20],[29211,-3,-21],[2955,0,0]]'),
(2111,0,'[[29213,-4,-20],[29214,-3,-21],[2955,0,0]]'),
(2112,0,'[[27507,-27,-21],[27510,-21,-22],[2955,0,0]]'),
(2113,0,'[[27508,-27,-21],[27511,-21,-22],[2955,0,0]]'),
(2114,0,'[[27507,-27,-21],[27512,-21,-22],[2955,0,0]]'),
(2115,0,'[[29216,-4,-20],[29218,-3,-21],[2955,0,0]]'),
(2116,0,'[[29217,-4,-20],[29219,-3,-21],[2955,0,0]]'),
(2117,0,'[[29228,-4,-20],[29230,-3,-21],[2955,0,0]]'),
(2118,0,'[[29229,-4,-20],[29231,-3,-21],[2955,0,0]]'),
(2119,0,'[[29233,-4,-20],[29236,-3,-21],[2955,0,0]]'),
(2120,0,'[[29234,-4,-20],[29237,-3,-21],[2955,0,0]]'),
(2121,0,'[[29235,-4,-20],[29238,-3,-21],[2955,0,0]]'),
(2122,0,'[[29240,-4,-24],[29243,-3,-23],[2955,0,0]]'),
(2123,0,'[[29241,-4,-24],[29244,-3,-23],[2955,0,0]]'),
(2124,0,'[[29242,-4,-24],[29245,-3,-23],[2955,0,0]]'),
(2125,1,'[[29288,-4,-9],[29289,-6,-13],[29290,-5,-14],[29291,-7,-17],[29292,-9,-13],[29293,-8,-14],[29294,-5,-16],[29295,-4,-15],[29296,-3,-15],[29297,-14,-15],[29298,-18,-14],[29299,-17,-16],[29300,-2,-20],[29301,-7,-14],[29302,-5,-14],[29303,-7,-12],[2955,0,0]]'),
(2126,2,'[[29304,6,2],[29305,-5,-8],[29306,-10,-8],[29307,-1,-7],[29308,-6,-8],[29309,-3,-6],[29310,2,-5],[29311,-3,-4],[29312,-3,-5],[29313,-5,-10],[29314,1,-5],[29315,-14,-8],[29316,-5,-4],[2955,0,0]]'),
(2127,0,'[[29210,-4,-20],[29211,-3,-21],[2955,0,0]]'),
(2128,0,'[[29213,-4,-20],[29214,-3,-21],[2955,0,0]]'),
(2129,0,'[[27507,-27,-21],[27510,-21,-22],[2955,0,0]]'),
(2130,0,'[[27508,-27,-21],[27511,-21,-22],[2955,0,0]]'),
(2131,0,'[[27507,-27,-21],[27512,-21,-22],[2955,0,0]]'),
(2132,0,'[[29216,-4,-20],[29218,-3,-21],[2955,0,0]]'),
(2133,0,'[[29217,-4,-20],[29219,-3,-21],[2955,0,0]]'),
(2134,0,'[[29228,-4,-20],[29230,-3,-21],[2955,0,0]]'),
(2135,0,'[[29229,-4,-20],[29231,-3,-21],[2955,0,0]]'),
(2136,0,'[[29233,-4,-20],[29236,-3,-21],[2955,0,0]]'),
(2137,0,'[[29234,-4,-20],[29237,-3,-21],[2955,0,0]]'),
(2138,0,'[[29235,-4,-20],[29238,-3,-21],[2955,0,0]]'),
(2139,0,'[[29240,-4,-24],[29243,-3,-23],[2955,0,0]]'),
(2140,0,'[[29241,-4,-24],[29244,-3,-23],[2955,0,0]]'),
(2141,0,'[[29242,-4,-24],[29245,-3,-23],[2955,0,0]]'),
(2142,1,'[[25685,-4,-9],[25686,-6,-13],[25687,-5,-14],[25688,-7,-17],[25689,-9,-13],[25690,-8,-14],[25691,-5,-16],[25692,-4,-15],[25693,-2,-17],[25694,-15,-16],[25695,-15,-16],[25696,-17,-16],[25697,-2,-20],[25698,-5,-15],[25699,-4,-15],[25700,-7,-12],[2955,0,0]]'),
(2143,2,'[[25701,6,2],[25702,-5,-8],[25703,-10,-8],[25704,-1,-7],[25705,-6,-8],[25706,-3,-6],[25707,2,-5],[25708,-3,-4],[25709,-2,-6],[25710,-5,-10],[25711,1,-5],[25712,-14,-8],[25713,-5,-4],[2955,0,0]]'),
(2144,0,'[[28154,0,-22],[28155,0,-20],[2955,0,0]]'),
(2145,1,'[[28156,-8,-21],[28157,-11,-24],[28158,-3,-18],[28159,-4,-17],[28160,-6,-24],[28161,-1,-26],[28162,-1,-24],[28163,-3,-20],[28164,1,-23],[28165,-4,-20],[28166,-14,-24],[28167,-3,-18],[28168,-7,-24],[28169,-5,-23],[28170,-4,-17],[28171,-7,-23],[2955,0,0]]'),
(2146,2,'[[28172,5,0],[28173,-9,-16],[28174,1,-7],[28175,2,-9],[28176,1,-7],[28177,3,-8],[28178,7,-7],[28179,0,-6],[28180,-2,-7],[28181,-4,-8],[28182,0,-5],[28183,4,-10],[28184,-2,-9],[2955,0,0]]'),
(2147,0,'[[26155,-2,-22],[26157,-1,-24],[2955,0,0]]'),
(2148,0,'[[26156,-2,-22],[26158,-1,-24],[2955,0,0]]'),
(2149,0,'[[26161,-2,-22],[26164,-1,-24],[2955,0,0]]'),
(2150,0,'[[26162,-2,-22],[26165,-1,-24],[2955,0,0]]'),
(2151,0,'[[26163,-2,-22],[26166,-1,-24],[2955,0,0]]'),
(2152,0,'[[26169,-26,-22],[26172,-16,-25],[2955,0,0]]'),
(2153,0,'[[26170,-26,-22],[26173,-16,-25],[2955,0,0]]'),
(2154,0,'[[26171,-26,-22],[26174,-16,-25],[2955,0,0]]'),
(2155,0,'[[26193,-2,-22],[26196,-1,-24],[2955,0,0]]'),
(2156,0,'[[26194,-2,-22],[26197,-1,-24],[2955,0,0]]'),
(2157,0,'[[26195,-2,-22],[26198,-1,-24],[2955,0,0]]'),
(2158,0,'[[26185,-5,-22],[26188,-1,-24],[2955,0,0]]'),
(2159,0,'[[26186,-2,-22],[26189,0,-23],[2955,0,0]]'),
(2160,0,'[[26187,-1,-24],[26190,-3,-23],[2955,0,0]]'),
(2161,0,'[[26217,-3,-22],[26220,-1,-24],[2955,0,0]]'),
(2162,0,'[[26218,-3,-22],[26221,-1,-24],[2955,0,0]]'),
(2163,0,'[[26219,-3,-22],[26222,-1,-24],[2955,0,0]]'),
(2164,1,'[[26262,-5,-9],[26263,-4,-19],[26264,-7,-26],[2955,0,0],[2955,0,0],[2955,0,0],[2955,0,0],[26265,-4,-24],[26266,1,-20],[26267,-6,-18],[26268,-12,-43],[26269,-4,-24],[26270,0,-25],[26271,-2,-22],[26272,-6,-21],[26273,-7,-22],[2955,0,0]]'),
(2165,2,'[[26274,4,0],[26275,-3,-8],[26276,-5,-8],[26277,-5,-34],[26278,-6,-34],[26279,-2,-37],[26280,-5,-33],[26281,-3,-4],[26282,-2,-6],[26283,-6,-8],[26284,3,-7],[26285,1,-9],[26286,0,-7],[2955,0,0]]');

-- 2. Head Avatars (24 rows)
INSERT INTO `head_avatar` (`head_id`, `avatar_id`) VALUES
(2099,14794),
(2102,25947),
(2105,28192),
(2110,29247),
(2111,29248),
(2112,27542),
(2115,29318),
(2117,29249),
(2119,29250),
(2122,29251),
(2127,29212),
(2128,29215),
(2129,25683),
(2132,29220),
(2134,29232),
(2136,29239),
(2139,29246),
(2144,28185),
(2147,26287),
(2149,26288),
(2152,26289),
(2155,26290),
(2158,26152),
(2161,26153)
ON DUPLICATE KEY UPDATE `avatar_id` = VALUES(`avatar_id`);

-- 3. Animated 2/3-frame Heads (52..70)
INSERT INTO `array_head_2_frames` (`id`, `data`) VALUES
(52,'[2099,2100,2101]'),
(53,'[2102,2103,2104]'),
(54,'[2105,2106,2107]'),
(55,'[2112,2113,2114]'),
(56,'[2115,2116]'),
(57,'[2117,2118]'),
(58,'[2119,2120,2121]'),
(59,'[2122,2123,2124]'),
(60,'[2129,2130,2131]'),
(61,'[2132,2133]'),
(62,'[2134,2135]'),
(63,'[2136,2137,2138]'),
(64,'[2139,2140,2141]'),
(65,'[2147,2148]'),
(66,'[2149,2150,2151]'),
(67,'[2152,2153,2154]'),
(68,'[2155,2156,2157]'),
(69,'[2158,2159,2160]'),
(70,'[2161,2162,2163]')
ON DUPLICATE KEY UPDATE `data` = VALUES(`data`);

-- 4. Item Templates (1871..1894)
UPDATE `item_template` SET `TYPE`=5,`gender`=3,`NAME`='CT Broly Super Base',`description`='Cải trang Broly Super dạng thường (đầu động 3 frame)',`level`=0,`icon_id`=14787,`part`=-1,`is_up_to_up`=0,`power_require`=0,`gold`=0,`gem`=0,`head`=2099,`body`=2108,`leg`=2109 WHERE `id`=1871;
UPDATE `item_template` SET `TYPE`=5,`gender`=3,`NAME`='CT Broly Super SSJ1',`description`='Cải trang Broly Super SSJ1 (đầu động 3 frame)',`level`=0,`icon_id`=25948,`part`=-1,`is_up_to_up`=0,`power_require`=0,`gold`=0,`gem`=0,`head`=2102,`body`=2108,`leg`=2109 WHERE `id`=1872;
UPDATE `item_template` SET `TYPE`=5,`gender`=3,`NAME`='CT Broly Super SSJ3',`description`='Cải trang Broly Super SSJ3 (đầu động 3 frame)',`level`=0,`icon_id`=28193,`part`=-1,`is_up_to_up`=0,`power_require`=0,`gold`=0,`gem`=0,`head`=2105,`body`=2108,`leg`=2109 WHERE `id`=1873;
UPDATE `item_template` SET `TYPE`=5,`gender`=3,`NAME`='CT Gogeta Super Base',`description`='Cải trang Gogeta Super dạng thường',`level`=0,`icon_id`=29210,`part`=-1,`is_up_to_up`=0,`power_require`=0,`gold`=0,`gem`=0,`head`=2110,`body`=2125,`leg`=2126 WHERE `id`=1874;
UPDATE `item_template` SET `TYPE`=5,`gender`=3,`NAME`='CT Gogeta Super SSJ1',`description`='Cải trang Gogeta Super SSJ1',`level`=0,`icon_id`=29213,`part`=-1,`is_up_to_up`=0,`power_require`=0,`gold`=0,`gem`=0,`head`=2111,`body`=2125,`leg`=2126 WHERE `id`=1875;
UPDATE `item_template` SET `TYPE`=5,`gender`=3,`NAME`='CT Gogeta Super SSJ3',`description`='Cải trang Gogeta Super SSJ3 (đầu động 3 frame)',`level`=0,`icon_id`=29319,`part`=-1,`is_up_to_up`=0,`power_require`=0,`gold`=0,`gem`=0,`head`=2112,`body`=2125,`leg`=2126 WHERE `id`=1876;
UPDATE `item_template` SET `TYPE`=5,`gender`=3,`NAME`='CT Gogeta Super Blue',`description`='Cải trang Gogeta Super SSJ Blue (đầu động 2 frame)',`level`=0,`icon_id`=29216,`part`=-1,`is_up_to_up`=0,`power_require`=0,`gold`=0,`gem`=0,`head`=2115,`body`=2125,`leg`=2126 WHERE `id`=1877;
UPDATE `item_template` SET `TYPE`=5,`gender`=3,`NAME`='CT Gogeta Super UI',`description`='Cải trang Gogeta Super Bản Năng Vô Cực (2 frame)',`level`=0,`icon_id`=29228,`part`=-1,`is_up_to_up`=0,`power_require`=0,`gold`=0,`gem`=0,`head`=2117,`body`=2125,`leg`=2126 WHERE `id`=1878;
UPDATE `item_template` SET `TYPE`=5,`gender`=3,`NAME`='CT Gogeta Super Ego',`description`='Cải trang Gogeta Super Bản Ngã Tối Thượng (3 frame)',`level`=0,`icon_id`=29233,`part`=-1,`is_up_to_up`=0,`power_require`=0,`gold`=0,`gem`=0,`head`=2119,`body`=2125,`leg`=2126 WHERE `id`=1879;
UPDATE `item_template` SET `TYPE`=5,`gender`=3,`NAME`='CT Gogeta Super UI-Ego',`description`='Cải trang Gogeta Super Hợp Thể UI-Ego (3 frame)',`level`=0,`icon_id`=29240,`part`=-1,`is_up_to_up`=0,`power_require`=0,`gold`=0,`gem`=0,`head`=2122,`body`=2125,`leg`=2126 WHERE `id`=1880;
UPDATE `item_template` SET `TYPE`=5,`gender`=3,`NAME`='CT Gogeta Xeno Base',`description`='Cải trang Gogeta Xeno dạng thường',`level`=0,`icon_id`=29210,`part`=-1,`is_up_to_up`=0,`power_require`=0,`gold`=0,`gem`=0,`head`=2127,`body`=2142,`leg`=2143 WHERE `id`=1881;
UPDATE `item_template` SET `TYPE`=5,`gender`=3,`NAME`='CT Gogeta Xeno SSJ1',`description`='Cải trang Gogeta Xeno SSJ1',`level`=0,`icon_id`=29213,`part`=-1,`is_up_to_up`=0,`power_require`=0,`gold`=0,`gem`=0,`head`=2128,`body`=2142,`leg`=2143 WHERE `id`=1882;
UPDATE `item_template` SET `TYPE`=5,`gender`=3,`NAME`='CT Gogeta Xeno SSJ3',`description`='Cải trang Gogeta Xeno SSJ3 (đầu động 3 frame)',`level`=0,`icon_id`=29319,`part`=-1,`is_up_to_up`=0,`power_require`=0,`gold`=0,`gem`=0,`head`=2129,`body`=2142,`leg`=2143 WHERE `id`=1883;
UPDATE `item_template` SET `TYPE`=5,`gender`=3,`NAME`='CT Gogeta Xeno Blue',`description`='Cải trang Gogeta Xeno SSJ Blue (đầu động 2 frame)',`level`=0,`icon_id`=29216,`part`=-1,`is_up_to_up`=0,`power_require`=0,`gold`=0,`gem`=0,`head`=2132,`body`=2142,`leg`=2143 WHERE `id`=1884;
UPDATE `item_template` SET `TYPE`=5,`gender`=3,`NAME`='CT Gogeta Xeno UI',`description`='Cải trang Gogeta Xeno Bản Năng Vô Cực (2 frame)',`level`=0,`icon_id`=29228,`part`=-1,`is_up_to_up`=0,`power_require`=0,`gold`=0,`gem`=0,`head`=2134,`body`=2142,`leg`=2143 WHERE `id`=1885;
UPDATE `item_template` SET `TYPE`=5,`gender`=3,`NAME`='CT Gogeta Xeno Ego',`description`='Cải trang Gogeta Xeno Bản Ngã Tối Thượng (3 frame)',`level`=0,`icon_id`=29233,`part`=-1,`is_up_to_up`=0,`power_require`=0,`gold`=0,`gem`=0,`head`=2136,`body`=2142,`leg`=2143 WHERE `id`=1886;
UPDATE `item_template` SET `TYPE`=5,`gender`=3,`NAME`='CT Gogeta Xeno UI-Ego',`description`='Cải trang Gogeta Xeno Hợp Thể UI-Ego (3 frame)',`level`=0,`icon_id`=29240,`part`=-1,`is_up_to_up`=0,`power_require`=0,`gold`=0,`gem`=0,`head`=2139,`body`=2142,`leg`=2143 WHERE `id`=1887;
UPDATE `item_template` SET `TYPE`=5,`gender`=3,`NAME`='CT Ultimate Hearts',`description`='Cải trang Ultimate Hearts tối thượng',`level`=0,`icon_id`=28154,`part`=-1,`is_up_to_up`=0,`power_require`=0,`gold`=0,`gem`=0,`head`=2144,`body`=2145,`leg`=2146 WHERE `id`=1888;
UPDATE `item_template` SET `TYPE`=5,`gender`=3,`NAME`='CT Vegito CC Base',`description`='Cải trang Vegito CC dạng thường (đầu động 2 frame)',`level`=0,`icon_id`=26160,`part`=-1,`is_up_to_up`=0,`power_require`=0,`gold`=0,`gem`=0,`head`=2147,`body`=2164,`leg`=2165 WHERE `id`=1889;
UPDATE `item_template` SET `TYPE`=5,`gender`=3,`NAME`='CT Vegito CC SSJ',`description`='Cải trang Vegito CC SSJ (đầu động 3 frame)',`level`=0,`icon_id`=26168,`part`=-1,`is_up_to_up`=0,`power_require`=0,`gold`=0,`gem`=0,`head`=2149,`body`=2164,`leg`=2165 WHERE `id`=1890;
UPDATE `item_template` SET `TYPE`=5,`gender`=3,`NAME`='CT Vegito CC SSJ3',`description`='Cải trang Vegito CC SSJ3 (đầu động 3 frame)',`level`=0,`icon_id`=26176,`part`=-1,`is_up_to_up`=0,`power_require`=0,`gold`=0,`gem`=0,`head`=2152,`body`=2164,`leg`=2165 WHERE `id`=1891;
UPDATE `item_template` SET `TYPE`=5,`gender`=3,`NAME`='CT Vegito CC God',`description`='Cải trang Vegito CC Super Saiyan God (3 frame)',`level`=0,`icon_id`=26200,`part`=-1,`is_up_to_up`=0,`power_require`=0,`gold`=0,`gem`=0,`head`=2155,`body`=2164,`leg`=2165 WHERE `id`=1892;
UPDATE `item_template` SET `TYPE`=5,`gender`=3,`NAME`='CT Vegito CC Blue',`description`='Cải trang Vegito CC Super Saiyan Blue (3 frame)',`level`=0,`icon_id`=26192,`part`=-1,`is_up_to_up`=0,`power_require`=0,`gold`=0,`gem`=0,`head`=2158,`body`=2164,`leg`=2165 WHERE `id`=1893;
UPDATE `item_template` SET `TYPE`=5,`gender`=3,`NAME`='CT Vegito CC Ultra Ego',`description`='Cải trang Vegito CC Bản Ngã Tối Thượng (3 frame)',`level`=0,`icon_id`=26224,`part`=-1,`is_up_to_up`=0,`power_require`=0,`gold`=0,`gem`=0,`head`=2161,`body`=2164,`leg`=2165 WHERE `id`=1894;

-- 5. Verify
SELECT COUNT(*) AS new_parts FROM `part` WHERE `id` BETWEEN 2099 AND 2165;
SELECT `id`, `NAME`, `icon_id`, `head`, `body`, `leg` FROM `item_template` WHERE `id` BETWEEN 1871 AND 1894 ORDER BY `id`;
