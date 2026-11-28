/*
    razx_auth.inc  -  Razx Mobile RP launcher <-> gamemode authentication
    For the MySQL plugin R39-6 (mysql_connect(host, user, db, pass, ...) style, the one this gamemode uses).

    The launcher saves accounts / characters / one-time join tickets in a MySQL database (tables launcher_*).
    The game client sends its ticket with the chat command  /endlessauth <ticket>  right after joining.
    This file verifies the ticket + nickname against that database through a SECOND MySQL connection,
    so the normal gamemode database (`connects`) does not have to move.

    Settings are read from  scriptfiles/razx_db.ini
*/

#if defined _razx_auth_included
    #endinput
#endif
#define _razx_auth_included

#define RAZX_INI_FILE        "razx_db.ini"
#define RAZX_TICKET_LEN      24
#define RAZX_WAIT_MS         25000

new Razx_Db = 0;                          // MySQL handle of the launcher database (0 = not connected)
new bool:Razx_Enabled = false;            // ticket check active?
new bool:Razx_Required = true;            // kick players that have no valid ticket?

new bool:gRazxVerified[MAX_PLAYERS];      // launcher confirmed this player
new gRazxAccountId[MAX_PLAYERS];          // launcher account id (0 = none)
new gRazxEmail[MAX_PLAYERS][65];          // launcher account e-mail
new gRazxTicket[MAX_PLAYERS][RAZX_TICKET_LEN];
new gRazxState[MAX_PLAYERS];              // 0 idle, 1 waiting for ticket, 2 verifying, 3 done
new gRazxTimer[MAX_PLAYERS];

// character key + profile sent by the game client (/endlesskey) - works with or without the launcher database
new gRazxKey[MAX_PLAYERS][33];
new bool:gRazxHasKey[MAX_PLAYERS];
new gRazxSex[MAX_PLAYERS];
new gRazxAge[MAX_PLAYERS];
new gRazxRegion[MAX_PLAYERS];
new gRazxKeyEmail[MAX_PLAYERS][65];
new bool:gRazxContinued[MAX_PLAYERS];

#define RAZX_KEY_WAIT_MS     6000
#define RAZX_REGIONS         10      // 1..8 original nationalities, 9 Indian, 10 African

forward Razx_ContinueLogin(playerid);     // defined in the gamemode (runs the normal account lookup)
forward Razx_TicketTimeout(playerid);
forward Razx_KickPlayer(playerid);
forward Razx_KeyTimeout(playerid);
forward Razx_OnTicketUsed(playerid);
forward Razx_OnTicketInfo(playerid);

// ---------------------------------------------------------------------------------------------- helpers

stock Razx_Trim(str[])
{
    new len = strlen(str), s = 0, i = 0;
    while(len > 0 && str[len - 1] <= ' ')
    {
        len--;
        str[len] = 0;
    }
    while(str[s] != 0 && str[s] <= ' ') s++;
    if(s > 0)
    {
        while(str[s + i] != 0)
        {
            str[i] = str[s + i];
            i++;
        }
        str[i] = 0;
    }
    return 1;
}

// reads  key = value  from scriptfiles/razx_db.ini
stock Razx_IniGet(const key[], value[], len = sizeof(value))
{
    value[0] = 0;
    new File:f = fopen(RAZX_INI_FILE, io_read);
    if(!f) return 0;

    new line[256], k[32], v[160], eq, i, found = 0;
    while(fread(f, line))
    {
        eq = -1;
        for(i = 0; line[i] != 0; i++)
        {
            if(line[i] == '=') { eq = i; break; }
        }
        if(eq < 1) continue;
        if(line[0] == ';' || line[0] == '#') continue;

        strmid(k, line, 0, eq, sizeof(k));
        strmid(v, line, eq + 1, strlen(line), sizeof(v));
        Razx_Trim(k);
        Razx_Trim(v);
        if(!strcmp(k, key, true))
        {
            strmid(value, v, 0, strlen(v), len);
            found = 1;
            break;
        }
    }
    fclose(f);
    return found;
}

stock Razx_Reset(playerid)
{
    KillTimer(gRazxTimer[playerid]);
    gRazxTimer[playerid] = 0;
    gRazxVerified[playerid] = false;
    gRazxAccountId[playerid] = 0;
    gRazxEmail[playerid][0] = 0;
    gRazxTicket[playerid][0] = 0;
    gRazxState[playerid] = 0;
    gRazxKey[playerid][0] = 0;
    gRazxHasKey[playerid] = false;
    gRazxSex[playerid] = 0;
    gRazxAge[playerid] = 0;
    gRazxRegion[playerid] = 0;
    gRazxKeyEmail[playerid][0] = 0;
    gRazxContinued[playerid] = false;
    return 1;
}

