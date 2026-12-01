<?php
// BrevoMobile RP - admin panel for player reports.
// Upload next to index.php and config.php, open https://your-site/brevomobile-api/admin.php in a browser.
// Login: the same e-mail (or character name) + password as in the app. The panel opens only when one of
// that account's characters is an admin in the game (accounts.pAdmin > 0). config.php 'admins' is a spare login.
declare(strict_types=1);

$cfg = require __DIR__ . '/config.php';
require __DIR__ . '/schema.php';
session_name('brevomobile_admin');
session_set_cookie_params(['lifetime' => 0, 'path' => '/', 'secure' => !empty($_SERVER['HTTPS']), 'httponly' => true, 'samesite' => 'Strict']);
session_start();
header('X-Frame-Options: DENY');
header('Referrer-Policy: no-referrer');
header("Content-Security-Policy: default-src 'self'; img-src * data:; style-src 'self' 'unsafe-inline'; script-src 'self' 'unsafe-inline'; form-action 'self'");

function h($s): string { return htmlspecialchars((string)$s, ENT_QUOTES | ENT_SUBSTITUTE, 'UTF-8'); }
function csrf(): string { if (empty($_SESSION['csrf'])) $_SESSION['csrf'] = bin2hex(random_bytes(16)); return $_SESSION['csrf']; }
function checkCsrf(): void { if (!hash_equals($_SESSION['csrf'] ?? '', (string)($_POST['csrf'] ?? ''))) { http_response_code(400); exit('Form expired, go back and try again.'); } }
function go(string $q = ''): void { header('Location: admin.php' . ($q ? '?' . $q : '')); exit; }
function ago(string $ts): string {
    $d = time() - strtotime($ts);
    if ($d < 60) return 'just now';
    if ($d < 3600) return intdiv($d, 60) . ' min ago';
    if ($d < 86400) return intdiv($d, 3600) . ' h ago';
    return intdiv($d, 86400) . ' d ago';
}
$STATUS = ['pending' => 'Pending', 'review' => 'In review', 'accepted' => 'Accepted', 'rejected' => 'Rejected'];

try {
    $db = new PDO("mysql:host={$cfg['db_host']};port={$cfg['db_port']};dbname={$cfg['db_name']};charset=utf8mb4",
        $cfg['db_user'], $cfg['db_pass'],
        [PDO::ATTR_ERRMODE => PDO::ERRMODE_EXCEPTION, PDO::ATTR_DEFAULT_FETCH_MODE => PDO::FETCH_ASSOC, PDO::ATTR_EMULATE_PREPARES => false]);
    if (!empty($cfg['auto_schema'])) {
        foreach (array_filter(array_map('trim', explode(';', file_get_contents(__DIR__ . '/schema.sql')))) as $sql) $db->exec($sql);
        ensureColumns($db);
    }
} catch (Throwable $e) {
    error_log('brevomobile admin db: ' . $e->getMessage());
    http_response_code(503);
    exit('Database unavailable. Check config.php.');
}
$ip = substr($_SERVER['REMOTE_ADDR'] ?? '0', 0, 45);

/** Highest-level admin character of a launcher account (accounts.pAdmin > 0), or null. */
function gameAdmin(PDO $db, int $accountId): ?array {
    try {
        $s = $db->prepare('SELECT c.name, g.pAdmin AS lvl FROM launcher_characters c JOIN accounts g ON g.pID = c.game_pid WHERE c.account_id = ? AND g.pAdmin > 0 ORDER BY g.pAdmin DESC LIMIT 1');
        $s->execute([$accountId]);
        $r = $s->fetch();
        return $r ?: null;
    } catch (Throwable $e) {
        error_log('brevomobile admin check: ' . $e->getMessage());
        return null;
    }
}

// an admin who lost the admin level in the game is logged out at the next click
if (isset($_SESSION['admin_acc']) && !gameAdmin($db, (int)$_SESSION['admin_acc'])) { $_SESSION = []; session_destroy(); session_start(); }
$me = $_SESSION['admin'] ?? null;
$error = '';

