<?php
// SERVER-SIDE ONLY. Never copy this file into the Android app.
return [
    'db_host' => '127.0.0.1',   // Maze-Host MySQL. If the API runs on another hosting, put the MySQL address from the Maze-Host panel here
    'db_port' => 3306,
    'db_user' => 'gs3830',
    'db_pass' => 'c3ChlqXhPg',
    'db_name' => 'gs3830',   // same database as the gamemode (scriptfiles/mysql_settingsbyshtorm.ini)
    'auto_schema'  => true,    // creates the tables on first request
    'token_days'   => 30,
    'max_attempts' => 20,      // login/register tries per IP per 10 minutes
    'reports_per_day' => 5,    // reports one account can send in 24 hours
    'open_reports'    => 3,    // reports one account can have waiting at the same time
    // Admin panel (admin.php): game admins log in with their own app account (e-mail + password).
    // This list is only a spare login, e.g. before any admin character exists.
    // You can also put a password_hash() value instead of the plain password.
    'admins' => [
        'Owner' => 'lvdTMXu3QT29qL',   // admin.php login: Owner / this password
    ],
];
