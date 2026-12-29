<?php
require_once __DIR__ . '/includes/bootstrap.php';

$pageTitle = 'Radar Siêu Boss - ' . SITE_TITLE;
$activeNav = 'radar';
$showHomeBanner = false;

$s6LoadFlags = static function (?PDO $db): array {
    if (!$db instanceof PDO) {
        return [];
    }
    try {
        $st = $db->query('SELECT `events_json` FROM `web_event_state` WHERE `id` = 1 LIMIT 1');
        $raw = $st ? $st->fetchColumn() : false;
        if (is_string($raw) && $raw !== '') {
            $decoded = json_decode($raw, true);
            if (is_array($decoded)) {
                return $decoded;
            }
        }
    } catch (Throwable $e) {
        return [];
    }
    return [];
};
$s6FlagOn = static function (array $flags, string $key): bool {
    if (!array_key_exists($key, $flags)) {
        return false;
    }
    $v = $flags[$key];
    if (is_bool($v)) {
        return $v;
    }
    if (is_int($v) || is_float($v)) {
        return ((int)$v) !== 0;
    }
    return in_array(strtolower(trim((string)$v)), ['1', 'true', 'yes', 'on'], true);
};

$flags = $s6LoadFlags($pdo);
$isAdminViewer = is_array($currentUser ?? null) && ((int)($currentUser['is_admin'] ?? 0) === 1);
$adminOnlyLock = array_key_exists('FEATURE_NEW_FEATURES_ADMIN_ONLY', $flags)
    ? $s6FlagOn($flags, 'FEATURE_NEW_FEATURES_ADMIN_ONLY')
    : true;
$featureEnabled = (!$adminOnlyLock || $isAdminViewer) && $s6FlagOn($flags, 'FEATURE_BOSS_RADAR');

