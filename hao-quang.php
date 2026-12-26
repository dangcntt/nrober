<?php
require_once __DIR__ . '/includes/bootstrap.php';

$pageTitle = 'Hào Quang 3 Lớp - ' . SITE_TITLE;
$activeNav = 'aura';
$showHomeBanner = false;
$metaDescription = 'Khám phá trọn bộ 10 Hào Quang 3 Lớp không cánh (#285–#314) tại ' . SERVER_NAME . ': cách mở khóa bằng Cải Trang VIP / Full Set 5/5, hướng dẫn Phối Lớp tại NPC Santa và bộ lệnh in-game.';

$auras = [
    [
        'back' => 285,
        'front' => 295,
        'ring' => 305,
        'name' => 'Bản Năng Vô Cực',
        'short' => 'Vô Cực',
        'tag' => 'Ultra Instinct',
        'primary' => '#e2f4ff',
        'secondary' => '#60a5fa',
        'ringColor' => '#bae6fd',
        'bg' => 'linear-gradient(135deg, #0b1628 0%, #172a45 55%, #0f172a 100%)',
        'costumes' => 'Gogeta Super UI (#1878), Gogeta Xeno UI (#1885)',
        'sets' => 'Full Set SKH Thần Vũ Trụ Kaio (5/5)',
        'desc' => 'Khí tức bạc xanh tĩnh lặng như sương mù thần giới, bùng tia sét trắng băng quanh cơ thể.',
    ],
    [
        'back' => 286,
        'front' => 296,
        'ring' => 306,
        'name' => 'Bản Năng Hủy Diệt',
        'short' => 'Hủy Diệt',
        'tag' => 'Ultra Ego',
        'primary' => '#c084fc',
        'secondary' => '#7e22ce',
        'ringColor' => '#e879f9',
        'bg' => 'linear-gradient(135deg, #1b0b2e 0%, #3b0764 55%, #12071d 100%)',
        'costumes' => 'Gogeta Super Ego (#1879), Gogeta Xeno Ego (#1886), Vegito CC Ultra Ego (#1894)',
        'sets' => 'Full Set Thần Hủy Diệt (5/5)',
        'desc' => 'Ngọn lửa tím sẫm của Thần Hủy Diệt cuộn xoáy phía sau, lóe tia năng lượng hồng tím dữ dội.',
    ],
    [
        'back' => 287,
        'front' => 297,
        'ring' => 307,
        'name' => 'Siêu Xayda Thần Long',
        'short' => 'SSJ Thần Long',
        'tag' => 'Golden Dragon',
        'primary' => '#fde047',
        'secondary' => '#f59e0b',
        'ringColor' => '#fef08a',
        'bg' => 'linear-gradient(135deg, #241905 0%, #452807 55%, #1a1103 100%)',
        'costumes' => 'Gogeta Super SSJ1/SSJ3 (#1875, #1876), Gogeta Xeno SSJ1/SSJ3 (#1882, #1883), Vegito CC SSJ/SSJ3 (#1890, #1891)',
        'sets' => 'Full Set SKH Trái Đất 5/5: Songoku, Kaioken, Kirin hoặc Thiên Xin Hăng',
        'desc' => 'Hào quang vàng rực kinh điển của chiến binh Xayda huyền thoại với điện vàng quấn quanh người.',
    ],
    [
        'back' => 288,
        'front' => 298,
        'ring' => 308,
        'name' => 'Thần Kiếm Băng Giá',
        'short' => 'Kiếm Băng',
        'tag' => 'Blue Frost',
        'primary' => '#38bdf8',
        'secondary' => '#0284c7',
        'ringColor' => '#7dd3fc',
        'bg' => 'linear-gradient(135deg, #051c2e 0%, #0c4a6e 55%, #071929 100%)',
        'costumes' => 'Gogeta Super Blue (#1877), Gogeta Xeno Blue (#1884), Vegito CC Blue (#1893)',
        'sets' => 'Full Set SKH Cadic / CadicM (5/5)',
        'desc' => 'Luồng khí xanh lam sắc lạnh kết tinh băng tuyết, mang dáng vẻ điềm tĩnh của Super Saiyan Blue.',
    ],
    [
        'back' => 289,
        'front' => 299,
        'ring' => 309,
        'name' => 'Phượng Hoàng Lửa',
        'short' => 'Phượng Hoàng',
        'tag' => 'God Flame',
        'primary' => '#fb923c',
        'secondary' => '#dc2626',
        'ringColor' => '#fdba74',
        'bg' => 'linear-gradient(135deg, #2a0d06 0%, #7c2d12 55%, #1f0a05 100%)',
        'costumes' => 'Vegito CC God (#1892)',
        'sets' => 'Full Set Thần Linh (5/5)',
        'desc' => 'Lửa đỏ cam rực cháy bốc thẳng lên trời như đôi cánh phượng hoàng vô hình bao bọc chiến thần.',
    ],
    [
        'back' => 290,
        'front' => 300,
        'ring' => 310,
        'name' => 'Lôi Thần Hắc Ám',
        'short' => 'Lôi Hắc Ám',
        'tag' => 'Dark Thunder',
        'primary' => '#818cf8',
        'secondary' => '#312e81',
        'ringColor' => '#a5b4fc',
        'bg' => 'linear-gradient(135deg, #0c0c1f 0%, #1e1b4b 55%, #090915 100%)',
        'costumes' => 'Gogeta Xeno Base (#1881), Vegito CC Base (#1889), Vegeta Giáp Đen (#1991)',
        'sets' => 'Full Set Hủy Diệt (5/5)',
        'desc' => 'Khí hắc ám pha lam tím u tối kết hợp tia chớp sắc lẹm giáng xuống quanh vòng trận pháp.',
    ],
    [
        'back' => 291,
        'front' => 301,
        'ring' => 311,
        'name' => 'Long Hồn Ngọc Lục Bảo',
        'short' => 'Long Ngọc',
        'tag' => 'Legendary Emerald',
        'primary' => '#34d399',
        'secondary' => '#059669',
        'ringColor' => '#6ee7b7',
        'bg' => 'linear-gradient(135deg, #042117 0%, #065f46 55%, #041911 100%)',
        'costumes' => 'Broly Super Base (#1871), Broly Super SSJ1 (#1872), Broly Super SSJ3 (#1873)',
        'sets' => 'Full Set SKH Namếc 5/5: Ốc Tiêu, Pikkoro Daimao, Picolo hoặc Nail',
        'desc' => 'Năng lượng xanh ngọc lục bảo cuồng bạo của Siêu Xayda Huyền Thoại, dày đặc tia điện xanh.',
    ],
    [
        'back' => 292,
        'front' => 302,
        'ring' => 312,
        'name' => 'Thiên Sứ Thánh Quang',
        'short' => 'Thiên Sứ',
        'tag' => 'Angel Radiance',
        'primary' => '#fef9c3',
        'secondary' => '#eab308',
        'ringColor' => '#ffffff',
        'bg' => 'linear-gradient(135deg, #1f1a0a 0%, #4a3f15 55%, #16140c 100%)',
        'costumes' => 'Ultimate Hearts (#1888), Future Gohan SSJ2 (#1990)',
        'sets' => 'Full Set Thiên Sứ (5/5)',
        'desc' => 'Ánh thánh quang trắng vàng tinh khiết, vòng trận pháp tỏa sáng rạng ngời dưới chân nhân vật.',
    ],
    [
        'back' => 293,
        'front' => 303,
        'ring' => 313,
        'name' => 'Huyết Ma Chiến Thần',
        'short' => 'Huyết Ma',
        'tag' => 'Crimson Warlord',
        'primary' => '#f87171',
        'secondary' => '#991b1b',
        'ringColor' => '#fca5a5',
        'bg' => 'linear-gradient(135deg, #27060a 0%, #68121a 55%, #1a0507 100%)',
        'costumes' => 'Gogeta Super Base (#1874)',
        'sets' => 'Full Set SKH Kakarot / Nappa (5/5)',
        'desc' => 'Sát khí đỏ huyết rực nóng tỏa ra từng đợt sóng năng lượng mạnh mẽ và tia sét đỏ thẫm.',
    ],
    [
        'back' => 294,
        'front' => 304,
        'ring' => 314,
        'name' => 'Tinh Tú Vũ Trụ',
        'short' => 'UI-Ego Vũ Trụ',
        'tag' => 'Cosmic Dual',
        'primary' => '#f472b6',
        'secondary' => '#38bdf8',
        'ringColor' => '#f0abfc',
        'bg' => 'linear-gradient(135deg, #0d1026 0%, #3b1750 50%, #0d2b45 100%)',
        'costumes' => 'Gogeta Super UI-Ego (#1880), Gogeta Xeno UI-Ego (#1887)',
        'sets' => 'Full Set Trang Bị +10 (toàn bộ 5/5 món đạt +10)',
        'desc' => 'Hợp nhất hoàn hảo giữa Bản Năng Vô Cực & Bản Ngã Tối Thượng — hai dải tinh vân xanh hồng xoay tròn.',
    ],
];

