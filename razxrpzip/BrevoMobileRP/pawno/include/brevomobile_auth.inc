/*
    brevomobile_auth.inc  -  BrevoMobile RP launcher <-> gamemode authentication
    For the MySQL plugin R39-6 (mysql_connect(host, user, db, pass, ...) style, the one this gamemode uses).

    The launcher saves accounts / characters / one-time join tickets in a MySQL database (tables launcher_*).
    The game client sends its ticket with the chat command  /endlessauth <ticket>  right after joining.
    This file verifies the ticket + nickname against that database through a SECOND MySQL connection,
    so the normal gamemode database (`connects`) does not have to move.

    Settings are read from  scriptfiles/brevomobile_db.ini
*/

#if defined _brevomobile_auth_included
    #endinput
#endif
#define _brevomobile_auth_included

#define BREVOMOBILE_INI_FILE        "brevomobile_db.ini"
#define BREVOMOBILE_TICKET_LEN      24
#define BREVOMOBILE_WAIT_MS         25000

new BrevoMobile_Db = 0;                          // MySQL handle of the launcher database (0 = not connected)
new bool:BrevoMobile_Enabled = false;            // ticket check active?
new bool:BrevoMobile_Required = true;            // kick players that have no valid ticket?

new bool:gBrevoMobileVerified[MAX_PLAYERS];      // launcher confirmed this player
new gBrevoMobileAccountId[MAX_PLAYERS];          // launcher account id (0 = none)
new gBrevoMobileEmail[MAX_PLAYERS][65];          // launcher account e-mail
new gBrevoMobileTicket[MAX_PLAYERS][BREVOMOBILE_TICKET_LEN];
new gBrevoMobileState[MAX_PLAYERS];              // 0 idle, 1 waiting for ticket, 2 verifying, 3 done
new gBrevoMobileTimer[MAX_PLAYERS];

// character key + profile sent by the game client (/endlesskey) - works with or without the launcher database
new gBrevoMobileKey[MAX_PLAYERS][33];
new bool:gBrevoMobileHasKey[MAX_PLAYERS];
new gBrevoMobileSex[MAX_PLAYERS];
new gBrevoMobileAge[MAX_PLAYERS];
new gBrevoMobileRegion[MAX_PLAYERS];
new gBrevoMobileKeyEmail[MAX_PLAYERS][65];
new bool:gBrevoMobileContinued[MAX_PLAYERS];

#define BREVOMOBILE_KEY_WAIT_MS     6000
#define BREVOMOBILE_REGIONS         10      // 1..8 original nationalities, 9 Indian, 10 African

forward BrevoMobile_ContinueLogin(playerid);     // defined in the gamemode (runs the normal account lookup)
forward BrevoMobile_TicketTimeout(playerid);
forward BrevoMobile_KickPlayer(playerid);
forward BrevoMobile_KeyTimeout(playerid);
forward BrevoMobile_OnTicketUsed(playerid);
forward BrevoMobile_OnTicketInfo(playerid);

// ---------------------------------------------------------------------------------------------- helpers

stock BrevoMobile_Trim(str[])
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

