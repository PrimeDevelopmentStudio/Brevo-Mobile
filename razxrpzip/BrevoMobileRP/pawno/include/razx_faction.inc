// ======================================================================================
//  Brevo Mobile RP - faction rights (leader control)
//    * rights per rank (1..15): invite, kick, promote/demote, warn, warehouse open/close,
//      offline members, announcements, faction vehicles
//    * minimum rank per faction vehicle model
//    * warehouse open / closed (closed: only ranks with the warehouse right can take weapons)
//  Saved in MySQL (tables are created automatically). Changes apply at once.
//  Phone: /razxlead ranks sends P (rights), V (vehicles), W (warehouse), M (my rights) lines on 31008.
// ======================================================================================
#if defined _razx_faction_included
    #endinput
#endif
#define _razx_faction_included

#define RF_INVITE    0
#define RF_KICK      1
#define RF_RANK      2
#define RF_WARN      3
#define RF_WH        4
#define RF_OFFLINE   5
#define RF_ANNOUNCE  6
#define RF_VEHICLES  7
#define RF_COUNT     8

#define RF_MAXFRAC   29
#define RF_MAXVEH    16

static const RF_RightName[RF_COUNT][] = {"Invite", "Kick", "Promote / demote", "Warn", "Warehouse open / close", "Offline members", "Announcements", "Faction vehicles"};

static RF_Mask[RF_MAXFRAC][16];        // [faction][rank] rights bits, -1 = default
static bool:RF_WhOpen[RF_MAXFRAC] = {true, ...};
static RF_VModel[RF_MAXFRAC][RF_MAXVEH], RF_VMin[RF_MAXFRAC][RF_MAXVEH], RF_VCount[RF_MAXFRAC];

// ------------------------------------------------------------------ vehicle type -> faction
stock bool:RF_VehOf(type, member)
{
    switch(type)
    {
        case VEHICLE_ACTION_TYPE_MEDIC_LS: return member == 4;
        case VEHICLE_ACTION_TYPE_CALLIGULA: return member == 28;
        case VEHICLE_ACTION_TYPE_4DRAGON: return member == 27;
        case VEHICLE_ACTION_TYPE_MVD, VEHICLE_ACTION_TYPE_LSPD: return member == 1;
        case VEHICLE_ACTION_TYPE_RM: return member == 14;
        case VEHICLE_ACTION_TYPE_LCN_MAFIA: return member == 5;
        case VEHICLE_ACTION_TYPE_HITCAR: return member == 23;
        case VEHICLE_ACTION_TYPE_AP: return member == 26;
        case VEHICLE_ACTION_TYPE_STREET: return member == 24;
        case VEHICLE_ACTION_TYPE_GIBDD: return member == 10;
        case VEHICLE_ACTION_TYPE_NEWS: return member == 16;
        case VEHICLE_ACTION_TYPE_MAYOR: return member == 7;
        case VEHICLE_ACTION_TYPE_LIC: return member == 11;
        case VEHICLE_ACTION_TYPE_YAKUDZA: return member == 6;
        case VEHICLE_ACTION_TYPE_FBI: return member == 2;
        case VEHICLE_ACTION_TYPE_SWAT: return member == 25;
        case VEHICLE_ACTION_TYPE_ARMY: return member == 3 || member == 19;
    }
    return false;
}

// ------------------------------------------------------------------ rights
stock RF_DefaultMask(member, rank)
{
    new m = 0;
    for(new r = 0; r < 4; r++) if(rank >= Razx_FracPerm(member, r)) m |= (1 << r);
    if(rank >= Razx_FracPerm(member, 1)) m |= (1 << RF_WH);
    if(rank >= Razx_FracPerm(member, 2)) m |= (1 << RF_ANNOUNCE);
    m |= (1 << RF_VEHICLES);
    return m;
}

stock RF_GetMask(member, rank)
{
    if(member < 1 || member >= RF_MAXFRAC || rank < 1 || rank > 15) return 0;
    if(RF_Mask[member][rank] == -1) return RF_DefaultMask(member, rank);
    return RF_Mask[member][rank];
}

stock bool:RF_Can(playerid, right)
{
    new member = PI[playerid][pMember];
    if(member < 1) return false;
    if(PI[playerid][pLeader] > 0) return true;
    return (RF_GetMask(member, PI[playerid][pRank]) & (1 << right)) != 0;
}

stock RF_NoRight(playerid, right)
{
    new s[128];
    format(s, sizeof(s), "{FF2D55}[Faction] {FFFFFF}You don't have the right \"%s\". Ask your leader.", RF_RightName[right]);
    return SendClientMessage(playerid, -1, s);
}