$commands = [
    ['cmd' => 'aura', 'desc' => 'Xem hướng dẫn & danh sách 10 bộ Hào Quang 3 lớp (#285–#314).'],
    ['cmd' => 'aura 285', 'desc' => 'Kích hoạt nhanh trọn bộ 3 lớp (ví dụ #285 Bản Năng Vô Cực), giữ nguyên khi đổi map.'],
    ['cmd' => 'aura mix 305 286 297', 'desc' => 'Phối lớp tự do: <vòng 305–314> <lửa sau 285–294> <tia sét trước 295–304>.'],
    ['cmd' => 'aura auto', 'desc' => 'Quay về chế độ tự động hiển thị theo Cải Trang VIP / Full Set 5/5 đang mặc.'],
    ['cmd' => 'aura off', 'desc' => 'Tạm ẩn hiệu ứng hào quang trên nhân vật của bạn.'],
    ['cmd' => 'aura pet on|off', 'desc' => 'Bật hoặc tắt đồng bộ 3 lớp hào quang của chủ nhân sang Đệ Tử.'],
    ['cmd' => 'aura combat on|off', 'desc' => 'Bật hoặc tắt Huyết Chiến: tự bùng hào quang #293 Huyết Ma khi HP dưới 30%.'],
    ['cmd' => 'aura save', 'desc' => 'Lưu ngay cấu hình hào quang cá nhân (tự lưu khi đổi tại NPC Santa).'],
    ['cmd' => 'checkset', 'desc' => 'Kiểm tra nhanh tiến độ Full Set Kích Hoạt / Trang Bị 5/5 đang mặc.'],
    ['cmd' => 'bosstime', 'desc' => 'Xem danh sách các Boss Thế Giới / Expansion đang sống trên máy chủ.'],
    ['cmd' => 'unstuck', 'desc' => 'Thoát kẹt đưa nhân vật về làng xuất phát (hồi chiêu 60s, không dùng khi PvP/PK, bị khống chế hoặc trong phó bản).'],
];

