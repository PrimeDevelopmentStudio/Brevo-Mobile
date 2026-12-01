BREVOMOBILE RP - launcher
=========================

WHAT IS IN THE LAUNCHER
- Animated night-city background drawn in code (util/BrevoMobileBackgroundView.java), on every launcher screen.
- Original theme music (res/raw/brevomobile_theme.ogg, util/LauncherMusic.java). Plays in the launcher, fades
  out when the game starts. Speaker button on splash, login and home; the choice is remembered.
- Motion on every screen (util/BrevoMobileFx.java): blocks slide in one after another, buttons shrink + vibrate
  when pressed, logo pops and floats, PLAY button breathes, screens slide left/right, dialogs pop in,
  server list and character slots rise in one by one, wrong input shakes the form.
- Sign up / Log in (activity/AuthActivity.java): sliding tabs, icons in every field, live e-mail check,
  password strength meter (Too short -> Very strong), "passwords match" check, show/hide password,
  Remember me, Forgot password (opens a support e-mail), loading spinner, success state.
- Create character (util/CreateCharacterDialog.java): live Citizen ID card (name, photo that flips
  with the gender, age + birth year, origin, ID number, barcode), random name button, origin chips,
  server rules agreement with a rules popup.
- Home (util/BrevoMobileHome.java): live server card (players online + ping from the real server, refreshed
  every 15 s), Discord / Rules / Support buttons, rotating tips, account chip, music button.
- Splash: logo animation + rotating tips.
- Server list (activity/ServerSelectActivity.java): both configured Brevo servers are always listed;
  live players + ping refresh every 15 s. Configure SERVER2_HOST / SERVER2_PORT and
  SERVER2_COMING_SOON in Settings.java.
  BREVOMOBILE 03 is listed as "Coming soon"; tapping it opens the notify / play-on-an-open-server popup.
- Player reports (activity/ReportsActivity.java): red REPORTS button on the server list, with a counter
  when an admin answered. Form: your name, violator name, rule violated, description, screenshot/video
  link. Players see Sent -> In review -> Accepted/Rejected, the admin's result and can chat with admins.
  Limits: 5 reports a day, 3 open at the same time (config.php).
- Official rulebook (activity/RulesActivity.java, data in app/src/main/assets/brevomobile_rules.json): RULES button
  next to REPORTS. Left: Important notice, chapters 01-16, RP terms (17), Final declaration. Right: rule
  cards with examples and a coloured punishment ladder (warning, mute, jail, ban, permanent, org/staff),
  "Report" on every rule (opens the report form with that rule chosen), search across all rules and terms,
  terms link to their rule (e.g. DM -> 4.3). The Rules buttons on home and in Create character open it too.
  To change a rule later, edit brevomobile_rules.json (same structure) and rebuild.

IN-GAME SPAWN SELECTION
- First spawn of every session: the player is frozen in a private world and a simple full-screen map
  opens (game/ui/spawn/BrevoMobileSpawnSelect.java + BrevoMobileSpawnMapView.java): flat map on the left, 6 options
  on the right, SPAWN button, auto spawn after 45 s.
- Options (ids): 1 Exit point, 2 Bus stand, 3 House, 4 Apartment, 5 Faction, 6 Family.
  An option the player cannot use is greyed out with the reason (no house, not in a family, ...).
  * Exit point = where the player left the game. Saved on disconnect only when the player is outside
    (interior 0, world 0) into the MySQL table brevomobile_exitpos (created automatically).
  * Bus stand = the "Bus station" from /gps (BrevoMobileBusStand at the end of brevomobile.pwn - change it there).
  * House / Apartment / Faction / Family use the same spawn code as the spawn setting in the menu.
- Server side is at the end of gamemode/gamemodes/brevomobile.pwn (CMD:brevomobilespawn) + one line in
  OnPlayerDisconnect (BrevoMobile_SaveExitPoint).
- Messages used: server -> client "~em~spawn|seconds|name|exit|bus|house|apartment|faction|family"
  (each option "1,x,y" / "1" / "0"), "~em~spawnok", "~em~spawnerr|text";
  client -> server "/brevomobilespawn <id>". Recompile the gamemode (.amx) after updating.