// ---------------------------------------------------------------- login / logout
if (($_POST['do'] ?? '') === 'login') {
    checkCsrf();
    $s = $db->prepare("SELECT COUNT(*) c FROM launcher_login_attempts WHERE ip = ? AND at_time > (NOW() - INTERVAL 10 MINUTE)");
    $s->execute(['adm:' . substr($ip, 0, 40)]);
    if ((int)$s->fetch()['c'] >= 8) {
        $error = 'Too many tries. Wait 10 minutes.';
    } else {
        $name = trim((string)($_POST['name'] ?? ''));
        $pass = (string)($_POST['password'] ?? '');
        $error = 'Wrong name or password.';

        // 1) game account: launcher e-mail or character name + launcher password, admin level from the game
        $acc = null;
        if (strpos($name, '@') !== false) {
            $s = $db->prepare('SELECT id, password_hash FROM launcher_accounts WHERE email = ? AND status = 0');
            $s->execute([$name]);
        } else {
            $s = $db->prepare('SELECT a.id, a.password_hash FROM launcher_characters c JOIN launcher_accounts a ON a.id = c.account_id WHERE c.name = ? AND a.status = 0');
            $s->execute([$name]);
        }
        $acc = $s->fetch();
        if ($acc && $acc['password_hash'] !== '' && password_verify($pass, $acc['password_hash'])) {
            $adm = gameAdmin($db, (int)$acc['id']);
            if ($adm) {
                session_regenerate_id(true);
                $_SESSION['admin'] = $adm['name'] . ' (admin ' . $adm['lvl'] . ')';
                $_SESSION['admin_acc'] = (int)$acc['id'];
                go();
            }
            $error = 'This account has no admin character in the game.';
        } else {
            // 2) spare login from config.php
            $stored = $cfg['admins'][$name] ?? null;
            $ok = is_string($stored) && $stored !== '' && strpos($stored, 'CHANGE-ME') !== 0
                && (strpos($stored, '$2y$') === 0 || strpos($stored, '$argon2') === 0 ? password_verify($pass, $stored) : hash_equals($stored, $pass));
            if ($ok) {
                session_regenerate_id(true);
                $_SESSION['admin'] = $name;
                unset($_SESSION['admin_acc']);
                go();
            }
        }
        $db->prepare('INSERT INTO launcher_login_attempts (ip, at_time) VALUES (?, NOW())')->execute(['adm:' . substr($ip, 0, 40)]);
    }
}
if (isset($_GET['logout'])) { $_SESSION = []; session_destroy(); go(); }

// ---------------------------------------------------------------- actions on a report
if ($me && ($_POST['do'] ?? '') === 'answer') {
    checkCsrf();
    $id = (int)($_POST['id'] ?? 0);
    $status = (string)($_POST['status'] ?? 'review');
    if (!isset($STATUS[$status])) $status = 'review';
    $verdict = mb_substr(trim((string)($_POST['verdict'] ?? '')), 0, 120);
    $msg = mb_substr(trim((string)($_POST['message'] ?? '')), 0, 1500);
    $s = $db->prepare('SELECT status FROM launcher_reports WHERE id = ?');
    $s->execute([$id]);
    $old = $s->fetch();
    if ($old) {
        if ($msg !== '') {
            $db->prepare("INSERT INTO launcher_report_messages (report_id, author, author_name, message) VALUES (?, 'admin', ?, ?)")->execute([$id, $me, $msg]);
        }
        if ($old['status'] !== $status) {
            $text = 'Status changed to ' . $STATUS[$status] . ($verdict !== '' ? ' - ' . $verdict : '') . '.';
            $db->prepare("INSERT INTO launcher_report_messages (report_id, author, author_name, message) VALUES (?, 'system', ?, ?)")->execute([$id, $me, $text]);
        }
        $db->prepare('UPDATE launcher_reports SET status = ?, verdict = ?, handled_by = ?, player_unread = 1, admin_unread = 0 WHERE id = ?')
           ->execute([$status, $verdict, $me, $id]);
    }
    go('id=' . $id . '&saved=1');
}
if ($me && ($_POST['do'] ?? '') === 'take') {
    checkCsrf();
    $id = (int)($_POST['id'] ?? 0);
    $db->prepare("UPDATE launcher_reports SET status = 'review', handled_by = ?, player_unread = 1 WHERE id = ? AND status = 'pending'")->execute([$me, $id]);
    $db->prepare("INSERT INTO launcher_report_messages (report_id, author, author_name, message) VALUES (?, 'system', ?, ?)")
       ->execute([$id, $me, 'An admin (' . $me . ') is now reviewing this report.']);
    go('id=' . $id);
}

