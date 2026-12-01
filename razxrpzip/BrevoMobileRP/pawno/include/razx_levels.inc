// ======================================================================================
//  Brevo Mobile RP - levels 1-100 with tasks
//    Every level has 3 tasks. A finished task gives EXP at once (live), the level goes up
//    when the EXP is full (same EXP bar as the gamemode: next level * levelexp).
//    Level  1-49: easy tasks   50-79: medium   80-100: tough
//    Reward on every level up, big reward every 10 levels. Max level 100.
//    Tasks: play minutes, drive km, walk km, earn money, paydays, war kills.
//    /tasks = list. Phone/menu: T lines on 31006 (profile).
// ======================================================================================
#if defined _razx_levels_included
    #endinput
#endif
#define _razx_levels_included

#define RL_MAXLEVEL   100

#define RLT_MINUTES   0
#define RLT_DRIVE     1
#define RLT_WALK      2
#define RLT_EARN      3
#define RLT_PAYDAY    4
#define RLT_WARKILL   5
#define RLT_TYPES     6

static const RL_TaskName[RLT_TYPES][] = {"Play %d minutes", "Drive %d km", "Walk %d km", "Earn $%d", "Get %d paydays", "Get %d kills in a war"};
static const RL_BaseTarget[RLT_TYPES] = {30, 8, 2, 20000, 1, 2};
static const RL_BaseXp[RLT_TYPES] = {1, 1, 1, 1, 1, 2};

static RL_Type[MAX_PLAYERS][3], RL_Target[MAX_PLAYERS][3], RL_Prog[MAX_PLAYERS][3], RL_Xp[MAX_PLAYERS][3], RL_Level[MAX_PLAYERS];
static Float:RL_Dist[MAX_PLAYERS], Float:RL_LastPos[MAX_PLAYERS][3], RL_LastCash[MAX_PLAYERS], bool:RL_Loaded[MAX_PLAYERS];

stock RL_Init()
{
    mysql_tquery(connects, "CREATE TABLE IF NOT EXISTS `razx_tasks` (`name` VARCHAR(24) NOT NULL PRIMARY KEY, `level` INT NOT NULL, `p1` INT NOT NULL, `p2` INT NOT NULL, `p3` INT NOT NULL)", "", "");
    SetTimer("RL_Tick", 5000, true);
    return 1;
}

// 3 tasks of a level (always the same for that level), harder after 50 and 80
stock RL_MakeTasks(playerid)
{
    new lvl = PI[playerid][pLevel];
    if(lvl < 1) lvl = 1;
    RL_Level[playerid] = lvl;
    new Float:mul = (lvl < 50) ? (1.0 + lvl * 0.02) : ((lvl < 80) ? (2.5 + (lvl - 50) * 0.05) : (4.5 + (lvl - 80) * 0.1));
    new xpmul = (lvl < 50) ? 1 : ((lvl < 80) ? 2 : 3);
    for(new k = 0; k < 3; k++)
    {
        new t = (lvl * 7 + k * 3) % RLT_TYPES;
        if(k > 0 && (t == RL_Type[playerid][0] || (k == 2 && t == RL_Type[playerid][1]))) t = (t + 1 + k) % RLT_TYPES;
        if(k == 2 && t == RL_Type[playerid][0]) t = (t + 1) % RLT_TYPES;
        RL_Type[playerid][k] = t;
        RL_Target[playerid][k] = floatround(RL_BaseTarget[t] * mul);
        if(RL_Target[playerid][k] < 1) RL_Target[playerid][k] = 1;
        RL_Xp[playerid][k] = RL_BaseXp[t] * xpmul + (lvl / 25);
    }
    return 1;
}

stock RL_OnSpawn(playerid)
{
    if(RL_Loaded[playerid]) return 1;
    RL_MakeTasks(playerid);
    for(new k = 0; k < 3; k++) RL_Prog[playerid][k] = 0;
    RL_LastCash[playerid] = PI[playerid][pCash];
    GetPlayerPos(playerid, RL_LastPos[playerid][0], RL_LastPos[playerid][1], RL_LastPos[playerid][2]);
    new q[160];
    mysql_format(connects, q, sizeof(q), "SELECT `level`,`p1`,`p2`,`p3` FROM `razx_tasks` WHERE `name` = '%e' LIMIT 1", PI[playerid][pNames]);
    mysql_tquery(connects, q, "RL_OnLoad", "d", playerid);
    return 1;
}