NAMES
- App: BrevoMobile. Package / applicationId remains com.razxmobile.game to retain the configured Firebase client.
- Game folder on the phone remains /BrevoMobile/ for native-client compatibility.
- Debug APKs use Android's local debug key. For a release, provide BREVO_STORE_FILE, BREVO_STORE_PASSWORD,
  BREVO_KEY_ALIAS and BREVO_KEY_PASSWORD as private Gradle properties; never keep signing credentials in source.
- Gamemode: gamemode/gamemodes/brevomobile.pwn, includes brevomobile_menu.inc / brevomobile_auth.inc, settings in
  scriptfiles/brevomobile_db.ini. Server API folder: server/brevomobile-api.

GAME SERVER
- Brevo Mobile = 178.130.53.99:1477 (Settings.java DEFAULT_SERVER_HOST / DEFAULT_SERVER_PORT and native fallback).
- Brevo 02 = 188.127.241.74:2924 (Settings.java SERVER2_HOST / SERVER2_PORT).
  The launcher writes it into SAMP/settings.ini when the player picks the server, and after the cache zip is unpacked.
- After renaming the gamemode, compile and deploy brevomobile.amx to both servers; both must run the matching
  gamemode for the renamed in-game commands to work. The old Android applicationId remains unchanged.
- Existing installations move /RazxMobile/ to /BrevoMobile/ on first launch. Rename the old server config file to
  scriptfiles/brevomobile_db.ini, or leave it in place for the gamemode's legacy-config fallback.
- If the old gamemode created razx_exitpos, run sql/3_brevomobile_rename.sql once on its database before deployment.

FILL IN BEFORE YOU PUBLISH (app/src/main/java/com/razxmobile/Settings.java)
- SUPPORT_EMAIL, URL_DS (Discord), privacyLink (Play Store needs a privacy-policy page)
- GAME_URL / GAME_URL_2 (cache hosting), DEFAULT_SERVER_NAME / REGION / HOST / PORT
- Server rules text and tips: app/src/main/res/values/brevomobile_theme.xml (brevomobile_rules, brevomobile_tips)

ADMIN PANEL FOR REPORTS (server/brevomobile-api/admin.php)
- Upload the whole server/brevomobile-api folder to your web hosting (PHP 7.4+ with MySQL).
- In config.php set your database and change the admin list:  'admins' => ['YourName' => 'strong-password']
  (the default CHANGE-ME password is refused on purpose). Add one line per admin.
- Open https://YOUR-SITE/brevomobile-api/admin.php, log in, pick a report, answer, set the status and the result.
- In the app set Settings.API_BASE_URL = "https://YOUR-SITE/brevomobile-api/index.php". Without it the Reports
  screen shows "Reports are offline" (accounts also stay on the phone only).

FIREBASE
- The applicationId remains com.razxmobile.game so the existing google-services.json client continues to match.
  Replace that file with your own Firebase project's config before publishing.

KEPT ON PURPOSE (players never see these)
- Commands /endlessauth, /endlesskey, /endlessmenu, /endlessact: the client and your running server
  talk with these exact names. Rename them only in the client AND the gamemode at the same time.
- Texture names "brilliantother:..." inside the game files and the old CDN folder name in links.
- "by bkuzn x yuki" credit notes of the original source authors.

GAME CACHE AS ONE ZIP (launcher/network/ZipCacheInstaller.java)
- Settings.CACHE_ZIP_URL = https://github.com/anjukumari6581-boop/improving/releases/download/V.4/Brilliant.zip.
- On PLAY the launcher downloads the zip (progress, MB/s, time left; continues where it stopped if the
  internet drops), checks it, unpacks it into /BrevoMobile/, deletes the zip and writes cache_version.txt.
  Next start: same version -> the game opens at once, no download.
- A wrapper folder inside the zip ("Brilliant/") is removed automatically. Old crash/log files in the zip are
  skipped. SAMP/settings.ini, gta_sa.set, SAMPtelem.set, Adjustable.cfg are kept if the player already has them.