// ---------------------------------------------------------------- data for the page
$view = null; $messages = [];
if ($me && isset($_GET['id'])) {
    $s = $db->prepare('SELECT r.*, a.email FROM launcher_reports r JOIN launcher_accounts a ON a.id = r.account_id WHERE r.id = ?');
    $s->execute([(int)$_GET['id']]);
    $view = $s->fetch() ?: null;
    if ($view) {
        $db->prepare('UPDATE launcher_reports SET admin_unread = 0, updated_at = updated_at WHERE id = ?')->execute([$view['id']]);
        $m = $db->prepare('SELECT * FROM launcher_report_messages WHERE report_id = ? ORDER BY id');
        $m->execute([$view['id']]);
        $messages = $m->fetchAll();
        $c = $db->prepare('SELECT COUNT(*) c FROM launcher_reports WHERE violator_name = ? AND status = \'accepted\'');
        $c->execute([$view['violator_name']]);
        $view['violator_history'] = (int)$c->fetch()['c'];
    }
}
$counts = ['pending' => 0, 'review' => 0, 'accepted' => 0, 'rejected' => 0];
$list = [];
if ($me) {
    foreach ($db->query('SELECT status, COUNT(*) c FROM launcher_reports GROUP BY status') as $r) $counts[$r['status']] = (int)$r['c'];
    $filter = (string)($_GET['f'] ?? 'open');
    $q = trim((string)($_GET['q'] ?? ''));
    $where = []; $args = [];
    if ($filter === 'open') $where[] = "status IN ('pending','review')";
    elseif (isset($STATUS[$filter])) { $where[] = 'status = ?'; $args[] = $filter; }
    if ($q !== '') {
        $where[] = '(violator_name LIKE ? OR reporter_name LIKE ? OR id = ?)';
        $like = '%' . str_replace(['%', '_'], ['\%', '\_'], $q) . '%';
        array_push($args, $like, $like, (int)ltrim($q, '#'));
    }
    $sql = 'SELECT * FROM launcher_reports' . ($where ? ' WHERE ' . implode(' AND ', $where) : '') . ' ORDER BY admin_unread DESC, updated_at DESC LIMIT 60';
    $s = $db->prepare($sql);
    $s->execute($args);
    $list = $s->fetchAll();
}
$verdicts = ['Warning', 'Mute 60 min', 'Jail 30 min', 'Jail 120 min', 'Kick', 'Ban 3 days', 'Ban 7 days', 'Permanent ban', 'Not enough proof', 'No rule broken'];
?><!doctype html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<meta name="robots" content="noindex,nofollow">
<title>BrevoMobile RP · Reports</title>
<style>
:root { --ink:#07070C; --panel:#100E18; --panel2:#171422; --line:rgba(255,255,255,.12); --text:#F4F2F7; --dim:#ABA7BA;
  --brevomobile:#FF2D55; --ember:#FF7A3D; --ice:#3BE3FF; --ok:#2EE59D; --warn:#FFC94D; color-scheme: dark; }
* { box-sizing: border-box; }
body { margin: 0; background: var(--ink); color: var(--text); font: 15px/1.5 system-ui, -apple-system, "Segoe UI", Roboto, sans-serif; }
a { color: var(--ice); }
.top { position: sticky; top: 0; z-index: 5; display: flex; align-items: center; gap: 14px; padding: 12px max(16px, env(safe-area-inset-left)); background: rgba(7,7,12,.92); border-bottom: 1px solid var(--line); backdrop-filter: blur(8px); }
.brand { font: italic 900 20px/1 system-ui; letter-spacing: .02em; text-transform: uppercase; }
.brand b { color: var(--brevomobile); }
.top .me { margin-left: auto; color: var(--dim); font-size: 14px; }
.wrap { max-width: 1200px; margin: 0 auto; padding: 18px max(16px, env(safe-area-inset-left)) 40px; display: grid; grid-template-columns: minmax(0, 420px) minmax(0, 1fr); gap: 18px; }
@media (max-width: 860px) { .wrap { grid-template-columns: 1fr; } .wrap.has-view .list-col { display: none; } }
.card { background: var(--panel); border: 1px solid var(--line); border-radius: 10px; }
.stats { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 8px; margin-bottom: 12px; }
.stat { padding: 10px 12px; border-radius: 8px; background: var(--panel2); border: 1px solid var(--line); text-decoration: none; color: var(--text); }
.stat b { display: block; font-size: 22px; font-variant-numeric: tabular-nums; }
.stat span { font-size: 12px; color: var(--dim); text-transform: uppercase; letter-spacing: .08em; }
.stat.on { border-color: var(--brevomobile); }
.filters { display: flex; gap: 6px; flex-wrap: wrap; margin-bottom: 10px; }
.filters a { padding: 6px 12px; border-radius: 6px; background: var(--panel2); color: var(--dim); text-decoration: none; font-size: 13px; font-weight: 700; }
.filters a.on { background: linear-gradient(100deg, var(--brevomobile), var(--ember)); color: #fff; }
.search { display: flex; gap: 6px; margin-bottom: 12px; }
input, select, textarea { width: 100%; background: #0B0A12; color: var(--text); border: 1px solid var(--line); border-radius: 6px; padding: 10px 12px; font: inherit; }
input:focus, select:focus, textarea:focus { outline: 2px solid var(--ice); outline-offset: 0; }
button, .btn { appearance: none; border: 0; cursor: pointer; border-radius: 6px; padding: 10px 16px; font: 800 14px system-ui; letter-spacing: .03em; color: #fff; background: linear-gradient(100deg, var(--brevomobile), var(--ember)); text-decoration: none; display: inline-flex; align-items: center; gap: 8px; }
.btn.ghost { background: var(--panel2); border: 1px solid var(--line); color: var(--text); }
.items { display: flex; flex-direction: column; gap: 8px; }
.item { display: block; padding: 12px 14px; border-radius: 8px; background: var(--panel); border: 1px solid var(--line); text-decoration: none; color: var(--text); }
.item.sel { border-color: var(--brevomobile); background: #1A0F18; }
.item .r1 { display: flex; align-items: center; gap: 8px; }
.item .id { color: var(--dim); font-variant-numeric: tabular-nums; font-size: 13px; }
.item .who { font-weight: 800; flex: 1; min-width: 0; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.item .r2 { color: var(--dim); font-size: 13px; margin-top: 2px; }
.dot { width: 9px; height: 9px; border-radius: 50%; background: var(--brevomobile); box-shadow: 0 0 0 3px rgba(255,45,85,.25); flex: none; }
.pill { display: inline-block; padding: 3px 9px; border-radius: 999px; font: 800 11px system-ui; letter-spacing: .06em; text-transform: uppercase; white-space: nowrap; }
.p-pending { background: rgba(255,201,77,.15); color: var(--warn); }
.p-review { background: rgba(59,227,255,.14); color: var(--ice); }
.p-accepted { background: rgba(46,229,157,.14); color: var(--ok); }
.p-rejected { background: rgba(255,77,109,.14); color: #FF8A9C; }
.view { padding: 18px; }
.view h1 { margin: 0 0 4px; font: italic 900 24px/1.15 system-ui; text-transform: uppercase; }
.grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(170px, 1fr)); gap: 10px; margin: 14px 0; }
.kv { background: var(--panel2); border: 1px solid var(--line); border-radius: 8px; padding: 10px 12px; min-width: 0; }
.kv span { display: block; font-size: 11px; color: var(--dim); text-transform: uppercase; letter-spacing: .1em; }
.kv b { overflow-wrap: anywhere; }
.desc { white-space: pre-wrap; background: var(--panel2); border: 1px solid var(--line); border-radius: 8px; padding: 12px 14px; overflow-wrap: anywhere; }
.evi { display: flex; gap: 10px; align-items: center; flex-wrap: wrap; margin: 12px 0; }
.evi img { max-width: 100%; max-height: 320px; border-radius: 8px; border: 1px solid var(--line); display: block; }
.thread { display: flex; flex-direction: column; gap: 10px; margin: 16px 0; }
.msg { max-width: 85%; padding: 10px 12px; border-radius: 10px; background: var(--panel2); border: 1px solid var(--line); white-space: pre-wrap; overflow-wrap: anywhere; }
.msg small { display: block; color: var(--dim); font-size: 12px; margin-bottom: 2px; }
.msg.admin { align-self: flex-end; background: #0E1E26; border-color: rgba(59,227,255,.35); }
.msg.system { align-self: center; background: transparent; border-style: dashed; color: var(--dim); font-size: 13px; }
.answer { display: grid; gap: 10px; border-top: 1px solid var(--line); padding-top: 14px; }
.row { display: grid; grid-template-columns: 1fr 1fr; gap: 10px; }
@media (max-width: 520px) { .row { grid-template-columns: 1fr; } .stats { grid-template-columns: repeat(2, minmax(0,1fr)); } }
.chips { display: flex; flex-wrap: wrap; gap: 6px; }
.chips button { padding: 6px 10px; font-size: 12px; background: var(--panel2); border: 1px solid var(--line); color: var(--text); }
.note { color: var(--dim); font-size: 13px; }
.flash { padding: 10px 12px; border-radius: 8px; background: rgba(46,229,157,.12); color: var(--ok); margin-bottom: 12px; }
.err { padding: 10px 12px; border-radius: 8px; background: rgba(255,77,109,.12); color: #FF8A9C; }
.login { max-width: 380px; margin: 10vh auto; padding: 26px; display: grid; gap: 12px; }
.empty { padding: 30px; text-align: center; color: var(--dim); }
</style>
</head>
<body>
<?php if (!$me): ?>
  <form class="card login" method="post" autocomplete="off">
    <div class="brand">BrevoMobile <b>Mobile RP</b></div>
    <div class="note">Admin panel · player reports<br>Log in with your game account. Only admins can open it.</div>
    <?php if ($error): ?><div class="err"><?= h($error) ?></div><?php endif; ?>
    <input type="hidden" name="do" value="login"><input type="hidden" name="csrf" value="<?= h(csrf()) ?>">
    <label for="n" class="note">E-mail or character name (Name_Surname)</label><input id="n" name="name" required>
    <label for="p" class="note">Password</label><input id="p" name="password" type="password" required>
    <button type="submit">Log in</button>
  </form>
<?php else: ?>
  <div class="top"><div class="brand">BrevoMobile <b>Mobile RP</b> · Reports</div><div class="me"><?= h($me) ?> · <a href="?logout=1">Log out</a></div></div>
  <div class="wrap<?= $view ? ' has-view' : '' ?>">
    <div class="list-col">
      <div class="stats">
        <?php foreach ($STATUS as $k => $t): ?>
          <a class="stat<?= ($filter === $k) ? ' on' : '' ?>" href="?f=<?= h($k) ?>"><b><?= $counts[$k] ?></b><span><?= h($t) ?></span></a>
        <?php endforeach; ?>
      </div>
      <div class="filters">
        <?php foreach (['open' => 'Open', 'pending' => 'Pending', 'review' => 'In review', 'accepted' => 'Accepted', 'rejected' => 'Rejected', 'all' => 'All'] as $k => $t): ?>
          <a class="<?= $filter === $k ? 'on' : '' ?>" href="?f=<?= h($k) ?>&q=<?= urlencode($q) ?>"><?= h($t) ?></a>
        <?php endforeach; ?>
      </div>
      <form class="search" method="get"><input type="hidden" name="f" value="<?= h($filter) ?>"><input name="q" value="<?= h($q) ?>" placeholder="Search name or #id" aria-label="Search"><button class="btn ghost" type="submit">Search</button></form>
      <div class="items">
        <?php if (!$list): ?><div class="card empty">No reports here.</div><?php endif; ?>
        <?php foreach ($list as $r): ?>
          <a class="item<?= ($view && (int)$view['id'] === (int)$r['id']) ? ' sel' : '' ?>" href="?f=<?= h($filter) ?>&q=<?= urlencode($q) ?>&id=<?= (int)$r['id'] ?>">
            <div class="r1"><?php if ((int)$r['admin_unread'] === 1): ?><span class="dot" title="New"></span><?php endif; ?>
              <span class="id">#<?= (int)$r['id'] ?></span><span class="who"><?= h($r['violator_name']) ?></span>
              <span class="pill p-<?= h($r['status']) ?>"><?= h($STATUS[$r['status']]) ?></span></div>
            <div class="r2"><?= h($r['rule_violated']) ?> · by <?= h($r['reporter_name']) ?> · <?= h(ago($r['updated_at'])) ?></div>
          </a>
        <?php endforeach; ?>
      </div>
    </div>

    <div>
      <?php if (!$view): ?>
        <div class="card empty">Pick a report on the left. New reports and new player messages have a red dot.</div>
      <?php else: $v = $view; ?>
        <div class="card view">
          <?php if (isset($_GET['saved'])): ?><div class="flash">Saved. The player sees your answer in the launcher.</div><?php endif; ?>
          <a class="note" href="?f=<?= h($filter) ?>&q=<?= urlencode($q) ?>">‹ All reports</a>
          <h1>#<?= (int)$v['id'] ?> · <?= h($v['violator_name']) ?></h1>
          <span class="pill p-<?= h($v['status']) ?>"><?= h($STATUS[$v['status']]) ?></span>
          <?php if ($v['verdict'] !== ''): ?> <span class="note">· <?= h($v['verdict']) ?></span><?php endif; ?>
          <div class="grid">
            <div class="kv"><span>Reported by</span><b><?= h($v['reporter_name']) ?></b><div class="note"><?= h($v['email']) ?></div></div>
            <div class="kv"><span>Violator</span><b><?= h($v['violator_name']) ?></b><div class="note"><?= (int)$v['violator_history'] ?> accepted report(s)</div></div>
            <div class="kv"><span>Rule violated</span><b><?= h($v['rule_violated']) ?></b></div>
            <div class="kv"><span>Server · sent</span><b><?= h($v['server_name'] ?: '—') ?></b><div class="note"><?= h($v['created_at']) ?></div></div>
          </div>
          <div class="desc"><?= h($v['description']) ?></div>
          <div class="evi">
            <a class="btn ghost" href="<?= h($v['evidence_url']) ?>" target="_blank" rel="noopener noreferrer nofollow">Open screenshot / video ›</a>
            <span class="note"><?= h($v['evidence_url']) ?></span>
            <?php if (preg_match('#^https://\S+\.(png|jpe?g|gif|webp)(\?\S*)?$#i', $v['evidence_url'])): ?>
              <img src="<?= h($v['evidence_url']) ?>" alt="Evidence screenshot" loading="lazy" referrerpolicy="no-referrer">
            <?php endif; ?>
          </div>
          <?php if ($v['status'] === 'pending'): ?>
            <form method="post"><input type="hidden" name="do" value="take"><input type="hidden" name="csrf" value="<?= h(csrf()) ?>"><input type="hidden" name="id" value="<?= (int)$v['id'] ?>">
              <button type="submit">Take this report</button> <span class="note">Marks it "In review" and tells the player.</span></form>
          <?php endif; ?>
          <div class="thread">
            <?php foreach ($messages as $m): ?>
              <div class="msg <?= h($m['author']) ?>"><small><?= h($m['author'] === 'admin' ? 'Admin ' . $m['author_name'] : ($m['author'] === 'player' ? $m['author_name'] : 'System')) ?> · <?= h(ago($m['created_at'])) ?></small><?= h($m['message']) ?></div>
            <?php endforeach; ?>
          </div>
          <form class="answer" method="post">
            <input type="hidden" name="do" value="answer"><input type="hidden" name="csrf" value="<?= h(csrf()) ?>"><input type="hidden" name="id" value="<?= (int)$v['id'] ?>">
            <label class="note" for="msg">Answer to the player</label>
            <textarea id="msg" name="message" rows="4" maxlength="1500" placeholder="Thanks for the report. We checked the video and..."></textarea>
            <div class="row">
              <div><label class="note" for="st">Status</label>
                <select id="st" name="status"><?php foreach ($STATUS as $k => $t): ?><option value="<?= h($k) ?>"<?= $v['status'] === $k ? ' selected' : '' ?>><?= h($t) ?></option><?php endforeach; ?></select></div>
              <div><label class="note" for="vd">Result shown to the player</label><input id="vd" name="verdict" maxlength="120" value="<?= h($v['verdict']) ?>" placeholder="e.g. Jail 30 min"></div>
            </div>
            <div class="chips"><?php foreach ($verdicts as $vv): ?><button type="button" data-v="<?= h($vv) ?>"><?= h($vv) ?></button><?php endforeach; ?></div>
            <div><button type="submit">Send answer</button></div>
          </form>
        </div>
      <?php endif; ?>
    </div>
  </div>
  <script>
    document.querySelectorAll('.chips button').forEach(function (b) {
      b.addEventListener('click', function () {
        var v = b.getAttribute('data-v');
        document.getElementById('vd').value = v;
        document.getElementById('st').value = /proof|No rule/.test(v) ? 'rejected' : 'accepted';
      });
    });
  </script>
<?php endif; ?>
</body>
</html>