$extraHeadHtml = <<<'CSS'
<style>
.aq-shell {
  --aq-bg: #0c101a;
  --aq-surface: #141a28;
  --aq-surface-2: #1c2436;
  --aq-border: rgba(245, 198, 92, 0.22);
  --aq-gold: #f6c453;
  --aq-gold-soft: #fde68a;
  --aq-ink: #f8fafc;
  --aq-muted: #b6c2d6;
  color: var(--aq-ink);
}
.aq-hero {
  position: relative;
  overflow: hidden;
  border-radius: 16px;
  border: 2px solid var(--aq-border);
  background: radial-gradient(circle at 80% 25%, rgba(246, 196, 83, 0.22), transparent 48%),
              radial-gradient(circle at 18% 80%, rgba(56, 189, 248, 0.18), transparent 45%),
              linear-gradient(135deg, #0b101b 0%, #191326 52%, #1d1508 100%);
  padding: 26px 24px;
  margin-bottom: 18px;
  box-shadow: 0 18px 40px -22px rgba(0, 0, 0, 0.8);
}
.aq-hero-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.35fr) minmax(min(100%, 240px), 0.85fr);
  gap: 22px;
  align-items: center;
}
.aq-eyebrow {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  padding: 5px 12px;
  border-radius: 999px;
  background: rgba(246, 196, 83, 0.14);
  border: 1px solid rgba(246, 196, 83, 0.4);
  color: var(--aq-gold-soft);
  font-size: 12px;
  font-weight: 800;
  letter-spacing: 0.04em;
  text-transform: uppercase;
}
.aq-hero h1 {
  margin: 12px 0 8px;
  font-family: var(--font-display);
  font-size: clamp(24px, 3.2vw, 36px);
  line-height: 1.15;
  color: #fff8e7;
}
.aq-hero p {
  margin: 0 0 16px;
  color: var(--aq-muted);
  font-size: 14.5px;
  line-height: 1.6;
}
.aq-layer-pills {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}
.aq-layer-pill {
  padding: 7px 12px;
  border-radius: 10px;
  background: rgba(15, 23, 42, 0.72);
  border: 1px solid rgba(246, 196, 83, 0.28);
  font-size: 12.5px;
  color: #f1f5f9;
}
.aq-layer-pill strong { color: var(--aq-gold); }
.aq-cross-links {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 14px;
}
.aq-cross-link {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 8px 13px;
  border-radius: 9px;
  border: 1px solid rgba(246, 196, 83, 0.34);
  background: rgba(20, 26, 40, 0.72);
  color: #fde68a;
  font-size: 13px;
  font-weight: 700;
  text-decoration: none;
  transition: background 0.15s ease, border-color 0.15s ease, color 0.15s ease;
}
.aq-cross-link:hover {
  background: rgba(246, 196, 83, 0.14);
  border-color: rgba(246, 196, 83, 0.62);
  color: #fff8e7;
}
.aq-inline-note {
  margin: 14px 0 0;
  padding: 10px 13px;
  border-radius: 10px;
  border: 1px solid rgba(246, 196, 83, 0.2);
  background: rgba(28, 36, 54, 0.55);
  color: var(--aq-muted);
  font-size: 13px;
  line-height: 1.5;
}
.aq-inline-note a {
  color: var(--aq-gold-soft);
  font-weight: 700;
  text-decoration: underline;
  text-underline-offset: 2px;
}
.aq-inline-note a:hover {
  color: #fff8e7;
}