// ------------------------------------------------------------------ init / load
stock RF_Init()
{
    for(new f = 0; f < RF_MAXFRAC; f++) for(new r = 0; r < 16; r++) RF_Mask[f][r] = -1;
    mysql_tquery(connects, "CREATE TABLE IF NOT EXISTS `razx_frights` (`frac` INT NOT NULL, `rank` INT NOT NULL, `mask` INT NOT NULL, PRIMARY KEY (`frac`,`rank`))", "", "");
    mysql_tquery(connects, "CREATE TABLE IF NOT EXISTS `razx_fveh` (`frac` INT NOT NULL, `model` INT NOT NULL, `minrank` INT NOT NULL, PRIMARY KEY (`frac`,`model`))", "", "");
    mysql_tquery(connects, "CREATE TABLE IF NOT EXISTS `razx_fstate` (`frac` INT NOT NULL PRIMARY KEY, `wh` INT NOT NULL DEFAULT 1)", "", "");
    mysql_tquery(connects, "SELECT `frac`,`rank`,`mask` FROM `razx_frights`", "RF_OnRights", "");
    mysql_tquery(connects, "SELECT `frac`,`wh` FROM `razx_fstate`", "RF_OnState", "");
    SetTimer("RF_ScanVehicles", 8000, false);       // after the gamemode created its vehicles
    return 1;
}

forward RF_OnRights();
public RF_OnRights()
{
    new rows, fields;
    cache_get_data(rows, fields);
    for(new i = 0; i < rows; i++)
    {
        new f = cache_get_row_int(i, 0, connects), r = cache_get_row_int(i, 1, connects);
        if(f > 0 && f < RF_MAXFRAC && r >= 1 && r <= 15) RF_Mask[f][r] = cache_get_row_int(i, 2, connects);
    }
    return 1;
}

forward RF_OnState();
public RF_OnState()
{
    new rows, fields;
    cache_get_data(rows, fields);
    for(new i = 0; i < rows; i++)
    {
        new f = cache_get_row_int(i, 0, connects);
        if(f > 0 && f < RF_MAXFRAC) RF_WhOpen[f] = cache_get_row_int(i, 1, connects) != 0;
    }
    return 1;
}

// collects the vehicle models of every faction, then loads the saved minimum ranks
forward RF_ScanVehicles();
public RF_ScanVehicles()
{
    for(new f = 0; f < RF_MAXFRAC; f++) RF_VCount[f] = 0;
    for(new v = 1; v < MAX_VEHICLES; v++)
    {
        if(!GetVehicleModel(v)) continue;
        new type = GetVehicleData(v, V_ACTION_TYPE), model = GetVehicleModel(v);
        for(new f = 1; f < RF_MAXFRAC; f++)
        {
            if(!RF_VehOf(type, f)) continue;
            new found = 0;
            for(new k = 0; k < RF_VCount[f]; k++) if(RF_VModel[f][k] == model) { found = 1; break; }
            if(!found && RF_VCount[f] < RF_MAXVEH)
            {
                RF_VModel[f][RF_VCount[f]] = model;
                RF_VMin[f][RF_VCount[f]] = 1;
                RF_VCount[f]++;
            }
        }
    }
    mysql_tquery(connects, "SELECT `frac`,`model`,`minrank` FROM `razx_fveh`", "RF_OnVeh", "");
    return 1;
}

forward RF_OnVeh();
public RF_OnVeh()
{
    new rows, fields;
    cache_get_data(rows, fields);
    for(new i = 0; i < rows; i++)
    {
        new f = cache_get_row_int(i, 0, connects), m = cache_get_row_int(i, 1, connects);
        if(f < 1 || f >= RF_MAXFRAC) continue;
        for(new k = 0; k < RF_VCount[f]; k++) if(RF_VModel[f][k] == m) RF_VMin[f][k] = cache_get_row_int(i, 2, connects);
    }
    return 1;
}

stock RF_VehMinRank(member, model)
{
    if(member < 1 || member >= RF_MAXFRAC) return 1;
    for(new k = 0; k < RF_VCount[member]; k++) if(RF_VModel[member][k] == model) return RF_VMin[member][k];
    return 1;
}

// called when a player becomes the driver (after the gamemode's own faction check)
stock RF_OnDriver(playerid, vehicleid)
{
    SetTimerEx("RF_CheckDriver", 400, false, "dd", playerid, vehicleid);
    return 1;
}