forward RL_OnLoad(playerid);
public RL_OnLoad(playerid)
{
    if(!IsPlayerConnected(playerid)) return 1;
    new rows, fields;
    cache_get_data(rows, fields);
    if(rows && cache_get_row_int(0, 0, connects) == RL_Level[playerid])
    {
        for(new k = 0; k < 3; k++) RL_Prog[playerid][k] = cache_get_row_int(0, 1 + k, connects);
    }
    RL_Loaded[playerid] = true;
    return 1;
}

stock RL_Save(playerid)
{
    if(!RL_Loaded[playerid]) return 0;
    new q[220];
    mysql_format(connects, q, sizeof(q), "INSERT INTO `razx_tasks` (`name`,`level`,`p1`,`p2`,`p3`) VALUES ('%e',%d,%d,%d,%d) ON DUPLICATE KEY UPDATE `level`=%d,`p1`=%d,`p2`=%d,`p3`=%d",
        PI[playerid][pNames], RL_Level[playerid], RL_Prog[playerid][0], RL_Prog[playerid][1], RL_Prog[playerid][2],
        RL_Level[playerid], RL_Prog[playerid][0], RL_Prog[playerid][1], RL_Prog[playerid][2]);
    mysql_tquery(connects, q, "", "");
    return 1;
}

stock RL_Need(playerid) return (PI[playerid][pLevel] + 1) * levelexp;

// progress for one kind of task
stock RL_Event(playerid, type, amount)
{
    if(!RL_Loaded[playerid] || amount <= 0 || PI[playerid][pLevel] >= RL_MAXLEVEL) return 0;
    if(PI[playerid][pLevel] != RL_Level[playerid]) { RL_MakeTasks(playerid); for(new k = 0; k < 3; k++) RL_Prog[playerid][k] = 0; }
    new changed = 0;
    for(new k = 0; k < 3; k++)
    {
        if(RL_Type[playerid][k] != type || RL_Prog[playerid][k] >= RL_Target[playerid][k]) continue;
        RL_Prog[playerid][k] += amount;
        changed = 1;
        if(RL_Prog[playerid][k] >= RL_Target[playerid][k])
        {
            RL_Prog[playerid][k] = RL_Target[playerid][k];
            new name[48], s[128];
            format(name, sizeof(name), RL_TaskName[type], RL_Target[playerid][k]);
            PI[playerid][pExp] += RL_Xp[playerid][k];
            format(s, sizeof(s), "%s  (+%d EXP)", name, RL_Xp[playerid][k]);
            RazxHud_Ticket(playerid, "ok", "Task done", s);
            SendMes(playerid, 0x3DDC84FF, "[Level] Task done: %s. EXP %d / %d", s, PI[playerid][pExp], RL_Need(playerid));
            RL_CheckLevel(playerid);
        }
    }
    if(changed) RL_Save(playerid);
    return changed;
}

stock RL_CheckLevel(playerid)
{
    if(PI[playerid][pLevel] >= RL_MAXLEVEL) return 0;
    if(PI[playerid][pExp] < RL_Need(playerid)) return 0;
    PI[playerid][pExp] -= RL_Need(playerid);
    PI[playerid][pLevel]++;
    UpdatePlayerData(playerid, "pLevel", PI[playerid][pLevel]);
    new lvl = PI[playerid][pLevel], cash = lvl * 1500;
    if(lvl % 10 == 0) cash += lvl * 5000;
    GiveMoney(playerid, cash);
    SetPlayerScore(playerid, lvl);
    new s[128];
    format(s, sizeof(s), "Level %d! Reward $%d%s", lvl, cash, lvl % 10 == 0 ? (" + 10 RC") : (""));
    if(lvl % 10 == 0) { PI[playerid][pRub] += 10; UpdatePlayerData(playerid, "pRubNAX", PI[playerid][pRub]); }
    RazxHud_Ticket(playerid, "money", "LEVEL UP", s);
    SendMes(playerid, 0xFFC23DFF, "[Level] %s. New tasks: /tasks", s);
    RL_MakeTasks(playerid);
    for(new k = 0; k < 3; k++) RL_Prog[playerid][k] = 0;
    RL_Save(playerid);
    return 1;
}