/* Live 3-Layer CSS Preview Stage */
.aq-preview-stage {
  position: relative;
  min-height: 230px;
  border-radius: 14px;
  border: 1px solid rgba(246, 196, 83, 0.35);
  background: radial-gradient(circle at 50% 62%, rgba(255, 255, 255, 0.06), transparent 62%), #080c14;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: flex-end;
  padding: 16px;
  overflow: hidden;
  --c-back: #60a5fa;
  --c-front: #e2f4ff;
  --c-ring: #bae6fd;
}
.aq-stage-aura-back {
  position: absolute;
  bottom: 44px;
  width: 132px;
  height: 158px;
  border-radius: 50% 50% 42% 42%;
  background: radial-gradient(circle at 50% 65%, var(--c-back), transparent 72%);
  filter: blur(12px);
  opacity: 0.78;
  animation: aqPulse 2.4s ease-in-out infinite;
}
.aq-stage-ring {
  position: absolute;
  bottom: 40px;
  width: 150px;
  height: 44px;
  border-radius: 50%;
  border: 3px solid var(--c-ring);
  box-shadow: 0 0 18px var(--c-ring), inset 0 0 14px var(--c-ring);
  transform: perspective(180px) rotateX(62deg);
  animation: aqRingGlow 2.8s ease-in-out infinite;
}
.aq-stage-front {
  position: absolute;
  bottom: 48px;
  width: 112px;
  height: 126px;
  border-radius: 50%;
  background: conic-gradient(from 0deg, transparent 0deg, var(--c-front) 22deg, transparent 48deg, transparent 150deg, var(--c-front) 172deg, transparent 200deg, transparent 285deg, var(--c-front) 305deg, transparent 330deg);
  -webkit-mask: radial-gradient(circle, transparent 52%, #000 56%, #000 66%, transparent 72%);
  mask: radial-gradient(circle, transparent 52%, #000 56%, #000 66%, transparent 72%);
  opacity: 0.85;
  animation: aqSpin 3.6s linear infinite;
}
.aq-stage-hero-sil {
  position: relative;
  z-index: 2;
  width: 56px;
  height: 108px;
  margin-bottom: 34px;
  border-radius: 28px 28px 18px 18px;
  background: linear-gradient(180deg, #f8fafc 0%, #94a3b8 32%, #1e293b 100%);
  border: 2px solid rgba(255, 255, 255, 0.55);
  box-shadow: 0 0 22px var(--c-front);
  display: flex;
  flex-direction: column;
  align-items: center;
  padding-top: 10px;
}
.aq-stage-hero-sil::before {
  content: "";
  width: 28px;
  height: 28px;
  border-radius: 50%;
  background: #fde68a;
  box-shadow: 0 0 12px var(--c-front);
}
.aq-stage-caption {
  position: relative;
  z-index: 3;
  text-align: center;
  font-size: 12.5px;
  color: #fff8e7;
  background: rgba(8, 12, 20, 0.72);
  padding: 4px 10px;
  border-radius: 999px;
  border: 1px solid rgba(246, 196, 83, 0.35);
}
@keyframes aqPulse {
  0%, 100% { transform: scale(0.95, 0.96); opacity: 0.72; }
  50% { transform: scale(1.08, 1.12); opacity: 0.95; }
}
@keyframes aqRingGlow {
  0%, 100% { transform: perspective(180px) rotateX(62deg) scale(0.97); opacity: 0.78; }
  50% { transform: perspective(180px) rotateX(62deg) scale(1.06); opacity: 1; }
}
@keyframes aqSpin {
  to { transform: rotate(360deg); }
}

.aq-section {
  background: var(--aq-surface);
  border: 1.5px solid var(--aq-border);
  border-radius: 16px;
  padding: 20px;
  margin-bottom: 18px;
  box-shadow: 0 14px 32px -22px rgba(0, 0, 0, 0.75);
}
.aq-sec-head {
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
  align-items: center;
  gap: 10px;
  margin-bottom: 14px;
  padding-bottom: 10px;
  border-bottom: 1px solid rgba(246, 196, 83, 0.16);
}
.aq-sec-title {
  margin: 0;
  font-family: var(--font-display);
  font-size: 20px;
  color: var(--aq-gold);
}
.aq-sec-sub {
  font-size: 12.5px;
  color: var(--aq-muted);
}

.aq-mix-bar {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr)) auto;
  gap: 10px;
  align-items: end;
  background: var(--aq-surface-2);
  border: 1px solid rgba(246, 196, 83, 0.22);
  border-radius: 12px;
  padding: 14px;
}
.aq-mix-bar label {
  display: block;
  font-size: 12px;
  font-weight: 700;
  color: var(--aq-gold-soft);
  margin-bottom: 5px;
}
.aq-select {
  width: 100%;
  padding: 9px 10px;
  border-radius: 8px;
  border: 1px solid rgba(246, 196, 83, 0.35);
  background: #0b101b;
  color: #f8fafc;
  font-family: inherit;
  font-size: 13px;
}
.aq-copy-btn {
  padding: 9px 14px;
  border-radius: 8px;
  border: 1px solid #f6c453;
  background: linear-gradient(135deg, #f6c453, #d97706);
  color: #161006;
  font-weight: 800;
  font-size: 13px;
  cursor: pointer;
  white-space: nowrap;
}
.aq-copy-btn:hover { filter: brightness(1.08); }
.aq-cmd-preview {
  margin-top: 10px;
  padding: 9px 12px;
  border-radius: 8px;
  background: #090d16;
  border: 1px dashed rgba(246, 196, 83, 0.35);
  color: #fde68a;
  font-family: ui-monospace, SFMono-Regular, Consolas, monospace;
  font-size: 13px;
  word-break: break-all;
}

.aq-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(min(100%, 280px), 1fr));
  gap: 14px;
}
.aq-card {
  position: relative;
  display: flex;
  flex-direction: column;
  gap: 10px;
  border-radius: 14px;
  border: 1.5px solid rgba(255, 255, 255, 0.12);
  padding: 16px;
  color: #f8fafc;
  cursor: pointer;
  transition: transform 0.16s ease, border-color 0.16s ease, box-shadow 0.16s ease;
}
.aq-card:hover {
  transform: translateY(-2px);
  border-color: var(--aq-gold);
  box-shadow: 0 12px 28px -16px rgba(246, 196, 83, 0.45);
}
.aq-card.is-selected {
  border-color: var(--aq-gold);
  box-shadow: 0 0 0 2px rgba(246, 196, 83, 0.32), 0 12px 28px -16px rgba(0, 0, 0, 0.8);
}
.aq-card-top {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 10px;
}
.aq-swatch-orb {
  width: 42px;
  height: 42px;
  border-radius: 50%;
  flex-shrink: 0;
  border: 2px solid rgba(255, 255, 255, 0.5);
}
.aq-card-title {
  margin: 0;
  font-family: var(--font-display);
  font-size: 16.5px;
  color: #fff8e7;
}
.aq-card-tag {
  font-size: 11.5px;
  color: rgba(255, 255, 255, 0.72);
  font-weight: 700;
}
.aq-id-row {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}
.aq-id-chip {
  font-size: 11.5px;
  font-weight: 800;
  padding: 3px 8px;
  border-radius: 999px;
  background: rgba(8, 12, 20, 0.65);
  border: 1px solid rgba(255, 255, 255, 0.2);
  color: #f8fafc;
}
.aq-card-desc {
  margin: 0;
  font-size: 13px;
  line-height: 1.5;
  color: #dbe4f2;
}
.aq-unlock {
  margin-top: auto;
  padding-top: 9px;
  border-top: 1px solid rgba(255, 255, 255, 0.14);
  font-size: 12.2px;
  line-height: 1.5;
  color: #e2e8f0;
}
.aq-unlock strong { color: var(--aq-gold-soft); }

