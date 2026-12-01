// ======================================================================================
//  Brevo Mobile RP - scheduled wars (India time, UTC+5:30)
//    Family War      13:00, 16:00, 19:00, 23:30   families fight in a zone, kills count
//    State vs Crime  20:30                        state factions vs crime factions
//    Van War         22:30                        families fight for a supply van,
//                                                 deliver it to the drop point to win
//  Each war lasts 15 minutes. 5 minutes before: secret message to the people who can join.
//  Start: zone red + flashing on the map, live panel on the right (kills, sides, time).
//  End: winner message + rewards. Nobody joined / no kills: event cancelled.
//  Everything runs by itself. Admins only add the places:
//    /getcord              your position (to copy)
//    /fwcord <name>        add a Family War place here
//    /svccord <name>       add a State vs Crime place here (also /stogcord)
//    /vwcord <name>        add a Van War place here (2+ places: van start + drop point)
//    /warspot list | del <number>      /war start 1-3 | stop (test)
// ======================================================================================
#if defined _razx_wars_included
    #endinput
#endif
#define _razx_wars_included

#define RW_NONE     0
#define RW_FAMILY   1
#define RW_SVC      2
#define RW_VAN      3

#define RW_TIME         (15 * 60)
#define RW_ZONE_HALF    (110.0)
#define RW_MAX_SPOTS    48

enum E_RW_SCHED { rws_h, rws_m, rws_type }
static const RW_Sched[][E_RW_SCHED] = {
    {13, 0, RW_FAMILY}, {16, 0, RW_FAMILY}, {19, 0, RW_FAMILY}, {20, 30, RW_SVC}, {22, 30, RW_VAN}, {23, 30, RW_FAMILY}
};
static const RW_Name[4][] = {"", "Family War", "State vs Crime", "Van War"};

// spots (default: open areas of Los Santos; admins add their own with /warspot add)
static Float:RW_SpotPos[RW_MAX_SPOTS][3], RW_SpotName[RW_MAX_SPOTS][24], RW_SpotDb[RW_MAX_SPOTS], RW_SpotType[RW_MAX_SPOTS], RW_SpotCount;
static const Float:RW_DefPos[][3] = {
    {2495.30, -1687.10, 13.50}, {1960.40, -2370.10, 13.50}, {1970.60, -1200.80, 25.60},
    {830.70, -1850.40, 12.80}, {2092.50, -2283.70, 13.50}, {2745.10, -1940.60, 13.50}
};
static const RW_DefName[][] = {"Ganton", "LS Airport", "Glen Park", "Verona Beach", "Ocean Docks", "Playa del Seville"};

static RW_Type, RW_Spot, RW_End, RW_LastKey, RW_Zone = -1, RW_Icon = -1, RW_Van = INVALID_VEHICLE_ID, RW_DropSpot, RW_Timer = -1;
static RW_Score[MAX_FAMILY + 1];          // family war / van war: by family index + 1; SvC: [1] state, [2] crime
static bool:RW_Joined[MAX_PLAYERS];
static RW_Kills[MAX_PLAYERS], RW_NextSpot;
static bool:RW_PanelOn[MAX_PLAYERS], bool:RW_Warned[MAX_PLAYERS];
static Text:RW_TdBox = Text:INVALID_TEXT_DRAW, Text:RW_TdTitle = Text:INVALID_TEXT_DRAW, Text:RW_TdBody = Text:INVALID_TEXT_DRAW;
static RW_Winner;

stock bool:RW_IsState(member)
{
    switch(member) { case 1, 2, 3, 4, 7, 10, 11, 16, 19, 21, 25, 26: return true; }
    return false;
}
stock bool:RW_IsCrime(member)
{
    switch(member) { case 5, 6, 14, 24: return true; }
    return false;
}

// side of a player in the current war, 0 = can't take part
stock RW_Side(playerid, type = -1)
{
    if(type == -1) type = RW_Type;
    switch(type)
    {
        case RW_FAMILY, RW_VAN: return player_family[playerid] > 0 ? player_family[playerid] : 0;
        case RW_SVC:
        {
            if(RW_IsState(PI[playerid][pMember])) return 1;
            if(RW_IsCrime(PI[playerid][pMember])) return 2;
        }
    }
    return 0;
}