- Errors (no internet, not enough space, broken file) show on the loading screen: tap anywhere to try again.
- Settings > Files > "Check / reinstall game files" asks first, then downloads the full zip again.
- NEW CACHE: upload the new zip as a new release (e.g. V.2), put its link in CACHE_ZIP_URL and raise
  CACHE_ZIP_VERSION by 1, rebuild the APK. Every player downloads the new zip once.
- Optional, no new APK needed for cache updates: put server/cache.json in a public GitHub repo and set
  CACHE_INFO_URL to its "Raw" link. Then for a new cache only edit version + url in cache.json.
- Empty CACHE_ZIP_URL and CACHE_INFO_URL = the old file-by-file download (GAME_URL / GAME_URL_2).
- The zip has the files inside "Brilliant/" and its own
  SAMP/settings.ini from another server (other IP, debug on, test name). After unpacking, the launcher puts
  178.130.53.99:1477 in, clears the name and turns the debug overlay off. Old logs in the zip are skipped.

GAMEMODE brp.pwn (brpgm) - what was added for this client
- Spawn selection (end of brp.pwn: BrevoMobile_ShowSpawnSelect + CMD:brevomobilespawn). Exit point uses the existing
  em_lastpos table that EM_Spawn_SavePos fills when a player leaves.
- /endlesskey is accepted (also before login) - it caused "SERVER: Unknown command." on every connect.
- MENU button + action pop-up: pawno/include/brevomobile_menu.inc (#include at the end of brp.pwn).
- Recompile brp.pwn to brp.amx after every change (the old brp.amx in the zip does not have these).

IN-GAME LOADING SCREEN
- res/layout/game_load_screen.xml: dark BrevoMobile screen with the animated city, logo and "Loading BrevoMobile RP...".
  The old Brilliant picture (cars + Russian text) was removed from the app.

BREVOMOBILE-API CHECK
- Open https://your-site.com/brevomobile-api/index.php in a browser -> {"ok":true,...} means it works.
- Then put that link in Settings.java: API_BASE_URL = "https://your-site.com/brevomobile-api/index.php" and build the APK.
- config.php uses the same database as the gamemode (gs3830). db_host 127.0.0.1 only works when the website
  runs on the same machine as MySQL; otherwise use the MySQL address from the Maze-Host panel.

NO WEBSITE MODE (current setup, Settings.API_BASE_URL = "")
- Login: the launcher makes a secret key for every character (kept on the phone). The game sends it with
  /endlesskey; brp.pwn (pawno/include/brevomobile_reports.inc) saves it on the first join (table brevomobile_charkeys)
  and checks it on every next join. No password, no website.
  New phone / app reinstalled: an admin (level 3+) types /resetkey Name_Surname, then the player joins again.
- Player reports: in the game with /complaint (also MENU > Other > complaint). Admins see "Answer" under the
  report (Accept / Reject / In review / Reply); players only see the answer. Table brevomobile_reports.
  The launcher REPORTS screen tells players to use /complaint.
- server/brevomobile-api is only needed if you later want the website (online accounts, reports in the launcher).

BREVOMOBILE HUD 2.0 (new in-game HUD, main menu, phone)
================================================
Design = the approved HTML preview. Everything is our own code (no copied UI).

In the game
- Top right: status bar (BREVOMOBILE 01, players online, clock, cash with +/- change, bank,
  wanted level) and the red R button.
- R button -> round quick menu: MENU, PHONE, STATS, ORG, FAMILY, ITEMS, GPS, REPORT.
- Main menu (one window with tabs): Profile, Statistics (7-day online chart, weapon skills),
  Organization (members; leaders get + / - rank, remove, invite), Family (members, bank
  put in / take out, house route, log, announcements, leader settings, leave), Inventory,
  GPS, Reports, Rules, Settings.
- Phone: Bank (give cash), Messages (/sms), Services (/call), My car, and shortcuts.
- Frame around the radar with HP / armour / food lanes and the weapon under it.
- JUMP button (diamond, right side, on foot). Can be turned off in Settings.
- Car: speed tape at the bottom (speed, mileage, fuel, car health). ENGINE, LIGHTS and
  LOCK badges can be tapped.
- Chat input has channels: LOCAL, OOC (/b), ACTION (/me), SCENE (/do), DICE (/try),
  SHOUT, WHISPER, RADIO (/fc), GOV, FAMILY (/fam). Text starting with "/" is sent as typed.
- Notification cards only for: PayDay, report answers, wanted level, money received.

Files
- app/src/main/java/com/razxmobile/game/ui/brevomobile/*  (BrevoMobileHud, BrevoMobileMenu, BrevoMobilePhone,
  BrevoMobileWheel, BrevoMobileSpeedTape, BrevoMobileChat, BrevoMobileData, BrevoMobileUi)
- ui/Hud.java, ui/Speedometer.java, ui/CustomKeyboard.java, layout/hud.xml,
  layout/layout_keyboard.xml, SAMP.java (menu data), NvEventQueueActivity.java (brevomobileUi)
- native: net/netrpc.cpp (~em~ui|), java/jniutil.* (BrevoMobileUi), game/pad.cpp + nv_event.cpp (jump)

Server side (brp.pwn + pawno/include/brevomobile_hud.inc) - MUST be updated together with the APK
- /brevomobileui stats  -> statistics + inventory (hidden dialog 31006)
- /brevomobileroute house|fam|off -> GPS route
- table brevomobile_online (created automatically) -> 7-day chart
- ~em~ui|on|... every minute (online), ~em~ui|tk|... cards (PayDay, report answer, /pay)
- Organization / family data uses the existing /emorg and /emfamily (dialogs 31001..31005).
- Job card for your own jobs: SendClientMessage(playerid, -1, "~em~ui|job|BUS DRIVER|Stop 3 of 8|40");
  hide it: "~em~ui|jobx". Open a menu tab from the server: "~em~ui|open|family".

BUILD THE APK ON GITHUB (no PC needed)
======================================
The file .github/workflows/build-apk.yml builds the APK on GitHub for free.
1. Make a PRIVATE repository on github.com (the source has the signing key brevomobile.jks
   and its password - never make it public).
2. Push this folder to the "main" branch (git from Termux or GitHub Desktop; the website
   upload accepts only 100 files at a time, this project has about 2300).
3. Open the repository -> Actions -> "Build BrevoMobile APK". It starts by itself after a push
   (or press "Run workflow"). It takes about 10-20 minutes.
4. Open the finished run -> Artifacts -> BrevoMobileRP-apk -> download -> unzip -> install.

BREVOMOBILE HUD 2.1
============
- MIC button (under the vitals, left side): tap = talk (green), tap again = stop. Players
  within 40 m hear you. Grey with a red line = voice is not connected yet.
  Server: plugins line must have sampvoice.so (see server.cfg.brevomobile.txt in the gamemode zip).
  Admins: /vmute [id] turns a player's microphone off / on.
- Chat button (right of the radar): hides / shows the chat.
- Weapon button (under the vitals): shows your weapon (FIST when empty); tap = next weapon,
  after the last weapon back to the fist (server command /brevomobileweap).
- JUMP: round button like the GTA buttons, left of the sprint button.
- Bank in the top bar is live (server sends it every time it changes).
- Old Endless toasts (family bank, ads...) now appear as BrevoMobile cards.
- /az: new BrevoMobile Admin Zone (own virtual world 7171, in the sky): BREVOMOBILE ADMIN ZONE wall,
  ADMIN DUTY desk, live screens (open reports, players/admins online, clock), control room
  with a 6-screen video wall. /az again = back to where you were. Old zone: /oldaz

GRAPHICS (BrevoMobile menu -> Settings -> Graphics)
- Low / Medium / High / Ultra: sets GTA visual quality, draw distance, shadows, car
  reflections and resolution together (default High). Applied when the game loads.
- Cinematic filter: soft dark edges over the game (on by default).
- Native: game/Mobile/MobileSettings/MobileSettings.cpp (Hud.nativeGraphics).

BREVOMOBILE 2.2
- Phone: "Admin Team" app, only visible for admins (server checks it too): your level,
  login status, Admin login / Admin zone / Reports / Admin chat / All commands buttons,
  admins online (live, every 10 s), the 13 admin levels, commands of every level (taken from
  the gamemode) and the admin rules. Data: /brevomobileui admins (dialog 31007).
- Live: menu profile money every second, menu data every 12 s, phone bank live.
- Inventory: mask uses the real mask flag; the wrong "Satiety" item is gone.

BREVOMOBILE v2 (final)
- Loading screen: new sharp BrevoMobile vector logo (drawable/ic_brevomobile_logo.xml) + "BREVOMOBILE RP".
- Graphics presets now change only draw distance, shadows and car reflections, and only
  3 s after the player spawned (changing quality/resolution while loading could close the game).
- Server: login timeout 90 s (was 40 s) so slow phones are not kicked while loading.
- Phone "Leader" app (faction leaders only): announcement to all members (+ card), invite,
  members online + offline with rank +/- and remove (offline via /brevomobilelead offrank|offkick),
  rank names and rights, leader panel (/lpanel), /find, /leaders, RADIO channel.

=== v3 (11 Nov 2026) ===
- Faction names: State / Crime / Business groups (menu shows "Faction type").
  Changed: BrevoMobileData.java (S field 27 = faction type), BrevoMobileMenu.java.
- Server side only (no APK needed): /create (house / apartment / business, Low-Medium-High),
  /preview (all interiors), BrevoMobile own interiors for apartments + businesses, petrol pump props,
  business ALT pop-up fix, lift pop-up.

=== v4 (11 Nov 2026) ===
- Phone: new "Property" app (business control, product orders, sell to state,
  house / apartment upgrade). Data: dialog bridge 31009. Files: BrevoMobilePhone.java, BrevoMobileData.java.
- HUD: round ALT button above JUMP (sends /endlessact 1). File: BrevoMobileHud.java.

=== BETA (11 Nov 2026) - Part 1 ===
Server (brevomobile_faction.inc, brevomobile_wars.inc, brevomobile_auction.inc):
- Leader rights per rank (invite, kick, rank, warn, warehouse, offline, announce, vehicles),
  minimum rank per faction vehicle, warehouse open/close, rank rename. Saved in MySQL, live.
  Dialog version: /frights. Phone: Leader app. Organization menu shows your rights.
- Wars (India time): Family War 13:00 16:00 19:00 23:30, State vs Crime 20:30, Van War 22:30.
  /wars schedule, admin /war start 1-3 | stop, /warspot add|list|del.
- Auction: /auction or phone Auction app. Admin /auctionadd.
Client: BrevoMobilePhone (Leader rights, Auction app), BrevoMobileData (31008 M/P/V, 31009 U/L), BrevoMobileMenu (org rights).

=== BETA 3 (12 Nov 2026) ===
- Launcher: WelcomeActivity before the first game start: "First time / Regular player".
  First time: BrevoMobile guide Riya (drawn, lip sync from text-to-speech, blinking, hand gestures),
  English / Hindi switch at the top, subtitle in the other language at the bottom, Skip.
  Real presenter instead: add res/raw/guide_en.mp4 and res/raw/guide_hi.mp4 (own / licensed video).
  To see it again: clear app data (or remove pref brevomobile_welcome_done).
- Combat settings (hit marker, damage numbers, headshot / kill sound, colour, size).
Server: spawn screen freeze fixed (client UI commands are no longer blocked by /alogin or flood check),
  wars: /getcord /fwcord /svccord /vwcord, 1-minute server announcements.

=== FINAL BETA (12 Nov 2026) ===
- Family: new BrevoMobile family hub (Members, Treasury, Wars, Base, Board, Manage) - BrevoMobileMenu.java.
- Welcome: night city backdrop, guide slides in, voice bars, progress, Back / Replay / Next,
  "You're ready" card with START PLAYING.
- Server extras (brevomobile_extras.inc): daily streak (7 days, /daily), bounty board (/bounty, /bounties).
