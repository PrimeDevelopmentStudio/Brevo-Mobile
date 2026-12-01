// ======================================================================================
//  Brevo Mobile RP - extra features
//    1) Daily streak: log in every day (India time), the reward grows for 7 days.
//       Miss a day = back to day 1. /daily shows the 7-day calendar.
//    2) Bounty board: /bounty <id> <amount> puts a reward (from your bank) on a player.
//       Whoever kills him gets it. /bounties = list. If the target leaves, the money goes back.
// ======================================================================================
#if defined _razx_extras_included
    #endinput
#endif
#define _razx_extras_included

static const RD_Reward[7] = {5000, 8000, 12000, 16000, 20000, 25000, 50000};

stock RD_Today() return (gettime() + 19800) / 86400;      // day number, India time

stock RX_Init()
{
    mysql_tquery(connects, "CREATE TABLE IF NOT EXISTS `razx_daily` (`name` VARCHAR(24) NOT NULL PRIMARY KEY, `last_day` INT NOT NULL, `streak` INT NOT NULL)", "", "");
    return 1;
}

// after the player spawned (end of the spawn pick)
stock RD_OnSpawn(playerid)
{
    if(GetPVarInt(playerid, "RD_Checked")) return 1;
    SetPVarInt(playerid, "RD_Checked", 1);
    new q[160];
    mysql_format(connects, q, sizeof(q), "SELECT `last_day`,`streak` FROM `razx_daily` WHERE `name` = '%e' LIMIT 1", PI[playerid][pNames]);
    mysql_tquery(connects, q, "RD_OnLoad", "d", playerid);
    return 1;
}

forward RD_OnLoad(playerid);
public RD_OnLoad(playerid)
{
    if(!IsPlayerConnected(playerid)) return 1;
    new rows, fields, last = 0, streak = 0, today = RD_Today();
    cache_get_data(rows, fields);
    if(rows) { last = cache_get_row_int(0, 0, connects); streak = cache_get_row_int(0, 1, connects); }
    SetPVarInt(playerid, "RD_Streak", streak);
    SetPVarInt(playerid, "RD_Last", last);
    if(last == today) return 1;                 // already claimed today
    streak = (last == today - 1) ? streak + 1 : 1;
    if(streak > 7) streak = 1;
    new reward = RD_Reward[streak - 1];
    GiveMoney(playerid, reward);
    SetPVarInt(playerid, "RD_Streak", streak);
    SetPVarInt(playerid, "RD_Last", today);
    new q[200];
    mysql_format(connects, q, sizeof(q), "INSERT INTO `razx_daily` (`name`,`last_day`,`streak`) VALUES ('%e',%d,%d) ON DUPLICATE KEY UPDATE `last_day` = %d, `streak` = %d",
        PI[playerid][pNames], today, streak, today, streak);
    mysql_tquery(connects, q, "", "");
    new t[96];
    format(t, sizeof(t), "Day %d of 7: +$%d (come back tomorrow)", streak, reward);
    RazxHud_Ticket(playerid, "money", "Daily streak", t);
    SendMes(playerid, 0xFFC23DFF, "[Daily] Day %d streak: +$%s. %s", streak, formatInt(reward), streak == 7 ? ("Big reward day!") : ("Tomorrow is more. /daily"));
    return 1;
}

cmd:daily(playerid, params[])
{
    new body[600], line[80], streak = GetPVarInt(playerid, "RD_Streak"), today = RD_Today();
    if(GetPVarInt(playerid, "RD_Last") < today - 1) streak = 0;
    format(body, sizeof(body), "{A3A1B0}Log in every day. Miss a day and you start at day 1.\n\n");
    for(new d = 1; d <= 7; d++)
    {
        format(line, sizeof(line), "%sDay %d   $%s%s\n", d <= streak ? ("{3DDC84}") : ("{FFFFFF}"), d, formatInt(RD_Reward[d - 1]), d <= streak ? ("   DONE") : (d == 7 ? ("   BIG") : ("")));
        strcat(body, line);
    }
    return ShowPlayerDialog(playerid, 0, DIALOG_STYLE_MSGBOX, "{FF2D55}Razx {FFFFFF}| Daily streak", body, "OK", "");
}