stock RW_SideName(side, dest[], size = sizeof dest)
{
    dest[0] = EOS;
    if(RW_Type == RW_SVC) { if(side == 1) format(dest, size, "State"); else format(dest, size, "Crime"); return 1; }
    if(side > 0 && side <= MAX_FAMILY) format(dest, size, "%s", family_info[side - 1][f_name]);
    return 1;
}

stock bool:RW_InZone(playerid)
{
    if(GetPlayerVirtualWorld(playerid) != 0 || GetPlayerInterior(playerid) != 0) return false;
    new Float:x, Float:y, Float:z;
    GetPlayerPos(playerid, x, y, z);
    return floatabs(x - RW_SpotPos[RW_Spot][0]) <= RW_ZONE_HALF && floatabs(y - RW_SpotPos[RW_Spot][1]) <= RW_ZONE_HALF;
}

// ------------------------------------------------------------------ init
stock RW_Init()
{
    RW_SpotCount = 0;
    for(new i = 0; i < sizeof(RW_DefPos) && RW_SpotCount < RW_MAX_SPOTS; i++)
    {
        RW_SpotPos[RW_SpotCount][0] = RW_DefPos[i][0]; RW_SpotPos[RW_SpotCount][1] = RW_DefPos[i][1]; RW_SpotPos[RW_SpotCount][2] = RW_DefPos[i][2];
        format(RW_SpotName[RW_SpotCount], 24, "%s", RW_DefName[i]);
        RW_SpotDb[RW_SpotCount] = 0;
        RW_SpotType[RW_SpotCount] = 0;      // default place, used while a war type has no own places
        RW_SpotCount++;
    }
    mysql_tquery(connects, "CREATE TABLE IF NOT EXISTS `razx_warspot` (`id` INT NOT NULL AUTO_INCREMENT PRIMARY KEY, `type` INT NOT NULL, `name` VARCHAR(24) NOT NULL, `x` FLOAT NOT NULL, `y` FLOAT NOT NULL, `z` FLOAT NOT NULL)", "", "");
    RW_Reload();

    RW_TdBox = TextDrawCreate(636.0, 150.0, "_");
    TextDrawUseBox(RW_TdBox, 1); TextDrawBoxColor(RW_TdBox, 0x0B0B10C8); TextDrawTextSize(RW_TdBox, 486.0, 0.0);
    TextDrawLetterSize(RW_TdBox, 0.0, 9.2); TextDrawAlignment(RW_TdBox, 3);
    RW_TdTitle = TextDrawCreate(492.0, 152.0, "_");
    TextDrawFont(RW_TdTitle, 2); TextDrawLetterSize(RW_TdTitle, 0.22, 1.1); TextDrawColor(RW_TdTitle, 0xFF2D55FF); TextDrawSetOutline(RW_TdTitle, 0); TextDrawSetShadow(RW_TdTitle, 0);
    RW_TdBody = TextDrawCreate(492.0, 168.0, "_");
    TextDrawFont(RW_TdBody, 1); TextDrawLetterSize(RW_TdBody, 0.19, 0.95); TextDrawColor(RW_TdBody, 0xFFFFFFFF); TextDrawSetOutline(RW_TdBody, 0); TextDrawSetShadow(RW_TdBody, 0);

    if(RW_Timer == -1) RW_Timer = SetTimer("RW_Tick", 1000, true);
    return 1;
}

stock RW_Reload() return mysql_tquery(connects, "SELECT `id`,`type`,`name`,`x`,`y`,`z` FROM `razx_warspot` ORDER BY `id`", "RW_OnSpots", "");

