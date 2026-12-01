<?php
declare(strict_types=1);
header('Content-Type: application/json; charset=utf-8');
header('Cache-Control: no-store');

$cfg = require __DIR__ . '/config.php';
require __DIR__ . '/schema.php';

function out(bool $ok, $payload = null, int $code = 200): void {
    http_response_code($code);
    echo json_encode($ok ? ['ok' => true, 'data' => $payload] : ['ok' => false, 'error' => $payload], JSON_UNESCAPED_UNICODE);
    exit;
}

// Opening this file in a browser (GET) is a setup check: it connects to the database, creates the
// tables and answers {"ok":true,...}. The app always uses POST.
$isCheck = ($_SERVER['REQUEST_METHOD'] ?? '') === 'GET';
if (!$isCheck && ($_SERVER['REQUEST_METHOD'] ?? '') !== 'POST') out(false, 'POST only', 405);
$in = [];
if (!$isCheck) {
    $raw = file_get_contents('php://input');
    if ($raw === false || strlen($raw) > 16384) out(false, 'Bad request', 400);
    $in = json_decode($raw, true);
    if (!is_array($in)) out(false, 'Bad request', 400);
}
$action = (string)($in['action'] ?? '');

try {
    $db = new PDO(
        "mysql:host={$cfg['db_host']};port={$cfg['db_port']};dbname={$cfg['db_name']};charset=utf8mb4",
        $cfg['db_user'], $cfg['db_pass'],
        [PDO::ATTR_ERRMODE => PDO::ERRMODE_EXCEPTION, PDO::ATTR_DEFAULT_FETCH_MODE => PDO::FETCH_ASSOC,
         PDO::ATTR_EMULATE_PREPARES => false, PDO::ATTR_TIMEOUT => 8]
    );
    if (!empty($cfg['auto_schema'])) {
        foreach (array_filter(array_map('trim', explode(';', file_get_contents(__DIR__ . '/schema.sql')))) as $sql) {
            $db->exec($sql);
        }
        ensureColumns($db);
    }
} catch (Throwable $e) {
    error_log('brevomobile-api db: ' . $e->getMessage());
    out(false, $isCheck ? 'Database unavailable - check db_host, db_port, db_user, db_pass and db_name in config.php'
                        . (extension_loaded('pdo_mysql') ? '' : ' (PHP extension pdo_mysql is missing on this hosting)')
                        : 'Database unavailable', 503);
}
if ($isCheck) out(true, ['status' => 'BrevoMobile RP API is working', 'php' => PHP_VERSION, 'database' => 'connected']);

$ip = substr($_SERVER['REMOTE_ADDR'] ?? '0', 0, 45);

function tooManyAttempts(PDO $db, string $ip, int $max): bool {
    $db->prepare('DELETE FROM launcher_login_attempts WHERE at_time < (NOW() - INTERVAL 1 DAY)')->execute();
    $s = $db->prepare('SELECT COUNT(*) c FROM launcher_login_attempts WHERE ip = ? AND at_time > (NOW() - INTERVAL 10 MINUTE)');
    $s->execute([$ip]);
    return (int)$s->fetch()['c'] >= $max;
}
function noteAttempt(PDO $db, string $ip): void {
    $db->prepare('INSERT INTO launcher_login_attempts (ip, at_time) VALUES (?, NOW())')->execute([$ip]);
}
function newSession(PDO $db, int $accountId, int $days): string {
    $token = bin2hex(random_bytes(32));
    $db->prepare('INSERT INTO launcher_sessions (token_hash, account_id, expires_at) VALUES (?, ?, NOW() + INTERVAL ' . $days . ' DAY)')
       ->execute([hash('sha256', $token), $accountId]);
    return $token;
}
function authAccount(PDO $db, array $in): array {
    $t = (string)($in['token'] ?? '');
    if (!preg_match('/^[a-f0-9]{64}$/', $t)) out(false, 'Session expired, please log in again', 401);
    $s = $db->prepare('SELECT a.id, a.email, a.password_hash FROM launcher_sessions s JOIN launcher_accounts a ON a.id = s.account_id WHERE s.token_hash = ? AND s.expires_at > NOW()');
    $s->execute([hash('sha256', $t)]);
    $row = $s->fetch();
    if (!$row) out(false, 'Session expired, please log in again', 401);
    return $row;
}
function validEmail(string $e): bool { return strlen($e) <= 120 && filter_var($e, FILTER_VALIDATE_EMAIL) !== false; }
function validName(string $n): bool {
    return strlen($n) >= 5 && strlen($n) <= 24 && preg_match('/^[A-Z][a-z]{1,15}_[A-Z][a-z]{1,15}$/', $n) === 1;
}
function listCharacters(PDO $db, int $accountId): array {
    $s = $db->prepare('SELECT slot, name, gender, age, region, char_key FROM launcher_characters WHERE account_id = ? ORDER BY slot');
    $s->execute([$accountId]);
    return array_map(fn($r) => ['slot' => (int)$r['slot'], 'name' => $r['name'], 'gender' => (int)$r['gender'],
        'age' => (int)$r['age'], 'region' => (int)$r['region'], 'key' => $r['char_key']], $s->fetchAll());
}