forward RF_CheckDriver(playerid, vehicleid);
public RF_CheckDriver(playerid, vehicleid)
{
    if(!IsPlayerConnected(playerid) || GetPlayerVehicleID(playerid) != vehicleid || GetPlayerState(playerid) != PLAYER_STATE_DRIVER) return 1;
    new member = PI[playerid][pMember];
    if(member < 1 || PI[playerid][pLeader] > 0) return 1;
    if(!RF_VehOf(GetVehicleData(vehicleid, V_ACTION_TYPE), member)) return 1;
    if(!RF_Can(playerid, RF_VEHICLES)) { RemovePlayerFromVehicle(playerid); return RF_NoRight(playerid, RF_VEHICLES); }
    new need = RF_VehMinRank(member, GetVehicleModel(vehicleid));
    if(PI[playerid][pRank] < need)
    {
        RemovePlayerFromVehicle(playerid);
        new s[128];
        format(s, sizeof(s), "{FF2D55}[Faction] {FFFFFF}This vehicle is for rank %d and above (set by your leader).", need);
        SendClientMessage(playerid, -1, s);
    }
    return 1;
}

// warehouse: called before the warehouse weapon dialogs are handled. 0 = blocked
stock RF_WarehouseAllowed(playerid)
{
    new member = PI[playerid][pMember];
    if(member < 1 || member >= RF_MAXFRAC) return 1;
    if(RF_WhOpen[member]) return 1;
    if(RF_Can(playerid, RF_WH)) return 1;
    SendClientMessage(playerid, -1, "{FF2D55}[Faction] {FFFFFF}The warehouse is closed by the leadership.");
    return 0;
}

// ------------------------------------------------------------------ data for the phone (added to 31008)
stock RF_AppendData(playerid, out[], size)
{
    new member = PI[playerid][pMember], line[96];
    if(member < 1 || member >= RF_MAXFRAC) return 1;
    format(line, sizeof(line), "M|%d|%d|%d\n", PI[playerid][pLeader] > 0 ? 255 : RF_GetMask(member, PI[playerid][pRank]), RF_WhOpen[member] ? 1 : 0, PI[playerid][pRank]);
    strcat(out, line, size);
    if(PI[playerid][pLeader] < 1) return 1;
    for(new r = 1; r <= RazxLead_MaxRank(member); r++)
    {
        format(line, sizeof(line), "P|%d|%d\n", r, RF_GetMask(member, r));
        strcat(out, line, size);
    }
    for(new k = 0; k < RF_VCount[member]; k++)
    {
        format(line, sizeof(line), "V|%d|%d|%d\n", RF_VModel[member][k], RF_VMin[member][k], k);
        strcat(out, line, size);
    }
    return 1;
}