forward RW_OnSpots();
public RW_OnSpots()
{
    new rows, fields;
    cache_get_data(rows, fields);
    // keep the defaults (type 0), replace the own places
    new keep = 0;
    for(new i = 0; i < RW_SpotCount; i++) if(RW_SpotType[i] == 0) keep = i + 1;
    RW_SpotCount = keep;
    for(new i = 0; i < rows && RW_SpotCount < RW_MAX_SPOTS; i++)
    {
        RW_SpotDb[RW_SpotCount] = cache_get_row_int(i, 0, connects);
        RW_SpotType[RW_SpotCount] = cache_get_row_int(i, 1, connects);
        cache_get_row(i, 2, RW_SpotName[RW_SpotCount], connects, 24);
        RW_SpotPos[RW_SpotCount][0] = cache_get_row_float(i, 3, connects);
        RW_SpotPos[RW_SpotCount][1] = cache_get_row_float(i, 4, connects);
        RW_SpotPos[RW_SpotCount][2] = cache_get_row_float(i, 5, connects);
        RW_SpotCount++;
    }
    return 1;
}

// number of own places of a war type
stock RW_Count(type)
{
    new n = 0;
    for(new i = 0; i < RW_SpotCount; i++) if(RW_SpotType[i] == type) n++;
    return n;
}

// random place for a war type (own places first, defaults if none). skip = place to avoid
stock RW_Pick(type, skip = -1)
{
    new list[RW_MAX_SPOTS], n = 0, want = RW_Count(type) > 0 ? type : 0;
    for(new i = 0; i < RW_SpotCount; i++) if(RW_SpotType[i] == want && i != skip) list[n++] = i;
    if(n == 0) for(new i = 0; i < RW_SpotCount; i++) if(i != skip) list[n++] = i;
    if(n == 0) return 0;
    return list[random(n)];
}

// ------------------------------------------------------------------ schedule
stock RW_IstNow(&h, &m, &key)
{
    new s = gettime() + 19800;
    key = s / 60;
    s %= 86400;
    h = s / 3600; m = (s % 3600) / 60;
    return 1;
}

forward RW_Tick();
public RW_Tick()
{
    new h, m, key;
    RW_IstNow(h, m, key);
    if(RW_Type == RW_NONE && key != RW_LastKey)
    {
        for(new i = 0; i < sizeof(RW_Sched); i++)
        {
            new start = RW_Sched[i][rws_h] * 60 + RW_Sched[i][rws_m], now = h * 60 + m;
            if(now == start - 5 || (start < 5 && now == start + 1435)) { RW_LastKey = key; RW_Announce(RW_Sched[i][rws_type]); break; }
            if(now == start - 1 || (start < 1 && now == 1439)) { RW_LastKey = key; RW_Announce1(RW_Sched[i][rws_type]); break; }
            if(now == start) { RW_LastKey = key; RW_Start(RW_Sched[i][rws_type]); break; }
        }
    }
    if(RW_Type != RW_NONE) RW_Update();
    return 1;
}

// 1 minute before: the whole server
stock RW_Announce1(type)
{
    if(RW_NextSpot == 0) { RW_Spot = RW_Pick(type); RW_NextSpot = RW_Spot + 1; }
    new s[180];
    format(s, sizeof(s), "{FF2D55}[EVENT] {FFFFFF}%s is beginning in 1 minute near {FFC23D}%s{FFFFFF}! (/wars)", RW_Name[type], RW_SpotName[RW_NextSpot - 1]);
    SendClientMessageToAll(-1, s);
    return 1;
}

// secret message 5 minutes before (only to the people who can join)
stock RW_Announce(type)
{
    if(RW_SpotCount == 0) return 0;
    RW_Spot = RW_Pick(type);
    RW_NextSpot = RW_Spot + 1;
    new s[160];
    format(s, sizeof(s), "{FF2D55}[Secret] {FFFFFF}%s starts in 5 minutes near {FFC23D}%s{FFFFFF}. Get ready.", RW_Name[type], RW_SpotName[RW_Spot]);
    foreach(new i : Player)
    {
        if(!gPlayerLogged[i] || !RW_Side(i, type)) continue;
        SendClientMessage(i, -1, s);
        RazxHud_Ticket(i, "want", RW_Name[type], "Starts in 5 minutes");
    }
    return 1;
}