// runs the normal account lookup exactly once per connection
stock Razx_Continue(playerid)
{
    if(gRazxContinued[playerid]) return 1;
    gRazxContinued[playerid] = true;
    KillTimer(gRazxTimer[playerid]);
    gRazxTimer[playerid] = 0;
    CallLocalFunction("Razx_ContinueLogin", "d", playerid);
    return 1;
}

stock Razx_OnDisconnect(playerid)
{
    return Razx_Reset(playerid);
}

// ---------------------------------------------------------------------------------------------- connection

stock Razx_Connect()
{
    new host[64], user[64], pass[96], db[64], tmp[16], port = 3306;

    Razx_Enabled = false;
    if(!Razx_IniGet("enabled", tmp, sizeof(tmp)) || strval(tmp) != 1)
    {
        print("[RAZX] Launcher authentication is OFF (scriptfiles/razx_db.ini: enabled=0)");
        return 0;
    }

    Razx_Required = true;
    if(Razx_IniGet("required", tmp, sizeof(tmp)) && strval(tmp) == 0) Razx_Required = false;

    Razx_IniGet("host", host, sizeof(host));
    Razx_IniGet("user", user, sizeof(user));
    Razx_IniGet("password", pass, sizeof(pass));
    Razx_IniGet("database", db, sizeof(db));
    if(Razx_IniGet("port", tmp, sizeof(tmp)) && strval(tmp) > 0) port = strval(tmp);

    if(!strlen(host) || !strlen(user) || !strlen(db))
    {
        print("[RAZX] razx_db.ini is incomplete (host / user / database) - launcher authentication is OFF");
        return 0;
    }

    Razx_Db = mysql_connect(host, user, db, pass, port, true, 2);
    if(mysql_errno(Razx_Db) != 0)
    {
        printf("[RAZX] MySQL connection FAILED (error %d). Players will be refused until it works.", mysql_errno(Razx_Db));
        // stay enabled so nobody can skip authentication while the database is down
        Razx_Enabled = true;
        Razx_Db = 0;
        return 0;
    }

    Razx_Enabled = true;
    printf("[RAZX] Launcher authentication ON (required = %d)", Razx_Required);
    return 1;
}

stock Razx_Disconnect()
{
    if(Razx_Db != 0) mysql_close(Razx_Db);
    Razx_Db = 0;
    return 1;
}

// ---------------------------------------------------------------------------------------------- flow

stock Razx_Fail(playerid, const message[])
{
    gRazxState[playerid] = 3;
    gRazxTicket[playerid][0] = 0;
    if(!Razx_Required)
    {
        // transition mode: normal password login for players that did not come through the launcher
        Razx_Continue(playerid);
        return 1;
    }
    SendClientMessage(playerid, 0xFF4D6DFF, message);
    SetTimerEx("Razx_KickPlayer", 800, false, "d", playerid);
    return 1;
}

stock Razx_Verify(playerid)
{
    gRazxState[playerid] = 2;
    KillTimer(gRazxTimer[playerid]);

    new name[MAX_PLAYER_NAME + 1], query[512];
    GetPlayerName(playerid, name, sizeof(name));

    // one atomic statement: the ticket must exist, belong to THIS nickname, be unused and not expired
    mysql_format(Razx_Db, query, sizeof(query),
        "UPDATE `launcher_tickets` t JOIN `launcher_characters` c ON c.`id` = t.`character_id` SET t.`used_at` = NOW() WHERE t.`ticket_hash` = SHA2('%e', 256) AND c.`name` = '%e' AND t.`used_at` IS NULL AND t.`expires_at` > NOW()",
        gRazxTicket[playerid], name);
    mysql_tquery(Razx_Db, query, "Razx_OnTicketUsed", "d", playerid);
    return 1;
}


// Called by the gamemode once the IP-ban check passed.
stock Razx_BeginAuth(playerid)
{
    if(!Razx_Enabled)
    {
        if(gRazxHasKey[playerid]) return Razx_Continue(playerid);
        gRazxState[playerid] = 4;   // waiting for /endlesskey
        KillTimer(gRazxTimer[playerid]);
        gRazxTimer[playerid] = SetTimerEx("Razx_KeyTimeout", RAZX_KEY_WAIT_MS, false, "d", playerid);
        return 1;
    }

    if(Razx_Db == 0)
    {
        SendClientMessage(playerid, 0xFF4D6DFF, "Authentication service is unavailable. Please try again in a few minutes.");
        SetTimerEx("Razx_KickPlayer", 500, false, "d", playerid);
        return 1;
    }

    gRazxState[playerid] = 1;
    if(strlen(gRazxTicket[playerid]) > 0) return Razx_Verify(playerid);   // ticket arrived before the ban check ended

    KillTimer(gRazxTimer[playerid]);
    gRazxTimer[playerid] = SetTimerEx("Razx_TicketTimeout", RAZX_WAIT_MS, false, "d", playerid);
    return 1;
}

