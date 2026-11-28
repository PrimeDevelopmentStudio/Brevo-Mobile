RAZX MOBILE RP - gamemode update (razx.pwn)
==========================================
Copy these files into your server folder (same relative paths), keeping everything else:
  gamemodes/razx.pwn                 patched gamemode (cp1251 encoding preserved)
  include/razx_auth.inc          new include
  pawno/include/razx_auth.inc    same file, for the pawno compiler
  scriptfiles/razx_db.ini        launcher database settings (host / user / password / database)

Steps
 1. Run sql/1_gamemode_migration.sql on the GAMEMODE database (adds accounts.launcher_account_id).
 2. Make sure the launcher tables exist in the Razx database (the PHP API creates them, or run sql/2_launcher_tables.sql).
 3. Compile gamemodes/razx.pwn with pawno (pawncc) -> razx.amx. NOT compiled here - if pawncc prints an error, send me the exact lines.
 4. Edit scriptfiles/razx_db.ini:
       enabled = 1   launcher tickets are checked (use this together with API_BASE_URL set in the app)
       enabled = 0   gamemode behaves exactly like before (password dialogs). Use this if the app runs in local mode.
       required = 0  transition mode: players without a ticket can still log in with their old password.
 5. The DB host must allow your game server's IP (the Razx database user is currently allowed from %).

What changed in razx.pwn
 - connect: after the IP-ban check the player has ~25 s to present the ticket the launcher gave the game client
   (/endlessauth <ticket>, sent automatically). The ticket is one-time, expires after 15 min and is bound to the nickname.
 - verified + account linked to the same launcher account -> automatic login, no password dialog.
 - verified + new nickname -> registration skips password and e-mail (taken from the launcher); gender / nationality / age remain.
 - verified + old account not linked yet -> normal password dialog once, then the account is linked.
 - not verified: kicked (required = 1) or normal password login (required = 0).
 - if the Razx database is down the player is refused (never let in without a check).

Renamed: the gamemode is now gamemodes/razx.pwn -> razx.amx (server.cfg: gamemode0 razx 1).