.aq-steps {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(min(100%, 220px), 1fr));
  gap: 12px;
}
.aq-step {
  background: var(--aq-surface-2);
  border: 1px solid rgba(246, 196, 83, 0.2);
  border-radius: 12px;
  padding: 14px;
}
.aq-step-num {
  display: inline-grid;
  place-items: center;
  width: 26px;
  height: 26px;
  border-radius: 50%;
  background: var(--aq-gold);
  color: #161006;
  font-weight: 900;
  font-size: 13px;
  margin-bottom: 8px;
}
.aq-step h3 {
  margin: 0 0 5px;
  font-size: 15px;
  color: #fff8e7;
}
.aq-step p {
  margin: 0;
  font-size: 13px;
  line-height: 1.5;
  color: var(--aq-muted);
}

.aq-cmd-list {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(min(100%, 280px), 1fr));
  gap: 10px;
}
.aq-cmd-item {
  display: flex;
  flex-direction: column;
  gap: 5px;
  background: #0d1320;
  border: 1px solid rgba(246, 196, 83, 0.2);
  border-radius: 10px;
  padding: 11px 13px;
}
.aq-cmd-code {
  display: inline-flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  padding: 5px 9px;
  border-radius: 7px;
  background: #172033;
  color: #fde68a;
  font-family: ui-monospace, SFMono-Regular, Consolas, monospace;
  font-size: 13px;
  font-weight: 700;
  border: 1px solid rgba(246, 196, 83, 0.28);
  cursor: pointer;
}
.aq-cmd-code:hover { background: #1e2b45; }
.aq-cmd-desc {
  font-size: 12.6px;
  color: var(--aq-muted);
  line-height: 1.45;
}

.aq-toast {
  position: fixed;
  bottom: 22px;
  left: 50%;
  transform: translateX(-50%) translateY(16px);
  background: #111827;
  color: #fde68a;
  border: 1px solid #f6c453;
  border-radius: 999px;
  padding: 9px 18px;
  font-size: 13px;
  font-weight: 700;
  opacity: 0;
  pointer-events: none;
  transition: opacity 0.2s ease, transform 0.2s ease;
  z-index: 999;
}
.aq-toast.is-show {
  opacity: 1;
  transform: translateX(-50%) translateY(0);
}

@media (max-width: 860px) {
  .aq-hero-grid { grid-template-columns: 1fr; }
  .aq-mix-bar { grid-template-columns: 1fr; }
}
</style>
CSS;

require __DIR__ . '/includes/portal_header.php';
?>
      <div class="aq-shell">
        <section class="aq-hero">
          <div class="aq-hero-grid">
            <div>
              <span class="aq-eyebrow">⚡ Hệ Thống Aura Không Cánh · Hoạt Động Live</span>
              <h1>Hào Quang 3 Lớp (#285–#314)</h1>
              <p>
                Trọn bộ <strong>10 Hào Quang 3 Lớp</strong> độc quyền tại <strong><?= e(SERVER_NAME) ?></strong> — thiết kế không cánh, gọn mắt, giữ nguyên hiệu ứng khi đổi map và hỗ trợ phối lớp tự do (Mix &amp; Match) hoàn toàn miễn phí tại <strong>NPC Santa → Tủ Hào Quang</strong>.
              </p>
              <div class="aq-layer-pills">
                <span class="aq-layer-pill"><strong>Lớp Sau (#285–#294):</strong> Lửa Khí</span>
                <span class="aq-layer-pill"><strong>Lớp Trước (#295–#304):</strong> Tia Sét</span>
                <span class="aq-layer-pill"><strong>Mặt Đất (#305–#314):</strong> Vòng Trận Pháp</span>
                <span class="aq-layer-pill"><strong>Top 1–3 Siêu Hạng:</strong> Tự nhận #294 / #285 / #287</span>
              </div>
              <div class="aq-cross-links">
                <a class="aq-cross-link" href="cong-cu.php#skh-aura">Tra cứu 14 Set Kích Hoạt 5/5 &amp; 10 Hào Quang →</a>
                <a class="aq-cross-link" href="cong-cu.php#chuyen-sinh">Mô phỏng Chuyển Sinh CS1–CS5 &amp; Đệ Tử 2.0 →</a>
              </div>
            </div>

            <div class="aq-preview-stage" id="aqStage" aria-label="Xem trước mô phỏng hào quang 3 lớp">
              <div class="aq-stage-aura-back" aria-hidden="true"></div>
              <div class="aq-stage-ring" aria-hidden="true"></div>
              <div class="aq-stage-front" aria-hidden="true"></div>
              <div class="aq-stage-hero-sil" aria-hidden="true"></div>
              <div class="aq-stage-caption" id="aqStageCaption">#285 · Bản Năng Vô Cực</div>
            </div>
          </div>
        </section>

        <section class="aq-section" id="bo-suu-tap">
          <div class="aq-sec-head">
            <h2 class="aq-sec-title">🔥 10 Bộ Hào Quang 3 Lớp &amp; Điều Kiện Mở Khóa</h2>
            <span class="aq-sec-sub">Bấm vào từng thẻ để xem mô phỏng màu 3 lớp trực tiếp</span>
          </div>

          <div class="aq-grid">
            <?php foreach ($auras as $idx => $a): ?>
              <article
                class="aq-card<?= $idx === 0 ? ' is-selected' : '' ?>"
                style="background: <?= e($a['bg']) ?>;"
                tabindex="0"
                role="button"
                data-aura-card
                data-back="<?= (int)$a['back'] ?>"
                data-name="<?= e($a['name']) ?>"
                data-c-back="<?= e($a['secondary']) ?>"
                data-c-front="<?= e($a['primary']) ?>"
                data-c-ring="<?= e($a['ringColor']) ?>"
              >
                <div class="aq-card-top">
                  <div>
                    <h3 class="aq-card-title"><?= e($a['name']) ?></h3>
                    <div class="aq-card-tag"><?= e($a['tag']) ?></div>
                  </div>
                  <span
                    class="aq-swatch-orb"
                    style="background: radial-gradient(circle at 35% 30%, <?= e($a['primary']) ?>, <?= e($a['secondary']) ?> 70%); box-shadow: 0 0 18px <?= e($a['secondary']) ?>;"
                    aria-hidden="true"
                  ></span>
                </div>

                <div class="aq-id-row">
                  <span class="aq-id-chip num">Lửa #<?= (int)$a['back'] ?></span>
                  <span class="aq-id-chip num">Sét #<?= (int)$a['front'] ?></span>
                  <span class="aq-id-chip num">Vòng #<?= (int)$a['ring'] ?></span>
                </div>

                <p class="aq-card-desc"><?= e($a['desc']) ?></p>

                <div class="aq-unlock">
                  <div><strong>Cải Trang VIP:</strong> <?= e($a['costumes']) ?></div>
                  <div><strong>Full Set 5/5:</strong> <?= e($a['sets']) ?></div>
                </div>
              </article>
            <?php endforeach; ?>
          </div>
          <p class="aq-inline-note">
            Muốn lọc nhanh hiệu ứng đủ bộ 5/5 theo từng hành tinh hoặc xem chỉ số cộng thêm? Mở
            <a href="cong-cu.php#skh-aura">Bảng tra cứu 14 Set Kích Hoạt 5/5 &amp; 10 Hào Quang 3 Lớp →</a>
            hoặc
            <a href="cong-cu.php#chuyen-sinh">Mô phỏng Chuyển Sinh CS1–CS5 &amp; Đệ Tử Tiến Hóa 2.0 →</a>.
          </p>
        </section>

        <section class="aq-section" id="phoi-lop">
          <div class="aq-sec-head">
            <h2 class="aq-sec-title">🎨 Phối Lớp Tự Do (Mix &amp; Match) tại NPC Santa</h2>
            <span class="aq-sec-sub">Tạo tối đa 1.000 tổ hợp Hào Quang khác nhau hoàn toàn miễn phí</span>
          </div>

          <div class="aq-steps" style="margin-bottom:14px;">
            <div class="aq-step">
              <span class="aq-step-num">1</span>
              <h3>Gặp NPC Santa</h3>
              <p>Tìm <strong>NPC Santa</strong> tại làng/đảo và mở menu chọn mục <strong>Tủ Hào Quang</strong>.</p>
            </div>
            <div class="aq-step">
              <span class="aq-step-num">2</span>
              <h3>Chọn Bộ Nhanh hoặc Phối Lớp</h3>
              <p>Chọn <strong>Bộ 1–5 / Bộ 6–10</strong> để bật trọn gói, hoặc vào <strong>Phối Lớp (Vòng / Sau / Trước)</strong> để tự chọn từng tầng.</p>
            </div>
            <div class="aq-step">
              <span class="aq-step-num">3</span>
              <h3>Giữ Khi Đổi Map</h3>
              <p>Mọi tổ hợp đều giữ nguyên khi chuyển khu/đổi map. Bạn có thể chọn <strong>Tự động</strong> hoặc <strong>Ẩn Hào Quang</strong> bất kỳ lúc nào.</p>
            </div>
          </div>

          <div class="aq-mix-bar">
            <div>
              <label for="aqMixRing">Vòng Trận Pháp (#305–#314)</label>
              <select id="aqMixRing" class="aq-select">
                <?php foreach ($auras as $a): ?>
                  <option value="<?= (int)$a['ring'] ?>" data-color="<?= e($a['ringColor']) ?>">#<?= (int)$a['ring'] ?> — <?= e($a['short']) ?></option>
                <?php endforeach; ?>
              </select>
            </div>
            <div>
              <label for="aqMixBack">Lửa Sau Lưng (#285–#294)</label>
              <select id="aqMixBack" class="aq-select">
                <?php foreach ($auras as $a): ?>
                  <option value="<?= (int)$a['back'] ?>" data-color="<?= e($a['secondary']) ?>">#<?= (int)$a['back'] ?> — <?= e($a['short']) ?></option>
                <?php endforeach; ?>
              </select>
            </div>
            <div>
              <label for="aqMixFront">Tia Sét Trước Mặt (#295–#304)</label>
              <select id="aqMixFront" class="aq-select">
                <?php foreach ($auras as $a): ?>
                  <option value="<?= (int)$a['front'] ?>" data-color="<?= e($a['primary']) ?>">#<?= (int)$a['front'] ?> — <?= e($a['short']) ?></option>
                <?php endforeach; ?>
              </select>
            </div>
            <button type="button" class="aq-copy-btn" id="aqCopyMixBtn">📋 Sao chép lệnh</button>
          </div>
          <div class="aq-cmd-preview" id="aqMixPreview">aura mix 305 285 295</div>
        </section>

        <section class="aq-section" id="lenh-chat">
          <div class="aq-sec-head">
            <h2 class="aq-sec-title">⌨️ Bộ Lệnh Chat Live Trong Game</h2>
            <span class="aq-sec-sub">Gõ trực tiếp trên khung chat game (bấm vào từng lệnh để sao chép)</span>
          </div>

          <div class="aq-cmd-list">
            <?php foreach ($commands as $c): ?>
              <div class="aq-cmd-item">
                <button type="button" class="aq-cmd-code" data-copy-cmd="<?= e($c['cmd']) ?>">
                  <span><?= e($c['cmd']) ?></span>
                  <span style="font-size:11px;opacity:0.75;">Copy</span>
                </button>
                <div class="aq-cmd-desc"><?= e($c['desc']) ?></div>
              </div>
            <?php endforeach; ?>
          </div>
        </section>
      </div>

      <div class="aq-toast" id="aqToast" role="status" aria-live="polite"></div>
<?php
$extraBodyJs = <<<'HTML'
<script>
(function () {
  var stage = document.getElementById('aqStage');
  var caption = document.getElementById('aqStageCaption');
  var cards = document.querySelectorAll('[data-aura-card]');
  var mixRing = document.getElementById('aqMixRing');
  var mixBack = document.getElementById('aqMixBack');
  var mixFront = document.getElementById('aqMixFront');
  var mixPreview = document.getElementById('aqMixPreview');
  var copyMixBtn = document.getElementById('aqCopyMixBtn');
  var toast = document.getElementById('aqToast');
  var toastTimer = null;

  function showToast(msg) {
    if (!toast) return;
    toast.textContent = msg;
    toast.classList.add('is-show');
    clearTimeout(toastTimer);
    toastTimer = setTimeout(function () { toast.classList.remove('is-show'); }, 2000);
  }

  function fallbackCopy(txt) {
    var ta = document.createElement('textarea');
    ta.value = txt;
    ta.setAttribute('readonly', '');
    ta.style.position = 'fixed';
    ta.style.top = '-9999px';
    ta.style.left = '-9999px';
    document.body.appendChild(ta);
    ta.focus();
    ta.select();
    var ok = false;
    try {
      ok = document.execCommand('copy');
    } catch (e) {
      ok = false;
    }
    document.body.removeChild(ta);
    showToast(ok ? ('✅ Đã sao chép: ' + txt) : ('Lệnh: ' + txt));
  }

  function copyText(txt) {
    if (navigator.clipboard && navigator.clipboard.writeText) {
      navigator.clipboard.writeText(txt).then(function () {
        showToast('✅ Đã sao chép: ' + txt);
      }).catch(function () {
        fallbackCopy(txt);
      });
    } else {
      fallbackCopy(txt);
    }
  }

  function applyStage(backColor, frontColor, ringColor, label) {
    if (!stage) return;
    stage.style.setProperty('--c-back', backColor);
    stage.style.setProperty('--c-front', frontColor);
    stage.style.setProperty('--c-ring', ringColor);
    if (caption) caption.textContent = label;
  }

  function syncMixPreview() {
    if (!mixRing || !mixBack || !mixFront || !mixPreview) return;
    var cmd = 'aura mix ' + mixRing.value + ' ' + mixBack.value + ' ' + mixFront.value;
    mixPreview.textContent = cmd;
    var rOpt = mixRing.options[mixRing.selectedIndex];
    var bOpt = mixBack.options[mixBack.selectedIndex];
    var fOpt = mixFront.options[mixFront.selectedIndex];
    applyStage(
      bOpt ? bOpt.getAttribute('data-color') : '#60a5fa',
      fOpt ? fOpt.getAttribute('data-color') : '#e2f4ff',
      rOpt ? rOpt.getAttribute('data-color') : '#bae6fd',
      'Mix: Vòng #' + mixRing.value + ' · Lửa #' + mixBack.value + ' · Sét #' + mixFront.value
    );
  }

  cards.forEach(function (card) {
    function activate() {
      cards.forEach(function (c) { c.classList.remove('is-selected'); });
      card.classList.add('is-selected');
      var backId = Number(card.getAttribute('data-back') || 285);
      applyStage(
        card.getAttribute('data-c-back') || '#60a5fa',
        card.getAttribute('data-c-front') || '#e2f4ff',
        card.getAttribute('data-c-ring') || '#bae6fd',
        '#' + backId + ' · ' + (card.getAttribute('data-name') || '')
      );
      if (mixBack) mixBack.value = String(backId);
      if (mixFront) mixFront.value = String(backId + 10);
      if (mixRing) mixRing.value = String(backId + 20);
      if (mixPreview) mixPreview.textContent = 'aura mix ' + (backId + 20) + ' ' + backId + ' ' + (backId + 10);
    }
    card.addEventListener('click', activate);
    card.addEventListener('keydown', function (e) {
      if (e.key === 'Enter' || e.key === ' ') {
        e.preventDefault();
        activate();
      }
    });
  });

  if (mixRing) mixRing.addEventListener('change', syncMixPreview);
  if (mixBack) mixBack.addEventListener('change', syncMixPreview);
  if (mixFront) mixFront.addEventListener('change', syncMixPreview);
  if (copyMixBtn) {
    copyMixBtn.addEventListener('click', function () {
      copyText(mixPreview ? mixPreview.textContent : 'aura mix 305 285 295');
    });
  }

  document.querySelectorAll('[data-copy-cmd]').forEach(function (btn) {
    btn.addEventListener('click', function () {
      copyText(btn.getAttribute('data-copy-cmd') || '');
    });
  });
})();
</script>
HTML;
require __DIR__ . '/includes/portal_footer.php';
?>