stock RW_Start(type)
{
    if(RW_Type != RW_NONE || RW_SpotCount == 0) return 0;
    if(RW_NextSpot > 0) { RW_Spot = RW_NextSpot - 1; RW_NextSpot = 0; }
    else RW_Spot = RW_Pick(type);
    if(RW_Spot >= RW_SpotCount) RW_Spot = 0;
    RW_Type = type;
    RW_End = gettime() + RW_TIME;
    RW_Winner = 0;
    for(new i = 0; i <= MAX_FAMILY; i++) RW_Score[i] = 0;
    for(new i = 0; i < MAX_PLAYERS; i++) { RW_Joined[i] = false; RW_Kills[i] = 0; RW_PanelOn[i] = false; RW_Warned[i] = false; }

    new Float:x = RW_SpotPos[RW_Spot][0], Float:y = RW_SpotPos[RW_Spot][1];
    RW_Zone = GangZoneCreate(x - RW_ZONE_HALF, y - RW_ZONE_HALF, x + RW_ZONE_HALF, y + RW_ZONE_HALF);
    RW_Icon = CreateDynamicMapIcon(x, y, RW_SpotPos[RW_Spot][2], 19, 0, 0, 0, -1, 6000.0, MAPICON_GLOBAL);

    if(type == RW_VAN)
    {
        RW_Van = CreateVehicle(498, x, y, RW_SpotPos[RW_Spot][2] + 1.0, 0.0, 3, 3, -1);
        RW_DropSpot = RW_Pick(RW_VAN, RW_Spot);
    }

    new s[180];
    format(s, sizeof(s), "{FF2D55}[EVENT] {FFFFFF}%s has started near {FFC23D}%s{FFFFFF}! 15 minutes.", RW_Name[type], RW_SpotName[RW_Spot]);
    SendClientMessageToAll(-1, s);
    format(s, sizeof(s), "{FF2D55}[%s] {FFFFFF}You can join: go into the red zone on the map. Kills in the zone count for your side.", RW_Name[type]);
    foreach(new i : Player)
    {
        if(!gPlayerLogged[i] || !RW_Side(i)) continue;
        GangZoneShowForPlayer(i, RW_Zone, 0xFF2D5577);
        GangZoneFlashForPlayer(i, RW_Zone, 0xFF2D55CC);
        SendClientMessage(i, -1, s);
        if(type == RW_VAN)
        {
            new v[160];
            format(v, sizeof(v), "{FFC23D}[Van War] {FFFFFF}Take the supply van and drive it to {FFC23D}%s{FFFFFF} (marked on your map).", RW_SpotName[RW_DropSpot]);
            SendClientMessage(i, -1, v);
            SetPlayerMapIcon(i, 77, RW_SpotPos[RW_DropSpot][0], RW_SpotPos[RW_DropSpot][1], RW_SpotPos[RW_DropSpot][2], 53, 0, MAPICON_GLOBAL);
        }
    }
    return 1;
}

stock RW_Update()
{
    new left = RW_End - gettime();
    // who is in the zone joins the war, live panel for everybody who can join
    foreach(new i : Player)
    {
        if(!gPlayerLogged[i]) continue;
        new side = RW_Side(i);
        if(!side) { if(RW_PanelOn[i]) RW_HidePanel(i); continue; }
        if(!RW_Joined[i] && RW_InZone(i))
        {
            RW_Joined[i] = true;
            SendClientMessage(i, -1, "{FF2D55}[War] {FFFFFF}You joined the war. Kills in the zone count for your side.");
        }
        if(!RW_PanelOn[i]) { GangZoneShowForPlayer(i, RW_Zone, 0xFF2D5577); GangZoneFlashForPlayer(i, RW_Zone, 0xFF2D55CC); TextDrawShowForPlayer(i, RW_TdBox); TextDrawShowForPlayer(i, RW_TdTitle); TextDrawShowForPlayer(i, RW_TdBody); RW_PanelOn[i] = true; }
    }
    // van delivered?
    if(RW_Type == RW_VAN && RW_Van != INVALID_VEHICLE_ID && GetVehicleModel(RW_Van))
    {
        new Float:vx, Float:vy, Float:vz;
        GetVehiclePos(RW_Van, vx, vy, vz);
        if(floatabs(vx - RW_SpotPos[RW_DropSpot][0]) < 10.0 && floatabs(vy - RW_SpotPos[RW_DropSpot][1]) < 10.0)
        {
            foreach(new i : Player)
            {
                if(GetPlayerVehicleID(i) == RW_Van && GetPlayerState(i) == PLAYER_STATE_DRIVER && RW_Side(i))
                {
                    RW_Winner = RW_Side(i);
                    GiveMoney(i, 50000);
                    SendClientMessage(i, 0x3DDC84FF, "[Van War] You delivered the van: +$50,000");
                    return RW_Finish(false);
                }
            }
        }
    }
    RW_DrawPanel(left);
    if(left <= 0) RW_Finish(false);
    return 1;
}