// chat command  /endlessauth <ticket>  (sent automatically by the game client)
stock Razx_OnTicket(playerid, const params[])
{
    if(!Razx_Enabled) return 1;
    if(gRazxState[playerid] >= 2) return 1;   // already verifying / done

    new ticket[RAZX_TICKET_LEN], len = 0, i;
    for(i = 0; params[i] != 0 && len < RAZX_TICKET_LEN - 1; i++)
    {
        if((params[i] >= '0' && params[i] <= '9') || (params[i] >= 'a' && params[i] <= 'z') || (params[i] >= 'A' && params[i] <= 'Z'))
        {
            ticket[len] = params[i];
            len++;
        }
        else if(params[i] != ' ') break;
    }
    ticket[len] = 0;
    if(len < 6) return 1;

    format(gRazxTicket[playerid], RAZX_TICKET_LEN, "%s", ticket);
    if(gRazxState[playerid] == 1) Razx_Verify(playerid);   // otherwise BeginAuth will pick it up
    return 1;
}

public Razx_OnTicketUsed(playerid)
{
    if(!IsPlayerConnected(playerid) || gRazxState[playerid] != 2) return 1;

    if(cache_affected_rows(Razx_Db) < 1)
    {
        Razx_Fail(playerid, "Invalid or expired launcher ticket. Start the game from the Razx Mobile RP launcher again.");
        return 1;
    }

    new query[512];
    mysql_format(Razx_Db, query, sizeof(query),
        "SELECT a.`id` AS account_id, a.`email` AS email FROM `launcher_tickets` t JOIN `launcher_characters` c ON c.`id` = t.`character_id` JOIN `launcher_accounts` a ON a.`id` = c.`account_id` WHERE t.`ticket_hash` = SHA2('%e', 256) LIMIT 1",
        gRazxTicket[playerid]);
    mysql_tquery(Razx_Db, query, "Razx_OnTicketInfo", "d", playerid);
    return 1;
}

public Razx_OnTicketInfo(playerid)
{
    if(!IsPlayerConnected(playerid) || gRazxState[playerid] != 2) return 1;

    new rows, fields;
    cache_get_data(rows, fields, Razx_Db);
    if(!rows)
    {
        Razx_Fail(playerid, "Launcher account not found. Start the game from the Razx Mobile RP launcher again.");
        return 1;
    }

    gRazxAccountId[playerid] = cache_get_field_content_int(0, "account_id", Razx_Db);
    cache_get_field_content(0, "email", gRazxEmail[playerid], Razx_Db, 65);
    gRazxTicket[playerid][0] = 0;
    gRazxVerified[playerid] = true;
    gRazxState[playerid] = 3;

    Razx_Continue(playerid);
    return 1;
}

public Razx_TicketTimeout(playerid)
{
    gRazxTimer[playerid] = 0;
    if(!IsPlayerConnected(playerid) || gRazxState[playerid] != 1) return 1;
    Razx_Fail(playerid, "No launcher ticket received. Start the game from the Razx Mobile RP launcher.");
    return 1;
}

public Razx_KickPlayer(playerid)
{
    if(IsPlayerConnected(playerid)) Kick(playerid);
    return 1;
}


public Razx_KeyTimeout(playerid)
{
    gRazxTimer[playerid] = 0;
    if(!IsPlayerConnected(playerid) || gRazxState[playerid] != 4) return 1;
    gRazxState[playerid] = 3;
    Razx_Continue(playerid);   // no key: normal password login
    return 1;
}

// /endlesskey <key> <sex 1-2> <age 15-90> <region 1-10> [email]  (sent automatically by the game client)
stock Razx_OnKey(playerid, const params[])
{
    if(gRazxHasKey[playerid]) return 1;

    new key[33], sex, age, region, email[65];
    if(sscanf(params, "s[33]dddS()[65]", key, sex, age, region, email)) return 1;

    new len = strlen(key);
    if(len < 16 || len > 32) return 1;
    for(new i = 0; i < len; i++)
    {
        if(!((key[i] >= '0' && key[i] <= '9') || (key[i] >= 'a' && key[i] <= 'z') || (key[i] >= 'A' && key[i] <= 'Z'))) return 1;
    }

    format(gRazxKey[playerid], 33, "%s", key);
    gRazxHasKey[playerid] = true;
    gRazxSex[playerid] = (sex == 1 || sex == 2) ? sex : 0;
    gRazxAge[playerid] = (age >= 15 && age <= 90) ? age : 0;
    gRazxRegion[playerid] = (region >= 1 && region <= RAZX_REGIONS) ? region : 0;
    if(strfind(email, "@") > 0 && strlen(email) < 64) format(gRazxKeyEmail[playerid], 65, "%s", email);

    if(gRazxState[playerid] == 4)
    {
        gRazxState[playerid] = 3;
        Razx_Continue(playerid);
    }
    return 1;
}