$fetchBossRadar = static function (): array {
    $secret = defined('JAVA_BRIDGE_SECRET') ? (string)JAVA_BRIDGE_SECRET : '';
    $tag = substr(hash('sha256', __DIR__ . '|' . $secret), 0, 12);
    $cacheDir = sys_get_temp_dir() . DIRECTORY_SEPARATOR . 'nrobear_cache_' . $tag;
    $cacheFile = $cacheDir . DIRECTORY_SEPARATOR . 'boss_radar_public.json';
    $ttl = 12;

    if (!is_link($cacheDir) && !is_link($cacheFile) && is_file($cacheFile) && (time() - (int)@filemtime($cacheFile)) < $ttl) {
        $cached = json_decode((string)@file_get_contents($cacheFile), true);
        if (is_array($cached) && isset($cached['rows'])) {
            return $cached;
        }
    }

    $result = [
        'ok' => false,
        'bridge_online' => false,
        'updated_at' => date('Y-m-d H:i:s'),
        'stats' => ['total' => 0, 'alive_on_map' => 0, 'resting' => 0],
        'rows' => [],
    ];

    if (defined('JAVA_BRIDGE_URL') && defined('JAVA_BRIDGE_SECRET') && (string)JAVA_BRIDGE_SECRET !== '') {
        $url = rtrim((string)JAVA_BRIDGE_URL, '/') . '/api';
        $secret = (string)JAVA_BRIDGE_SECRET;
        $reqBody = json_encode([
            'method' => 'GET',
            'action' => 'bosses_list',
            'admin_id' => 0,
            'admin_user' => 'BossRadar',
            'payload' => ['state' => 'all'],
        ], JSON_UNESCAPED_UNICODE | JSON_UNESCAPED_SLASHES);

        $rawResp = null;
        if (function_exists('curl_init')) {
            $ch = @curl_init($url);
            if ($ch) {
                curl_setopt_array($ch, [
                    CURLOPT_RETURNTRANSFER => true,
                    CURLOPT_POST => true,
                    CURLOPT_POSTFIELDS => $reqBody,
                    CURLOPT_CONNECTTIMEOUT => 1,
                    CURLOPT_TIMEOUT => 2,
                    CURLOPT_HTTPHEADER => [
                        'Content-Type: application/json; charset=UTF-8',
                        'X-Bridge-Secret: ' . $secret,
                        'Accept: application/json',
                    ],
                ]);
                $body = curl_exec($ch);
                $code = (int)curl_getinfo($ch, CURLINFO_HTTP_CODE);
                curl_close($ch);
                if (is_string($body) && $code >= 200 && $code < 300) {
                    $rawResp = $body;
                }
            }
        } else {
            $ctx = stream_context_create([
                'http' => [
                    'method' => 'POST',
                    'timeout' => 1.8,
                    'ignore_errors' => true,
                    'header' => "Content-Type: application/json; charset=UTF-8\r\nX-Bridge-Secret: {$secret}\r\nAccept: application/json\r\nContent-Length: " . strlen($reqBody) . "\r\n",
                    'content' => $reqBody,
                ],
            ]);
            $body = @file_get_contents($url, false, $ctx);
            $httpOk = false;
            if (isset($http_response_header) && is_array($http_response_header)) {
                for ($hi = count($http_response_header) - 1; $hi >= 0; $hi--) {
                    if (preg_match('#^HTTP/\S+\s+(\d{3})#i', (string)$http_response_header[$hi], $hm) === 1) {
                        $hCode = (int)$hm[1];
                        $httpOk = ($hCode >= 200 && $hCode < 300);
                        break;
                    }
                }
            }
            if ($httpOk && is_string($body) && $body !== '') {
                $rawResp = $body;
            }
        }

        if ($rawResp !== null) {
            $decoded = json_decode($rawResp, true);
            $rawRows = is_array($decoded['rows'] ?? null)
                ? $decoded['rows']
                : (is_array($decoded['data']['rows'] ?? null) ? $decoded['data']['rows'] : null);
            if (is_array($rawRows)) {
                $safeRows = [];
                $aliveCount = 0;
                $restCount = 0;
                foreach ($rawRows as $r) {
                    if (!is_array($r)) {
                        continue;
                    }
                    $isOnMap = !empty($r['is_on_map']);
                    if ($isOnMap) {
                        $aliveCount++;
                    } else {
                        $restCount++;
                    }
                    $hp = (float)($r['hp'] ?? 0);
                    $hpMax = (float)($r['hp_max'] ?? 0);
                    $hpPct = $hpMax > 0 ? max(0, min(100, (int)round(($hp / $hpMax) * 100))) : 0;

                    // Sanitize strictly: NEVER expose uid, x, y, zone_id, target_name, players_in_zone
                    $safeRows[] = [
                        'boss_id' => (int)($r['boss_id'] ?? 0),
                        'name' => (string)($r['name'] ?? 'Boss'),
                        'group' => (string)($r['group'] ?? ''),
                        'is_on_map' => $isOnMap,
                        'hp_pct' => $isOnMap ? $hpPct : 0,
                        'map_id' => $isOnMap ? (int)($r['map_id'] ?? -1) : -1,
                        'map_name' => $isOnMap ? (string)($r['map_name'] ?? 'Chưa rõ') : 'Đang hồi sinh',
                        'rest_left_sec' => max(0, (int)($r['rest_left_sec'] ?? 0)),
                    ];
                }
                usort($safeRows, static function (array $a, array $b): int {
                    if ($a['is_on_map'] !== $b['is_on_map']) {
                        return $a['is_on_map'] ? -1 : 1;
                    }
                    return strcmp($a['name'], $b['name']);
                });
                $result = [
                    'ok' => true,
                    'bridge_online' => true,
                    'updated_at' => date('Y-m-d H:i:s'),
                    'stats' => [
                        'total' => count($safeRows),
                        'alive_on_map' => $aliveCount,
                        'resting' => $restCount,
                    ],
                    'rows' => array_slice($safeRows, 0, 120),
                ];
            }
        }
    }

    if (!is_link($cacheDir)) {
        if (!is_dir($cacheDir)) {
            @mkdir($cacheDir, 0700, true);
        }
        if (!is_link($cacheDir) && is_dir($cacheDir) && !is_link($cacheFile)) {
            @file_put_contents($cacheFile, (string)json_encode($result, JSON_UNESCAPED_UNICODE), LOCK_EX);
        }
    }
    return $result;
};