// reads  key = value  from scriptfiles/brevomobile_db.ini
stock BrevoMobile_IniGet(const key[], value[], len = sizeof(value))
{
    value[0] = 0;
    new File:f = fopen(BREVOMOBILE_INI_FILE, io_read);
    if(!f) f = fopen("razx_db.ini", io_read);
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
        BrevoMobile_Trim(k);
        BrevoMobile_Trim(v);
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

stock BrevoMobile_Reset(playerid)
{
    KillTimer(gBrevoMobileTimer[playerid]);
    gBrevoMobileTimer[playerid] = 0;
    gBrevoMobileVerified[playerid] = false;
    gBrevoMobileAccountId[playerid] = 0;
    gBrevoMobileEmail[playerid][0] = 0;
    gBrevoMobileTicket[playerid][0] = 0;
    gBrevoMobileState[playerid] = 0;
    gBrevoMobileKey[playerid][0] = 0;
    gBrevoMobileHasKey[playerid] = false;
    gBrevoMobileSex[playerid] = 0;
    gBrevoMobileAge[playerid] = 0;
    gBrevoMobileRegion[playerid] = 0;
    gBrevoMobileKeyEmail[playerid][0] = 0;
    gBrevoMobileContinued[playerid] = false;
    return 1;
}

// runs the normal account lookup exactly once per connection
stock BrevoMobile_Continue(playerid)
{
    if(gBrevoMobileContinued[playerid]) return 1;
    gBrevoMobileContinued[playerid] = true;
    KillTimer(gBrevoMobileTimer[playerid]);
    gBrevoMobileTimer[playerid] = 0;
    CallLocalFunction("BrevoMobile_ContinueLogin", "d", playerid);
    return 1;
}

stock BrevoMobile_OnDisconnect(playerid)
{
    return BrevoMobile_Reset(playerid);
}

// ---------------------------------------------------------------------------------------------- connection

stock BrevoMobile_Connect()
{
    new host[64], user[64], pass[96], db[64], tmp[16], port = 3306;

    BrevoMobile_Enabled = false;
    if(!BrevoMobile_IniGet("enabled", tmp, sizeof(tmp)) || strval(tmp) != 1)
    {
        print("[BREVOMOBILE] Launcher authentication is OFF (scriptfiles/brevomobile_db.ini: enabled=0)");
        return 0;
    }

    BrevoMobile_Required = true;
    if(BrevoMobile_IniGet("required", tmp, sizeof(tmp)) && strval(tmp) == 0) BrevoMobile_Required = false;

    BrevoMobile_IniGet("host", host, sizeof(host));
    BrevoMobile_IniGet("user", user, sizeof(user));
    BrevoMobile_IniGet("password", pass, sizeof(pass));
    BrevoMobile_IniGet("database", db, sizeof(db));
    if(BrevoMobile_IniGet("port", tmp, sizeof(tmp)) && strval(tmp) > 0) port = strval(tmp);

    if(!strlen(host) || !strlen(user) || !strlen(db))
    {
        print("[BREVOMOBILE] brevomobile_db.ini is incomplete (host / user / database) - launcher authentication is OFF");
        return 0;
    }

    BrevoMobile_Db = mysql_connect(host, user, db, pass, port, true, 2);
    if(mysql_errno(BrevoMobile_Db) != 0)
    {
        printf("[BREVOMOBILE] MySQL connection FAILED (error %d). Players will be refused until it works.", mysql_errno(BrevoMobile_Db));
        // stay enabled so nobody can skip authentication while the database is down
        BrevoMobile_Enabled = true;
        BrevoMobile_Db = 0;
        return 0;
    }

    BrevoMobile_Enabled = true;
    printf("[BREVOMOBILE] Launcher authentication ON (required = %d)", BrevoMobile_Required);
    return 1;
}

stock BrevoMobile_Disconnect()
{
    if(BrevoMobile_Db != 0) mysql_close(BrevoMobile_Db);
    BrevoMobile_Db = 0;
    return 1;
}

// ---------------------------------------------------------------------------------------------- flow

stock BrevoMobile_Fail(playerid, const message[])
{
    gBrevoMobileState[playerid] = 3;
    gBrevoMobileTicket[playerid][0] = 0;
    if(!BrevoMobile_Required)
    {
        // transition mode: normal password login for players that did not come through the launcher
        BrevoMobile_Continue(playerid);
        return 1;
    }
    SendClientMessage(playerid, 0xFF4D6DFF, message);
    SetTimerEx("BrevoMobile_KickPlayer", 800, false, "d", playerid);
    return 1;
}

stock BrevoMobile_Verify(playerid)
{
    gBrevoMobileState[playerid] = 2;
    KillTimer(gBrevoMobileTimer[playerid]);

    new name[MAX_PLAYER_NAME + 1], query[512];
    GetPlayerName(playerid, name, sizeof(name));

    // one atomic statement: the ticket must exist, belong to THIS nickname, be unused and not expired
    mysql_format(BrevoMobile_Db, query, sizeof(query),
        "UPDATE `launcher_tickets` t JOIN `launcher_characters` c ON c.`id` = t.`character_id` SET t.`used_at` = NOW() WHERE t.`ticket_hash` = SHA2('%e', 256) AND c.`name` = '%e' AND t.`used_at` IS NULL AND t.`expires_at` > NOW()",
        gBrevoMobileTicket[playerid], name);
    mysql_tquery(BrevoMobile_Db, query, "BrevoMobile_OnTicketUsed", "d", playerid);
    return 1;
}


// Called by the gamemode once the IP-ban check passed.
stock BrevoMobile_BeginAuth(playerid)
{
    if(!BrevoMobile_Enabled)
    {
        if(gBrevoMobileHasKey[playerid]) return BrevoMobile_Continue(playerid);
        gBrevoMobileState[playerid] = 4;   // waiting for /endlesskey
        KillTimer(gBrevoMobileTimer[playerid]);
        gBrevoMobileTimer[playerid] = SetTimerEx("BrevoMobile_KeyTimeout", BREVOMOBILE_KEY_WAIT_MS, false, "d", playerid);
        return 1;
    }

    if(BrevoMobile_Db == 0)
    {
        SendClientMessage(playerid, 0xFF4D6DFF, "Authentication service is unavailable. Please try again in a few minutes.");
        SetTimerEx("BrevoMobile_KickPlayer", 500, false, "d", playerid);
        return 1;
    }

    gBrevoMobileState[playerid] = 1;
    if(strlen(gBrevoMobileTicket[playerid]) > 0) return BrevoMobile_Verify(playerid);   // ticket arrived before the ban check ended

    KillTimer(gBrevoMobileTimer[playerid]);
    gBrevoMobileTimer[playerid] = SetTimerEx("BrevoMobile_TicketTimeout", BREVOMOBILE_WAIT_MS, false, "d", playerid);
    return 1;
}

// chat command  /endlessauth <ticket>  (sent automatically by the game client)
stock BrevoMobile_OnTicket(playerid, const params[])
{
    if(!BrevoMobile_Enabled) return 1;
    if(gBrevoMobileState[playerid] >= 2) return 1;   // already verifying / done

    new ticket[BREVOMOBILE_TICKET_LEN], len = 0, i;
    for(i = 0; params[i] != 0 && len < BREVOMOBILE_TICKET_LEN - 1; i++)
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

    format(gBrevoMobileTicket[playerid], BREVOMOBILE_TICKET_LEN, "%s", ticket);
    if(gBrevoMobileState[playerid] == 1) BrevoMobile_Verify(playerid);   // otherwise BeginAuth will pick it up
    return 1;
}

public BrevoMobile_OnTicketUsed(playerid)
{
    if(!IsPlayerConnected(playerid) || gBrevoMobileState[playerid] != 2) return 1;

    if(cache_affected_rows(BrevoMobile_Db) < 1)
    {
        BrevoMobile_Fail(playerid, "Invalid or expired launcher ticket. Start the game from the BrevoMobile RP launcher again.");
        return 1;
    }

    new query[512];
    mysql_format(BrevoMobile_Db, query, sizeof(query),
        "SELECT a.`id` AS account_id, a.`email` AS email FROM `launcher_tickets` t JOIN `launcher_characters` c ON c.`id` = t.`character_id` JOIN `launcher_accounts` a ON a.`id` = c.`account_id` WHERE t.`ticket_hash` = SHA2('%e', 256) LIMIT 1",
        gBrevoMobileTicket[playerid]);
    mysql_tquery(BrevoMobile_Db, query, "BrevoMobile_OnTicketInfo", "d", playerid);
    return 1;
}

public BrevoMobile_OnTicketInfo(playerid)
{
    if(!IsPlayerConnected(playerid) || gBrevoMobileState[playerid] != 2) return 1;

    new rows, fields;
    cache_get_data(rows, fields, BrevoMobile_Db);
    if(!rows)
    {
        BrevoMobile_Fail(playerid, "Launcher account not found. Start the game from the BrevoMobile RP launcher again.");
        return 1;
    }

    gBrevoMobileAccountId[playerid] = cache_get_field_content_int(0, "account_id", BrevoMobile_Db);
    cache_get_field_content(0, "email", gBrevoMobileEmail[playerid], BrevoMobile_Db, 65);
    gBrevoMobileTicket[playerid][0] = 0;
    gBrevoMobileVerified[playerid] = true;
    gBrevoMobileState[playerid] = 3;

    BrevoMobile_Continue(playerid);
    return 1;
}

public BrevoMobile_TicketTimeout(playerid)
{
    gBrevoMobileTimer[playerid] = 0;
    if(!IsPlayerConnected(playerid) || gBrevoMobileState[playerid] != 1) return 1;
    BrevoMobile_Fail(playerid, "No launcher ticket received. Start the game from the BrevoMobile RP launcher.");
    return 1;
}

public BrevoMobile_KickPlayer(playerid)
{
    if(IsPlayerConnected(playerid)) Kick(playerid);
    return 1;
}


public BrevoMobile_KeyTimeout(playerid)
{
    gBrevoMobileTimer[playerid] = 0;
    if(!IsPlayerConnected(playerid) || gBrevoMobileState[playerid] != 4) return 1;
    gBrevoMobileState[playerid] = 3;
    BrevoMobile_Continue(playerid);   // no key: normal password login
    return 1;
}

// /endlesskey <key> <sex 1-2> <age 15-90> <region 1-10> [email]  (sent automatically by the game client)
stock BrevoMobile_OnKey(playerid, const params[])
{
    if(gBrevoMobileHasKey[playerid]) return 1;

    new key[33], sex, age, region, email[65];
    if(sscanf(params, "s[33]dddS()[65]", key, sex, age, region, email)) return 1;

    new len = strlen(key);
    if(len < 16 || len > 32) return 1;
    for(new i = 0; i < len; i++)
    {
        if(!((key[i] >= '0' && key[i] <= '9') || (key[i] >= 'a' && key[i] <= 'z') || (key[i] >= 'A' && key[i] <= 'Z'))) return 1;
    }

    format(gBrevoMobileKey[playerid], 33, "%s", key);
    gBrevoMobileHasKey[playerid] = true;
    gBrevoMobileSex[playerid] = (sex == 1 || sex == 2) ? sex : 0;
    gBrevoMobileAge[playerid] = (age >= 15 && age <= 90) ? age : 0;
    gBrevoMobileRegion[playerid] = (region >= 1 && region <= BREVOMOBILE_REGIONS) ? region : 0;
    if(strfind(email, "@") > 0 && strlen(email) < 64) format(gBrevoMobileKeyEmail[playerid], 65, "%s", email);

    if(gBrevoMobileState[playerid] == 4)
    {
        gBrevoMobileState[playerid] = 3;
        BrevoMobile_Continue(playerid);
    }
    return 1;
}