// ---------------------------------------------------------------- reports
const REPORT_STATUS = ['pending' => 'Pending', 'review' => 'In review', 'accepted' => 'Accepted', 'rejected' => 'Rejected'];
function cleanText(string $t, int $max): string {
    $t = trim(preg_replace('/[\x00-\x08\x0B\x0C\x0E-\x1F\x7F]/u', '', $t) ?? '');
    return mb_substr($t, 0, $max);
}
function validEvidence(string $u): bool {
    if (strlen($u) > 300 || !preg_match('#^https?://[^\s<>"]+$#i', $u)) return false;
    $h = parse_url($u, PHP_URL_HOST);
    return is_string($h) && strpos($h, '.') !== false;
}
function reportRow(array $r, bool $full = false): array {
    $o = ['id' => (int)$r['id'], 'reporter' => $r['reporter_name'], 'violator' => $r['violator_name'],
          'rule' => $r['rule_violated'], 'status' => $r['status'], 'status_text' => REPORT_STATUS[$r['status']] ?? $r['status'],
          'verdict' => $r['verdict'], 'handled_by' => $r['handled_by'], 'unread' => (int)$r['player_unread'] === 1,
          'server' => $r['server_name'], 'created' => $r['created_at'], 'updated' => $r['updated_at']];
    if ($full) { $o['description'] = $r['description']; $o['evidence'] = $r['evidence_url']; }
    return $o;
}
function reportMessages(PDO $db, int $id): array {
    $s = $db->prepare('SELECT author, author_name, message, created_at FROM launcher_report_messages WHERE report_id = ? ORDER BY id');
    $s->execute([$id]);
    return array_map(fn($m) => ['author' => $m['author'], 'name' => $m['author_name'], 'text' => $m['message'], 'at' => $m['created_at']], $s->fetchAll());
}
function ownReport(PDO $db, int $accountId, int $id): array {
    $s = $db->prepare('SELECT * FROM launcher_reports WHERE id = ? AND account_id = ?');
    $s->execute([$id, $accountId]);
    $r = $s->fetch();
    if (!$r) out(false, 'Report not found', 404);
    return $r;
}