stock RW_DrawPanel(left)
{
    if(left < 0) left = 0;
    new title[48], body[400], line[80], nm[32];
    format(title, sizeof(title), "%s  %02d:%02d", RW_Name[RW_Type], left / 60, left % 60);
    TextDrawSetString(RW_TdTitle, title);
    format(body, sizeof(body), "~w~%s~n~", RW_SpotName[RW_Spot]);
    // best 4 sides
    new used[4] = {-1, -1, -1, -1};
    for(new p = 0; p < 4; p++)
    {
        new best = -1;
        new maxs = (RW_Type == RW_SVC) ? 2 : MAX_FAMILY;
        for(new s = 1; s <= maxs; s++)
        {
            if(RW_Type != RW_SVC && RW_Score[s] == 0) continue;
            if(s == used[0] || s == used[1] || s == used[2]) continue;
            if(best == -1 || RW_Score[s] > RW_Score[best]) best = s;
        }
        if(best == -1) break;
        used[p] = best;
        RW_SideName(best, nm);
        format(line, sizeof(line), "~%s~%d. %s  ~y~%d kills~n~", p == 0 ? ("r") : ("w"), p + 1, nm, RW_Score[best]);
        strcat(body, line);
    }
    if(used[0] == -1) strcat(body, "~l~No kills yet~n~");
    if(RW_Type == RW_VAN) { format(line, sizeof(line), "~y~Drop: ~w~%s~n~", RW_SpotName[RW_DropSpot]); strcat(body, line); }
    TextDrawSetString(RW_TdBody, body);
    return 1;
}

stock RW_HidePanel(playerid)
{
    TextDrawHideForPlayer(playerid, RW_TdBox); TextDrawHideForPlayer(playerid, RW_TdTitle); TextDrawHideForPlayer(playerid, RW_TdBody);
    RW_PanelOn[playerid] = false;
    return 1;
}

// kills in the zone (call at the start of OnPlayerDeath)
stock RW_OnDeath(playerid, killerid)
{
    if(RW_Type == RW_NONE || killerid == INVALID_PLAYER_ID || !IsPlayerConnected(killerid)) return 1;
    new ks = RW_Side(killerid), vs = RW_Side(playerid);
    if(!ks || !vs || ks == vs) return 1;
    if(!RW_InZone(playerid) && !RW_InZone(killerid)) return 1;
    RW_Joined[killerid] = true; RW_Joined[playerid] = true;
    if(ks >= 0 && ks <= MAX_FAMILY) RW_Score[ks]++;
    RW_Kills[killerid]++;
    RL_Event(killerid, 5, 1);   // level task: war kills
    return 1;
}