// minutes, distance, earnings (every 5 seconds)
forward RL_Tick();
public RL_Tick()
{
    foreach(new i : Player)
    {
        if(!RL_Loaded[i] || !gPlayerLogged[i]) continue;
        // money earned
        if(PI[i][pCash] > RL_LastCash[i]) RL_Event(i, RLT_EARN, PI[i][pCash] - RL_LastCash[i]);
        RL_LastCash[i] = PI[i][pCash];
        // distance
        new Float:x, Float:y, Float:z;
        GetPlayerPos(i, x, y, z);
        new Float:d = floatsqroot((x - RL_LastPos[i][0]) * (x - RL_LastPos[i][0]) + (y - RL_LastPos[i][1]) * (y - RL_LastPos[i][1]));
        RL_LastPos[i][0] = x; RL_LastPos[i][1] = y; RL_LastPos[i][2] = z;
        new st = GetPlayerState(i);
        if(st == PLAYER_STATE_DRIVER && d < 250.0) { RL_Dist[i] += d; if(RL_Dist[i] >= 1000.0) { RL_Dist[i] -= 1000.0; RL_Event(i, RLT_DRIVE, 1); } }
        else if(st == PLAYER_STATE_ONFOOT && d < 45.0) { RL_Dist[i] += d; if(RL_Dist[i] >= 1000.0) { RL_Dist[i] -= 1000.0; RL_Event(i, RLT_WALK, 1); } }
        // minutes
        SetPVarInt(i, "RL_Sec", GetPVarInt(i, "RL_Sec") + 5);
        if(GetPVarInt(i, "RL_Sec") >= 60) { SetPVarInt(i, "RL_Sec", 0); RL_Event(i, RLT_MINUTES, 1); }
    }
    return 1;
}

stock RL_OnDisconnect(playerid)
{
    RL_Save(playerid);
    RL_Loaded[playerid] = false;
    RL_Dist[playerid] = 0.0;
    return 1;
}

// T lines for the menu: T|n|title|progress|target|xp   and X|level|exp|need
stock RL_AppendData(playerid, out[], size)
{
    new line[128], name[48];
    format(line, sizeof(line), "X|%d|%d|%d|%d\n", PI[playerid][pLevel], PI[playerid][pExp], RL_Need(playerid), RL_MAXLEVEL);
    strcat(out, line, size);
    if(!RL_Loaded[playerid]) return 1;
    for(new k = 0; k < 3; k++)
    {
        format(name, sizeof(name), RL_TaskName[RL_Type[playerid][k]], RL_Target[playerid][k]);
        format(line, sizeof(line), "T|%d|%s|%d|%d|%d\n", k + 1, name, RL_Prog[playerid][k], RL_Target[playerid][k], RL_Xp[playerid][k]);
        strcat(out, line, size);
    }
    return 1;
}

cmd:tasks(playerid, params[])
{
    if(!RL_Loaded[playerid]) return SendClientMessage(playerid, -1, "Spawn first.");
    new body[700], line[128], name[48], lvl = PI[playerid][pLevel];
    format(body, sizeof(body), "{FFFFFF}Level {3DDC84}%d{FFFFFF} / %d   EXP %d / %d\n{A3A1B0}%s tasks\n\n", lvl, RL_MAXLEVEL, PI[playerid][pExp], RL_Need(playerid),
        lvl < 50 ? ("Easy") : (lvl < 80 ? ("Medium") : ("Tough")));
    for(new k = 0; k < 3; k++)
    {
        format(name, sizeof(name), RL_TaskName[RL_Type[playerid][k]], RL_Target[playerid][k]);
        new done = RL_Prog[playerid][k] >= RL_Target[playerid][k];
        format(line, sizeof(line), "%s%s\n{A3A1B0}   %d / %d   +%d EXP%s\n", done ? ("{3DDC84}") : ("{FFFFFF}"), name, RL_Prog[playerid][k], RL_Target[playerid][k], RL_Xp[playerid][k], done ? ("   DONE") : (""));
        strcat(body, line);
    }
    strcat(body, "\n{A3A1B0}Every level up gives money, every 10 levels a big reward + 10 RC.\nEXP also comes from paydays.");
    return ShowPlayerDialog(playerid, 0, DIALOG_STYLE_MSGBOX, "{FF2D55}Razx {FFFFFF}| Level & tasks", body, "OK", "");
}