if (($_GET['format'] ?? '') === 'json') {
    header('Content-Type: application/json; charset=UTF-8');
    header('Cache-Control: no-store, max-age=0');
    if (!$featureEnabled) {
        echo json_encode(['ok' => false, 'disabled' => true, 'message' => 'Tính năng sắp ra mắt.'], JSON_UNESCAPED_UNICODE);
        exit;
    }
    echo json_encode($fetchBossRadar(), JSON_UNESCAPED_UNICODE);
    exit;
}

$radar = ['ok' => false, 'bridge_online' => false, 'updated_at' => '', 'stats' => ['total' => 0, 'alive_on_map' => 0, 'resting' => 0], 'rows' => []];
$recentKills = [];

if ($featureEnabled) {
    $radar = $fetchBossRadar();
    if ($pdo instanceof PDO) {
        try {
            $stKills = $pdo->query(
                "SELECT `player_name`, `boss_name`, `map_id`, `rare_drop`, `killed_at` " .
                "FROM `boss_endgame_logs` ORDER BY `id` DESC LIMIT 20"
            );
            $recentKills = $stKills ? ($stKills->fetchAll(PDO::FETCH_ASSOC) ?: []) : [];
        } catch (Throwable $e) {
            $recentKills = [];
        }
    }
}

$stateFilter = (string)($_GET['state'] ?? 'all');
if (!in_array($stateFilter, ['all', 'alive', 'rest'], true)) {
    $stateFilter = 'all';
}

$filteredRows = array_values(array_filter($radar['rows'], static function (array $r) use ($stateFilter): bool {
    if ($stateFilter === 'alive') {
        return !empty($r['is_on_map']);
    }
    if ($stateFilter === 'rest') {
        return empty($r['is_on_map']);
    }
    return true;
}));