try {
    switch ($action) {
        case 'register': {
            if (tooManyAttempts($db, $ip, (int)$cfg['max_attempts'])) out(false, 'Too many attempts, try again in a few minutes', 429);
            $email = strtolower(trim((string)($in['email'] ?? '')));
            $pass = (string)($in['password'] ?? '');
            if (!validEmail($email)) out(false, 'Enter a valid e-mail address', 400);
            if (strlen($pass) < 6 || strlen($pass) > 64) out(false, 'Password must be 6-64 characters', 400);
            noteAttempt($db, $ip);
            try {
                $db->prepare('INSERT INTO launcher_accounts (email, password_hash) VALUES (?, ?)')->execute([$email, password_hash($pass, PASSWORD_DEFAULT)]);
            } catch (PDOException $e) {
                if ($e->getCode() === '23000') out(false, 'An account with this e-mail already exists', 409);
                throw $e;
            }
            $id = (int)$db->lastInsertId();
            out(true, ['token' => newSession($db, $id, (int)$cfg['token_days']), 'characters' => []]);
        }
        case 'login': {
            if (tooManyAttempts($db, $ip, (int)$cfg['max_attempts'])) out(false, 'Too many attempts, try again in a few minutes', 429);
            $email = strtolower(trim((string)($in['email'] ?? '')));
            $pass = (string)($in['password'] ?? '');
            $s = $db->prepare('SELECT id, password_hash FROM launcher_accounts WHERE email = ?');
            $s->execute([$email]);
            $row = $s->fetch();
            if (!$row || !password_verify($pass, $row['password_hash'])) {
                noteAttempt($db, $ip);
                out(false, 'Wrong e-mail or password', 401);
            }
            out(true, ['token' => newSession($db, (int)$row['id'], (int)$cfg['token_days']), 'characters' => listCharacters($db, (int)$row['id'])]);
        }
        case 'logout': {
            $t = (string)($in['token'] ?? '');
            if (preg_match('/^[a-f0-9]{64}$/', $t)) $db->prepare('DELETE FROM launcher_sessions WHERE token_hash = ?')->execute([hash('sha256', $t)]);
            out(true, []);
        }
        case 'characters': {
            $acc = authAccount($db, $in);
            out(true, ['characters' => listCharacters($db, (int)$acc['id'])]);
        }
        case 'create_character': {
            $acc = authAccount($db, $in);
            $slot = (int)($in['slot'] ?? -1);
            $name = trim((string)($in['name'] ?? ''));
            if ($slot < 0 || $slot > 2) out(false, 'Invalid slot', 400);
            if (!validName($name)) out(false, 'Use the format Name_Surname (latin letters, both capitalised)', 400);
            $gender = (int)($in['gender'] ?? 1);
            $age = (int)($in['age'] ?? 20);
            $region = (int)($in['region'] ?? 1);
            if ($gender < 1 || $gender > 2) out(false, 'Choose male or female', 400);
            if ($age < 15 || $age > 90) out(false, 'Age must be 15-90', 400);
            if ($region < 1 || $region > 10) out(false, 'Choose a region', 400);
            $alphabet = 'ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789';
            $key = '';
            for ($i = 0; $i < 24; $i++) $key .= $alphabet[random_int(0, strlen($alphabet) - 1)];
            try {
                $db->prepare('INSERT INTO launcher_characters (account_id, slot, name, gender, age, region, char_key, sex, nationality, skin) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, 0)')
                   ->execute([$acc['id'], $slot, $name, $gender, $age, $region, $key, $gender, $region <= 8 ? $region : 1]);
            } catch (PDOException $e) {
                if ($e->getCode() === '23000') {
                    $m = $e->getMessage();
                    out(false, strpos($m, 'uq_account_slot') !== false ? 'This slot is already used' : 'This name is already taken', 409);
                }
                throw $e;
            }
            out(true, ['characters' => listCharacters($db, (int)$acc['id'])]);
        }
        case 'delete_character': {
            $acc = authAccount($db, $in);
            $slot = (int)($in['slot'] ?? -1);
            if ($slot < 0 || $slot > 2) out(false, 'Invalid slot', 400);
            $db->prepare('DELETE FROM launcher_characters WHERE account_id = ? AND slot = ?')->execute([$acc['id'], $slot]);
            out(true, ['characters' => listCharacters($db, (int)$acc['id'])]);
        }
        case 'join_ticket': {
            // one-time ticket the game client hands to the game server (verified there against this database)
            $acc = authAccount($db, $in);
            $slot = (int)($in['slot'] ?? -1);
            if ($slot < 0 || $slot > 2) out(false, 'Invalid slot', 400);
            $s = $db->prepare('SELECT id, name FROM launcher_characters WHERE account_id = ? AND slot = ?');
            $s->execute([$acc['id'], $slot]);
            $ch = $s->fetch();
            if (!$ch) out(false, 'Character not found', 404);
            $db->exec('DELETE FROM launcher_tickets WHERE expires_at < (NOW() - INTERVAL 1 DAY)');
            $alphabet = 'ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789';
            $ticket = '';
            for ($i = 0; $i < 12; $i++) $ticket .= $alphabet[random_int(0, strlen($alphabet) - 1)];
            $db->prepare('INSERT INTO launcher_tickets (ticket_hash, character_id, expires_at) VALUES (?, ?, NOW() + INTERVAL 15 MINUTE)')
               ->execute([hash('sha256', $ticket), $ch['id']]);
            out(true, ['ticket' => $ticket, 'name' => $ch['name']]);
        }
        case 'change_password': {
            $acc = authAccount($db, $in);
            $old = (string)($in['old'] ?? ''); $new = (string)($in['new'] ?? '');
            if (!password_verify($old, $acc['password_hash'])) out(false, 'Current password is wrong', 403);
            if (strlen($new) < 6 || strlen($new) > 64) out(false, 'New password must be 6-64 characters', 400);
            $db->prepare('UPDATE launcher_accounts SET password_hash = ? WHERE id = ?')->execute([password_hash($new, PASSWORD_DEFAULT), $acc['id']]);
            out(true, []);
        }
        case 'delete_account': {
            $acc = authAccount($db, $in);
            if (!password_verify((string)($in['password'] ?? ''), $acc['password_hash'])) out(false, 'Wrong password', 403);
            $db->prepare('DELETE FROM launcher_accounts WHERE id = ?')->execute([$acc['id']]);  // sessions + characters cascade
            out(true, []);
        }
        case 'report_create': {
            $acc = authAccount($db, $in);
            $reporter = trim((string)($in['reporter'] ?? ''));
            $violator = trim((string)($in['violator'] ?? ''));
            $rule = cleanText((string)($in['rule'] ?? ''), 60);
            $desc = cleanText((string)($in['description'] ?? ''), 1500);
            $url = trim((string)($in['evidence'] ?? ''));
            $server = cleanText((string)($in['server'] ?? ''), 40);
            if (!validName($reporter)) out(false, 'Your name must be your character name, like Arjun_Rathore', 400);
            if (!validName($violator)) out(false, 'Violator name must look like Name_Surname', 400);
            if (strcasecmp($reporter, $violator) === 0) out(false, 'You cannot report yourself', 400);
            if ($rule === '') out(false, 'Choose the rule that was broken', 400);
            if (mb_strlen($desc) < 30) out(false, 'Describe what happened in at least 30 characters', 400);
            if (!validEvidence($url)) out(false, 'Add a screenshot or video link that starts with https://', 400);
            $s = $db->prepare('SELECT COUNT(*) c FROM launcher_reports WHERE account_id = ? AND created_at > (NOW() - INTERVAL 1 DAY)');
            $s->execute([$acc['id']]);
            if ((int)$s->fetch()['c'] >= (int)($cfg['reports_per_day'] ?? 5)) out(false, 'You sent the maximum number of reports for today', 429);
            $s = $db->prepare("SELECT COUNT(*) c FROM launcher_reports WHERE account_id = ? AND status IN ('pending','review')");
            $s->execute([$acc['id']]);
            if ((int)$s->fetch()['c'] >= (int)($cfg['open_reports'] ?? 3)) out(false, 'Wait until admins answer your open reports', 429);
            $db->prepare('INSERT INTO launcher_reports (account_id, reporter_name, violator_name, rule_violated, description, evidence_url, server_name) VALUES (?, ?, ?, ?, ?, ?, ?)')
               ->execute([$acc['id'], $reporter, $violator, $rule, $desc, $url, $server]);
            $id = (int)$db->lastInsertId();
            $db->prepare("INSERT INTO launcher_report_messages (report_id, author, author_name, message) VALUES (?, 'system', 'BrevoMobile RP', ?)")
               ->execute([$id, 'Report received. An admin will review it soon.']);
            $s = $db->prepare('SELECT * FROM launcher_reports WHERE id = ?');
            $s->execute([$id]);
            out(true, ['report' => reportRow($s->fetch(), true), 'messages' => reportMessages($db, $id)]);
        }
        case 'reports_mine': {
            $acc = authAccount($db, $in);
            $s = $db->prepare('SELECT * FROM launcher_reports WHERE account_id = ? ORDER BY updated_at DESC LIMIT 30');
            $s->execute([$acc['id']]);
            $rows = array_map(fn($r) => reportRow($r), $s->fetchAll());
            out(true, ['reports' => $rows, 'unread' => count(array_filter($rows, fn($r) => $r['unread']))]);
        }
        case 'report_get': {
            $acc = authAccount($db, $in);
            $r = ownReport($db, (int)$acc['id'], (int)($in['id'] ?? 0));
            $db->prepare('UPDATE launcher_reports SET player_unread = 0, updated_at = updated_at WHERE id = ?')->execute([$r['id']]);
            $r['player_unread'] = 0;
            out(true, ['report' => reportRow($r, true), 'messages' => reportMessages($db, (int)$r['id'])]);
        }
        case 'report_reply': {
            $acc = authAccount($db, $in);
            $r = ownReport($db, (int)$acc['id'], (int)($in['id'] ?? 0));
            if (in_array($r['status'], ['accepted', 'rejected'], true)) out(false, 'This report is closed', 409);
            $msg = cleanText((string)($in['message'] ?? ''), 800);
            if (mb_strlen($msg) < 2) out(false, 'Write a message first', 400);
            $s = $db->prepare("SELECT COUNT(*) c FROM launcher_report_messages WHERE report_id = ? AND author = 'player' AND created_at > (NOW() - INTERVAL 1 HOUR)");
            $s->execute([$r['id']]);
            if ((int)$s->fetch()['c'] >= 10) out(false, 'Too many messages, wait a little', 429);
            $db->prepare("INSERT INTO launcher_report_messages (report_id, author, author_name, message) VALUES (?, 'player', ?, ?)")
               ->execute([$r['id'], $r['reporter_name'], $msg]);
            $db->prepare('UPDATE launcher_reports SET admin_unread = 1 WHERE id = ?')->execute([$r['id']]);
            out(true, ['report' => reportRow($r, true), 'messages' => reportMessages($db, (int)$r['id'])]);
        }
        default:
            out(false, 'Unknown action', 400);
    }
} catch (Throwable $e) {
    error_log('brevomobile-api: ' . $e->getMessage());
    out(false, 'Server error, try again later', 500);
}