stock RW_Finish(bool:cancelled)
{
    new type = RW_Type, joined = 0;
    foreach(new i : Player) if(RW_Joined[i]) joined++;
    if(!RW_Winner && !cancelled)
    {
        new maxs = (type == RW_SVC) ? 2 : MAX_FAMILY, best = 0;
        for(new s = 1; s <= maxs; s++) if(RW_Score[s] > 0 && (best == 0 || RW_Score[s] > RW_Score[best])) best = s;
        // a draw at the top = no winner
        for(new s = 1; s <= maxs; s++) if(best && s != best && RW_Score[s] == RW_Score[best]) best = 0;
        RW_Winner = best;
    }
    new msg[180], nm[32];
    if(cancelled || joined == 0 || RW_Winner == 0)
    {
        format(msg, sizeof(msg), "{FF2D55}[EVENT] {FFFFFF}%s has ended and was cancelled: %s.", RW_Name[type], cancelled ? ("stopped by an admin") : (joined == 0 ? ("nobody joined") : ("no winner")));
        SendClientMessageToAll(-1, msg);
    }
    else
    {
        RW_SideName(RW_Winner, nm);
        format(msg, sizeof(msg), "{FF2D55}[EVENT] {FFFFFF}%s has ended. Winner: {3DDC84}%s{FFFFFF} (%d kills). Congratulations!", RW_Name[type], nm, RW_Score[RW_Winner]);
        SendClientMessageToAll(-1, msg);
        // rewards
        new cash = (type == RW_SVC) ? 30000 : ((type == RW_VAN) ? 20000 : 25000);
        foreach(new i : Player)
        {
            if(!RW_Joined[i] || RW_Side(i, type) != RW_Winner) continue;
            GiveMoney(i, cash);
            new r[96];
            format(r, sizeof(r), "You won the %s: +$%d", RW_Name[type], cash);
            RazxHud_Ticket(i, "money", "Victory", r);
        }
        if(type != RW_SVC && RW_Winner > 0 && RW_Winner <= MAX_FAMILY)
        {
            new f = RW_Winner - 1, add = (type == RW_VAN) ? 40 : 30, q[128];
            family_info[f][f_rating] += add;
            format(q, sizeof(q), "UPDATE `family_system` SET `fam_rating` = '%d' WHERE `fam_id` = '%d' LIMIT 1", family_info[f][f_rating], RW_Winner);
            mysql_tquery(connects, q, "", "");
        }
    }
    // clean up
    foreach(new i : Player)
    {
        if(RW_PanelOn[i]) RW_HidePanel(i);
        if(RW_Zone != -1) GangZoneHideForPlayer(i, RW_Zone);
        if(type == RW_VAN) RemovePlayerMapIcon(i, 77);
    }
    if(RW_Zone != -1) { GangZoneDestroy(RW_Zone); RW_Zone = -1; }
    if(RW_Icon != -1) { DestroyDynamicMapIcon(RW_Icon); RW_Icon = -1; }
    if(RW_Van != INVALID_VEHICLE_ID) { DestroyVehicle(RW_Van); RW_Van = INVALID_VEHICLE_ID; }
    RW_Type = RW_NONE;
    return 1;
}

stock RW_OnDisconnect(playerid)
{
    RW_Joined[playerid] = false; RW_Kills[playerid] = 0; RW_PanelOn[playerid] = false; RW_Warned[playerid] = false;
    return 1;
}

// /wars - schedule for players
cmd:wars(playerid, params[])
{
    new body[700], line[96], h, m, key;
    RW_IstNow(h, m, key);
    format(body, sizeof(body), "{A3A1B0}India time now: {FFFFFF}%02d:%02d\n\n", h, m);
    for(new i = 0; i < sizeof(RW_Sched); i++)
    {
        format(line, sizeof(line), "{FFC23D}%02d:%02d  {FFFFFF}%s  {A3A1B0}(15 min)\n", RW_Sched[i][rws_h], RW_Sched[i][rws_m], RW_Name[RW_Sched[i][rws_type]]);
        strcat(body, line);
    }
    strcat(body, "\n{A3A1B0}Family War / Van War: family members. State vs Crime: faction members.\nGo into the red zone to join. Kills in the zone count for your side.");
    if(RW_Type != RW_NONE)
    {
        format(line, sizeof(line), "\n\n{FF2D55}NOW: %s near %s", RW_Name[RW_Type], RW_SpotName[RW_Spot]);
        strcat(body, line);
    }
    return ShowPlayerDialog(playerid, 0, DIALOG_STYLE_MSGBOX, "{FF2D55}Razx {FFFFFF}| Wars", body, "OK", "");
}

cmd:war(playerid, params[])
{
    if(PI[playerid][pAdmin] < 5 || !dostup[playerid]) return 1;
    new act[8], t;
    if(sscanf(params, "s[8]D(0)", act, t)) return SendClientMessage(playerid, -1, "/war start 1-3 (1 family, 2 state vs crime, 3 van) | /war stop");
    if(!strcmp(act, "start", true))
    {
        if(t < 1 || t > 3) return SendClientMessage(playerid, -1, "/war start 1-3");
        if(RW_Type != RW_NONE) return SendClientMessage(playerid, -1, "A war is already running.");
        RW_Start(t);
        return 1;
    }
    if(!strcmp(act, "stop", true)) { if(RW_Type != RW_NONE) RW_Finish(true); return 1; }
    return 1;
}

