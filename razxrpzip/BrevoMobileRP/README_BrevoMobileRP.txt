BREVO MOBILE RP - SERVER SOURCE PACK
====================================

This is the SA-MP gamemode/server asset pack for Brevo Mobile RP. It includes
the compiled gamemodes/brevomobile.amx and source, but not the dedicated SA-MP
server executable.

SETUP
-----
1. Copy this folder's contents into a compatible SA-MP server directory,
   preserving the folder structure.
2. The included gamemodes/brevomobile.amx was built from
   gamemodes/brevomobile.pwn with Pawn compiler 3.10.10. To rebuild it, use
   the compiler and include files in pawno/; the legacy source produces
   warnings, but the BrevoMobile RP gamemode compiles without errors.
3. Change CHANGE_ME in server.cfg to a unique RCON password before starting.
   The config uses port 7777; set the hostname/port for your server as needed.
4. Create a game-mode MySQL database, import brevomobile_database.sql, and
   replace the placeholders in scriptfiles/mysql_settingsbyshtorm.ini.
   Restrict database access to your game server's IP.
5. To connect the Brevo Mobile launcher, deploy its API separately, import
   sql/2_launcher_tables.sql into the launcher's database, and run
   sql/1_gamemode_migration.sql once against the game-mode database. Then
   fill scriptfiles/brevomobile_db.ini and set enabled = 1. Keep required = 1
   to reject joins without a valid launcher ticket.
6. sql/3_brevomobile_rename.sql is only for the existing legacy database
   migration described in that file. Review it before running.

The community link is configured in the gamemode as well as server.cfg:
https://discord.gg/pY4Kezw5ME

The launcher-auth and menu include files are duplicated under include/ and
pawno/include/ so the server and compiler can resolve the same headers.
Legacy Razx-prefixed internal include names and database identifiers are
retained where they are implementation details; changing them can break
existing gamemode references or database compatibility.

Do not deploy the bundled plugin binaries to a production server without
verifying that each plugin matches the server OS and SA-MP version.
