BREVOMOBILE RP - database setup
===============================
1. Upload the folder  server/brevomobile-api/  to any web host that has PHP 7.4+ with the PDO MySQL extension.
   (A game-server panel is usually NOT a web host - you need normal web hosting / a VPS with Apache or Nginx + PHP.)
2. Open  https://YOUR-DOMAIN/brevomobile-api/index.php  in a browser. You should see {"ok":false,"error":"POST only"}.
   That also creates the tables on first real request (auto_schema). Or import schema.sql yourself in phpMyAdmin.
3. In the app: app/src/main/java/com/razxmobile/Settings.java
       API_BASE_URL = "https://YOUR-DOMAIN/brevomobile-api/index.php"
   Rebuild. Leave it empty to keep everything local on the phone.
4. Gamemode: copy gamemode/brevomobile_characters.inc next to your .pwn, follow the comment at the top of the file.
5. Use HTTPS. Change the MySQL password (it was shared in a chat) and, in the panel, restrict "connections allowed from"
   to your web host / game server IP instead of %.