stock RW_AddSpot(playerid, type, const params[])
{
    if(PI[playerid][pAdmin] < 5 || !dostup[playerid]) return 1;
    if(isnull(params) || strlen(params) > 23) return SendMes(playerid, -1, "Use: /%s <place name> (stand at the place)", type == RW_FAMILY ? ("fwcord") : (type == RW_SVC ? ("svccord") : ("vwcord")));
    if(GetPlayerInterior(playerid) != 0 || GetPlayerVirtualWorld(playerid) != 0) return SendClientMessage(playerid, -1, "Stand outside (interior 0, world 0).");
    new Float:x, Float:y, Float:z, q[220];
    GetPlayerPos(playerid, x, y, z);
    mysql_format(connects, q, sizeof(q), "INSERT INTO `razx_warspot` (`type`,`name`,`x`,`y`,`z`) VALUES (%d,'%e',%f,%f,%f)", type, params, x, y, z);
    mysql_tquery(connects, q, "", "");
    RW_Reload();
    SendMes(playerid, 0x3DDC84FF, "[War] %s place \"%s\" added: %.2f, %.2f, %.2f (zone %d x %d m)", RW_Name[type], params, x, y, z, floatround(RW_ZONE_HALF * 2), floatround(RW_ZONE_HALF * 2));
    return 1;
}

cmd:fwcord(playerid, params[]) return RW_AddSpot(playerid, RW_FAMILY, params);
cmd:svccord(playerid, params[]) return RW_AddSpot(playerid, RW_SVC, params);
cmd:stogcord(playerid, params[]) return RW_AddSpot(playerid, RW_SVC, params);
cmd:vwcord(playerid, params[]) return RW_AddSpot(playerid, RW_VAN, params);

cmd:getcord(playerid, params[])
{
    if(PI[playerid][pAdmin] < 1 || !dostup[playerid]) return 1;
    new Float:x, Float:y, Float:z, Float:a;
    if(IsPlayerInAnyVehicle(playerid)) { GetVehiclePos(GetPlayerVehicleID(playerid), x, y, z); GetVehicleZAngle(GetPlayerVehicleID(playerid), a); }
    else { GetPlayerPos(playerid, x, y, z); GetPlayerFacingAngle(playerid, a); }
    SendMes(playerid, 0xFFC23DFF, "[Coords] %.4f, %.4f, %.4f, %.4f  | interior %d | world %d", x, y, z, a, GetPlayerInterior(playerid), GetPlayerVirtualWorld(playerid));
    return 1;
}

cmd:warspot(playerid, params[])
{
    if(PI[playerid][pAdmin] < 5 || !dostup[playerid]) return 1;
    new act[8], rest[24];
    if(sscanf(params, "s[8]S()[24]", act, rest)) return SendClientMessage(playerid, -1, "/warspot list | del <number>   (add: /fwcord /svccord /vwcord)");
    if(!strcmp(act, "list", true))
    {
        new body[2200], line[80];
        static const tn[4][] = {"default", "Family War", "State vs Crime", "Van War"};
        for(new i = 0; i < RW_SpotCount; i++)
        {
            format(line, sizeof(line), "%d. [%s] %s\n", i + 1, tn[RW_SpotType[i]], RW_SpotName[i]);
            strcat(body, line);
        }
        strcat(body, "\n{A3A1B0}A war type without own places uses the default ones.");
        return ShowPlayerDialog(playerid, 0, DIALOG_STYLE_MSGBOX, "War places", body, "OK", "");
    }
    if(!strcmp(act, "del", true))
    {
        new n = strval(rest) - 1;
        if(n < 0 || n >= RW_SpotCount || !RW_SpotDb[n]) return SendClientMessage(playerid, -1, "Only your own places can be deleted (see /warspot list).");
        new q[96];
        mysql_format(connects, q, sizeof(q), "DELETE FROM `razx_warspot` WHERE `id` = %d", RW_SpotDb[n]);
        mysql_tquery(connects, q, "", "");
        RW_Reload();
        return SendClientMessage(playerid, 0x3DDC84FF, "War place deleted.");
    }
    return 1;
}
