BREVOMOBILE RP - gamemode update (brevomobile.pwn)
==========================================
Copy these files into your server folder (same relative paths), keeping everything else:
  gamemodes/brevomobile.pwn                 patched gamemode (cp1251 encoding preserved)
  include/brevomobile_auth.inc          new include
  pawno/include/brevomobile_auth.inc    same file, for the pawno compiler
  scriptfiles/brevomobile_db.ini        launcher database settings (host / user / password / database)

Steps
 1. Run sql/1_gamemode_migration.sql on the GAMEMODE database (adds accounts.launcher_account_id).
 2. Make sure the launcher tables exist in the BrevoMobile database (the PHP API creates them, or run sql/2_launcher_tables.sql).
 3. Compile gamemodes/brevomobile.pwn with pawno (pawncc) -> brevomobile.amx. NOT compiled here - if pawncc prints an error, send me the exact lines.
 4. Edit scriptfiles/brevomobile_db.ini:
       enabled = 1   launcher tickets are checked (use this together with API_BASE_URL set in the app)
       enabled = 0   gamemode behaves exactly like before (password dialogs). Use this if the app runs in local mode.
       required = 0  transition mode: players without a ticket can still log in with their old password.
 5. The DB host must allow each game server's IP.
 6. Deploy the compiled brevomobile.amx to both server instances so the renamed client commands are available.
    Existing /RazxMobile/ client data migrates to /BrevoMobile/ automatically. If the old server config is still
    named razx_db.ini, the include reads it as a fallback.
 7. If razx_exitpos exists, run sql/3_brevomobile_rename.sql once before deploying the new gamemode.

What changed in brevomobile.pwn
 - connect: after the IP-ban check the player has ~25 s to present the ticket the launcher gave the game client
   (/endlessauth <ticket>, sent automatically). The ticket is one-time, expires after 15 min and is bound to the nickname.
 - verified + account linked to the same launcher account -> automatic login, no password dialog.
 - verified + new nickname -> registration skips password and e-mail (taken from the launcher); gender / nationality / age remain.
 - verified + old account not linked yet -> normal password dialog once, then the account is linked.
 - not verified: kicked (required = 1) or normal password login (required = 0).
 - if the BrevoMobile database is down the player is refused (never let in without a check).

Renamed: the gamemode is now gamemodes/brevomobile.pwn -> brevomobile.amx (server.cfg: gamemode0 brevomobile 1).