// ------------------------------------------------------------------ actions (/razxlead ...)
// right <rank> <bit> <0|1>, veh <model> <minrank>, wh, rname <rank> <name>
stock RF_LeadAction(playerid, const act[], const rest[])
{
    new member = PI[playerid][pMember];
    if(!strcmp(act, "wh", true))
    {
        if(!RF_Can(playerid, RF_WH)) return RF_NoRight(playerid, RF_WH), 1;
        RF_WhOpen[member] = !RF_WhOpen[member];
        new q[160], org[40], s[144];
        mysql_format(connects, q, sizeof(q), "INSERT INTO `razx_fstate` (`frac`,`wh`) VALUES (%d,%d) ON DUPLICATE KEY UPDATE `wh` = %d", member, RF_WhOpen[member] ? 1 : 0, RF_WhOpen[member] ? 1 : 0);
        mysql_tquery(connects, q, "", "");
        Razx_OrgName(member, org, sizeof(org));
        format(s, sizeof(s), "{FF2D55}[%s] {FFFFFF}%s %s the warehouse.", org, PI[playerid][pNames], RF_WhOpen[member] ? "opened" : "closed");
        foreach(new i : Player) if(PI[i][pMember] == member) SendClientMessage(i, -1, s);
        RazxLead_SendRanks(playerid);
        return 1;
    }
    if(PI[playerid][pLeader] < 1) return 0;
    if(!strcmp(act, "right", true))
    {
        new rank, bit, on;
        if(sscanf(rest, "ddd", rank, bit, on) || rank < 1 || rank > RazxLead_MaxRank(member) || bit < 0 || bit >= RF_COUNT) return 1;
        new m = RF_GetMask(member, rank);
        if(on) m |= (1 << bit); else m &= ~(1 << bit);
        RF_Mask[member][rank] = m;
        new q[160];
        mysql_format(connects, q, sizeof(q), "INSERT INTO `razx_frights` (`frac`,`rank`,`mask`) VALUES (%d,%d,%d) ON DUPLICATE KEY UPDATE `mask` = %d", member, rank, m, m);
        mysql_tquery(connects, q, "", "");
        // members of this rank see their new rights at once
        foreach(new i : Player)
        {
            if(PI[i][pMember] != member || PI[i][pRank] != rank || i == playerid) continue;
            new s[128];
            format(s, sizeof(s), "{FF2D55}[Faction] {FFFFFF}Your leader %s the right \"%s\" for your rank.", on ? "gave you" : "removed", RF_RightName[bit]);
            SendClientMessage(i, -1, s);
            RazxLead_SendRanks(i);
        }
        RazxLead_SendRanks(playerid);
        return 1;
    }
    if(!strcmp(act, "veh", true))
    {
        new model, minr;
        if(sscanf(rest, "dd", model, minr) || minr < 1 || minr > RazxLead_MaxRank(member)) return 1;
        for(new k = 0; k < RF_VCount[member]; k++)
        {
            if(RF_VModel[member][k] != model) continue;
            RF_VMin[member][k] = minr;
            new q[160];
            mysql_format(connects, q, sizeof(q), "INSERT INTO `razx_fveh` (`frac`,`model`,`minrank`) VALUES (%d,%d,%d) ON DUPLICATE KEY UPDATE `minrank` = %d", member, model, minr, minr);
            mysql_tquery(connects, q, "", "");
        }
        RazxLead_SendRanks(playerid);
        return 1;
    }
    if(!strcmp(act, "rname", true))
    {
        new rank, nm[40];
        if(sscanf(rest, "ds[40]", rank, nm) || rank < 1 || rank > RazxLead_MaxRank(member)) return 1;
        for(new c = 0; nm[c]; c++) if(nm[c] == '|' || nm[c] == '%' || nm[c] == '\\') nm[c] = ' ';
        SetPVarInt(playerid, "edit_rank", rank - 1);
        CallLocalFunction("OnDialogResponse", "iiiis", playerid, 9395, 1, 0, nm);
        RazxLead_SendRanks(playerid);
        return 1;
    }
    return 0;
}

// /frights - the same control as the phone, with dialogs (leader)
#define RF_DLG_RANK   31745
#define RF_DLG_RIGHT  31746

cmd:frights(playerid, params[])
{
    if(PI[playerid][pLeader] < 1) return SendClientMessage(playerid, COLOR_GREY, "Only for faction leaders.");
    new member = PI[playerid][pMember], body[800], nm[40], line[80];
    for(new r = 1; r <= RazxLead_MaxRank(member); r++)
    {
        Razx_RankName(member, r, nm, sizeof(nm));
        format(line, sizeof(line), "%d. %s\n", r, nm);
        strcat(body, line);
    }
    return ShowPlayerDialog(playerid, RF_DLG_RANK, DIALOG_STYLE_LIST, "{FF2D55}Rights {FFFFFF}| choose a rank", body, "Next", "Close");
}

stock RF_ShowRank(playerid, rank)
{
    new member = PI[playerid][pMember], m = RF_GetMask(member, rank), body[600], line[80];
    for(new b = 0; b < RF_COUNT; b++)
    {
        format(line, sizeof(line), "%s%s\t%s\n", (m & (1 << b)) ? "{3DDC84}" : "{9CA3AF}", RF_RightName[b], (m & (1 << b)) ? "ON" : "off");
        strcat(body, line);
    }
    SetPVarInt(playerid, "RF_Rank", rank);
    new t[64];
    format(t, sizeof(t), "{FF2D55}Rights {FFFFFF}| rank %d", rank);
    return ShowPlayerDialog(playerid, RF_DLG_RIGHT, DIALOG_STYLE_TABLIST, t, body, "Switch", "Back");
}

stock RF_OnDialog(playerid, dialogid, response, listitem)
{
    switch(dialogid)
    {
        case RF_DLG_RANK: if(response) RF_ShowRank(playerid, listitem + 1);
        case RF_DLG_RIGHT:
        {
            if(!response) return PC_EmulateCommand(playerid, "/frights");
            new rank = GetPVarInt(playerid, "RF_Rank"), m = RF_GetMask(PI[playerid][pMember], rank), a[24];
            format(a, sizeof(a), "%d %d %d", rank, listitem, (m & (1 << listitem)) ? 0 : 1);
            RF_LeadAction(playerid, "right", a);
            RF_ShowRank(playerid, rank);
        }
    }
    return 1;
}