// ------------------------------------------------------------------ bounty board
static RB_Amount[MAX_PLAYERS], RB_By[MAX_PLAYERS], RB_ByName[MAX_PLAYERS][MAX_PLAYER_NAME];

cmd:bounty(playerid, params[])
{
    new target, amount;
    if(sscanf(params, "ud", target, amount)) return SendClientMessage(playerid, -1, "/bounty <id> <amount>  (from your bank, min $5,000)");
    if(!IsPlayerConnected(target) || !gPlayerLogged[target] || target == playerid) return SendClientMessage(playerid, COLOR_GREY, "Wrong player.");
    if(amount < 5000 || amount > 5000000) return SendClientMessage(playerid, COLOR_GREY, "Bounty: $5,000 - $5,000,000.");
    if(RB_Amount[target] > 0) return SendClientMessage(playerid, COLOR_GREY, "This player already has a bounty.");
    if(PI[playerid][pBank] < amount) return SendClientMessage(playerid, COLOR_GREY, "Not enough money in the bank.");
    PI[playerid][pBank] -= amount;
    UpdatePlayerData(playerid, "pBank", PI[playerid][pBank]);
    RB_Amount[target] = amount;
    RB_By[target] = PI[playerid][pID];
    format(RB_ByName[target], MAX_PLAYER_NAME, "%s", PI[playerid][pNames]);
    new s[160];
    format(s, sizeof(s), "{FF2D55}[Bounty] {FFFFFF}$%s on {FFC23D}%s{FFFFFF}! Whoever takes him down gets it. (/bounties)", formatInt(amount), PI[target][pNames]);
    SendClientMessageToAll(-1, s);
    RazxHud_Ticket(target, "want", "Bounty on you", "Watch your back");
    return 1;
}

cmd:bounties(playerid, params[])
{
    new body[1200], line[96], n = 0;
    foreach(new i : Player)
    {
        if(RB_Amount[i] <= 0) continue;
        format(line, sizeof(line), "{FFC23D}%s {A3A1B0}(ID %d)\t{3DDC84}$%s\n", PI[i][pNames], i, formatInt(RB_Amount[i]));
        strcat(body, line);
        n++;
    }
    if(!n) body = "{A3A1B0}No bounties right now.";
    return ShowPlayerDialog(playerid, 0, n ? DIALOG_STYLE_TABLIST : DIALOG_STYLE_MSGBOX, "{FF2D55}Razx {FFFFFF}| Bounty board", body, "OK", "");
}

// call at the start of OnPlayerDeath
stock RB_OnDeath(playerid, killerid)
{
    if(RB_Amount[playerid] <= 0 || killerid == INVALID_PLAYER_ID || !IsPlayerConnected(killerid) || killerid == playerid) return 1;
    if(PI[killerid][pID] == RB_By[playerid]) return 1;     // the one who paid can't collect
    new amount = RB_Amount[playerid];
    RB_Amount[playerid] = 0;
    PI[killerid][pBank] += amount;
    UpdatePlayerData(killerid, "pBank", PI[killerid][pBank]);
    new s[160];
    format(s, sizeof(s), "{FF2D55}[Bounty] {FFC23D}%s{FFFFFF} collected $%s for %s.", PI[killerid][pNames], formatInt(amount), PI[playerid][pNames]);
    SendClientMessageToAll(-1, s);
    RazxHud_Ticket(killerid, "money", "Bounty collected", "Money sent to your bank");
    return 1;
}

stock RB_OnDisconnect(playerid)
{
    if(RB_Amount[playerid] > 0) RA_Refund(RB_By[playerid], RB_Amount[playerid], "bounty");
    RB_Amount[playerid] = 0;
    // bounties this player paid for stay (they are refunded when the target leaves)
    return 1;
}