$extraHeadHtml = <<<'HTML'
<style>
.br-coming{background:#fffaf1;border:1.5px dashed #d9b689;border-radius:var(--radius-lg);padding:26px 18px;text-align:center}
.br-stats{display:grid;grid-template-columns:repeat(auto-fit,minmax(min(100%,160px),1fr));gap:10px;margin-bottom:14px}
.br-card{min-width:0;overflow-wrap:anywhere;background:#fffaf1;border:1px solid #dfc198;border-radius:var(--radius-md);padding:12px 14px}
.br-lbl{font-size:11.5px;font-weight:700;color:var(--ink-muted);text-transform:uppercase;letter-spacing:.02em}
.br-val{font-family:var(--font-num);font-size:21px;font-weight:800;color:var(--wood-dark);margin-top:3px;overflow-wrap:anywhere}
.br-pill-alive{display:inline-block;padding:2px 9px;border-radius:999px;background:rgba(6,95,70,0.08);border:1px solid rgba(6,95,70,0.24);color:var(--ok);font-size:12px;font-weight:700}
.br-pill-rest{display:inline-block;padding:2px 9px;border-radius:999px;background:rgba(86,29,0,0.06);border:1px solid rgba(86,29,0,0.1);color:var(--ink-muted);font-size:12px;font-weight:700}
.br-toolbar{display:flex;gap:10px;flex-wrap:wrap;align-items:center;justify-content:space-between;margin-bottom:12px}
</style>
HTML;

require __DIR__ . '/includes/portal_header.php';
?>
      <section class="nro-panel">
        <div class="nro-panel-head">
          <h1 class="nro-panel-title">Radar Siêu Boss Trực Tuyến</h1>
          <span style="font-size:12.5px;color:#ffd480;font-weight:600;" id="brUpdatedAt">
            <?= $featureEnabled ? ('Cập nhật: ' . e((string)$radar['updated_at'])) : 'Sắp ra mắt' ?>
          </span>
        </div>

        <div class="nro-panel-body">
          <?php if (!$featureEnabled): ?>
            <div class="br-coming">
              <div style="font-size:20px;font-weight:800;color:var(--wood-dark);margin-bottom:8px;">Tính năng sắp ra mắt</div>
              <p style="color:var(--ink-muted);max-width:620px;margin:0 auto 18px;">
                Radar Siêu Boss trực tuyến đang chờ Ban Quản Trị kích hoạt. Dữ liệu hiển thị công khai được làm sạch hoàn toàn, không lộ khu/tọa độ để giữ tính cạnh tranh khi săn Boss.
              </p>
              <a class="btn btn-gold" href="bang-xep-hang.php?tab=boss_endgame">Xem BXH Siêu Boss</a>
            </div>
          <?php else: ?>
            <?php if (!$radar['bridge_online']): ?>
              <div class="alert alert-err">Máy chủ game hiện tạm thời chưa phản hồi Radar. Bạn vẫn có thể xem lịch sử hạ Boss phía dưới.</div>
            <?php endif; ?>

            <div class="br-stats">
              <div class="br-card">
                <div class="br-lbl">Tổng Boss theo dõi</div>
                <div class="br-val" id="brTotal"><?= (int)$radar['stats']['total'] ?></div>
              </div>
              <div class="br-card">
                <div class="br-lbl">Đang xuất hiện</div>
                <div class="br-val" style="color:var(--ok);" id="brAlive"><?= (int)$radar['stats']['alive_on_map'] ?></div>
              </div>
              <div class="br-card">
                <div class="br-lbl">Đang hồi sinh</div>
                <div class="br-val" style="color:var(--ink-muted);" id="brRest"><?= (int)$radar['stats']['resting'] ?></div>
              </div>
            </div>

            <div class="br-toolbar">
              <div class="tab-bar" style="margin:0;">
                <a class="tab-link<?= $stateFilter === 'all' ? ' is-active' : '' ?>" href="radar-boss.php?state=all">Tất cả</a>
                <a class="tab-link<?= $stateFilter === 'alive' ? ' is-active' : '' ?>" href="radar-boss.php?state=alive">Đang xuất hiện</a>
                <a class="tab-link<?= $stateFilter === 'rest' ? ' is-active' : '' ?>" href="radar-boss.php?state=rest">Đang hồi sinh</a>
              </div>
              <div style="display:flex;gap:8px;align-items:center;">
                <button type="button" id="brRefreshBtn" class="btn btn-sm btn-gold">Làm mới</button>
              </div>
            </div>

            <div class="nro-table-wrap">
              <table class="nro-table">
                <thead>
                  <tr>
                    <th>Tên Boss</th>
                    <th>Nhóm</th>
                    <th>Trạng thái</th>
                    <th>Bản đồ</th>
                    <th class="col-num">HP %</th>
                    <th class="col-num">Hồi sinh</th>
                  </tr>
                </thead>
                <tbody id="brTableBody" data-filter="<?= e($stateFilter) ?>">
                  <?php if (empty($filteredRows)): ?>
                    <tr><td colspan="6" class="empty-cell">Chưa có dữ liệu Boss trực tuyến.</td></tr>
                  <?php else: ?>
                    <?php foreach ($filteredRows as $b): ?>
                      <tr>
                        <td><strong><?= e($b['name']) ?></strong></td>
                        <td><?= e($b['group']) ?></td>
                        <td>
                          <?php if (!empty($b['is_on_map'])): ?>
                            <span class="br-pill-alive">Đang sống</span>
                          <?php else: ?>
                            <span class="br-pill-rest">Đang nghỉ</span>
                          <?php endif; ?>
                        </td>
                        <td><?= e($b['map_name']) ?><?= (int)$b['map_id'] >= 0 ? ' (#' . (int)$b['map_id'] . ')' : '' ?></td>
                        <td class="col-num"><?= !empty($b['is_on_map']) ? ((int)$b['hp_pct'] . '%') : '—' ?></td>
                        <td class="col-num"><?= empty($b['is_on_map']) && (int)$b['rest_left_sec'] > 0 ? ((int)$b['rest_left_sec'] . 's') : '—' ?></td>
                      </tr>
                    <?php endforeach; ?>
                  <?php endif; ?>
                </tbody>
              </table>
            </div>

            <h2 style="margin:18px 0 10px;color:#561d00;font-size:15.5px;">20 Lần Hạ Siêu Boss Endgame Gần Nhất</h2>
            <div class="nro-table-wrap">
              <table class="nro-table">
                <thead>
                  <tr>
                    <th>Thợ săn</th>
                    <th>Siêu Boss</th>
                    <th class="col-num">Map</th>
                    <th>Đồ hiếm rơi</th>
                    <th>Thời gian</th>
                  </tr>
                </thead>
                <tbody>
                  <?php if (empty($recentKills)): ?>
                    <tr><td colspan="5" class="empty-cell">Chưa có nhật ký hạ Siêu Boss Endgame.</td></tr>
                  <?php else: ?>
                    <?php foreach ($recentKills as $rk): ?>
                      <tr>
                        <td><strong><?= e((string)$rk['player_name']) ?></strong></td>
                        <td><?= e((string)$rk['boss_name']) ?></td>
                        <td class="col-num">#<?= (int)$rk['map_id'] ?></td>
                        <td><?= (string)($rk['rare_drop'] ?? '') !== '' ? ('<strong style="color:#92400e;">' . e((string)$rk['rare_drop']) . '</strong>') : '—' ?></td>
                        <td><?= e((string)$rk['killed_at']) ?></td>
                      </tr>
                    <?php endforeach; ?>
                  <?php endif; ?>
                </tbody>
              </table>
            </div>
          <?php endif; ?>
        </div>
      </section>
<?php
if ($featureEnabled) {
    $extraBodyJs = <<<'HTML'
<script>
(function () {
  var btn = document.getElementById('brRefreshBtn');
  var tbody = document.getElementById('brTableBody');
  if (!btn || !tbody) return;
  function esc(s) {
    return String(s == null ? '' : s)
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;');
  }
  function refresh() {
    btn.disabled = true;
    fetch('radar-boss.php?format=json', { headers: { Accept: 'application/json' } })
      .then(function (r) { return r.json(); })
      .then(function (data) {
        if (!data || data.disabled) return;
        var st = data.stats || {};
        var elT = document.getElementById('brTotal');
        var elA = document.getElementById('brAlive');
        var elR = document.getElementById('brRest');
        var elU = document.getElementById('brUpdatedAt');
        if (elT) elT.textContent = String(st.total || 0);
        if (elA) elA.textContent = String(st.alive_on_map || 0);
        if (elR) elR.textContent = String(st.resting || 0);
        if (elU && data.updated_at) elU.textContent = 'Cập nhật: ' + data.updated_at;
        var f = tbody.getAttribute('data-filter') || 'all';
        var rows = (data.rows || []).filter(function (b) {
          if (f === 'alive') return !!b.is_on_map;
          if (f === 'rest') return !b.is_on_map;
          return true;
        });
        if (!rows.length) {
          tbody.innerHTML = '<tr><td colspan="6" class="empty-cell">Chưa có dữ liệu Boss trực tuyến.</td></tr>';
          return;
        }
        tbody.innerHTML = rows.map(function (b) {
          var alive = !!b.is_on_map;
          var mapTxt = esc(b.map_name) + (b.map_id >= 0 ? ' (#' + Number(b.map_id) + ')' : '');
          var restTxt = (!alive && b.rest_left_sec > 0) ? (Number(b.rest_left_sec) + 's') : '—';
          return '<tr>' +
            '<td><strong>' + esc(b.name) + '</strong></td>' +
            '<td>' + esc(b.group) + '</td>' +
            '<td><span class="' + (alive ? 'br-pill-alive' : 'br-pill-rest') + '">' + (alive ? 'Đang sống' : 'Đang nghỉ') + '</span></td>' +
            '<td>' + mapTxt + '</td>' +
            '<td class="col-num">' + (alive ? (Number(b.hp_pct) + '%') : '—') + '</td>' +
            '<td class="col-num">' + restTxt + '</td>' +
            '</tr>';
        }).join('');
      })
      .catch(function () {})
      .finally(function () { btn.disabled = false; });
  }
  btn.addEventListener('click', refresh);
})();
</script>
HTML;
}
require __DIR__ . '/includes/portal_footer.php';
