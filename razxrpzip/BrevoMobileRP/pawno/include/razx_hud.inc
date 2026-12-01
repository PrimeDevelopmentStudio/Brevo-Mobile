#include <sampvoice>

// ======================================================================================
// Brevo Mobile RP - data for the Razx HUD, main menu and phone of the Android client.
//
// Small live messages go as a chat line the client hides (max 144 chars):
//   ~em~ui|on|online|max               players online (status strip)
//   ~em~ui|tk|type|title|text          notification card. type: pay, rep, want, money, info
//   ~em~ui|job|title|line|percent      job card            ~em~ui|jobx   hide job card
//   ~em~ui|open|tab                    open the main menu on a tab
//
// Big data goes over the dialog bridge (caption "EM", the client never shows it as a dialog):
//   31000 profile, 31001 organization, 31002..31005 family (already in brp.pwn)
//   31006 Razx statistics + inventory (this file):
//     S|name|id|level|exp|expNeed|hours|cash|bank|euro|phoneNo|sex|age|job|org|rank|rankNo|family|warns|orgWarns|kills|house|apartment|vip|leader
//     K|skill name|0..100          L|licence name|0/1          D|YYYY-MM-DD|minutes          I|item|count|command
//
// Commands used by the client (everything is checked here):
//   /razxui stats              statistics + inventory (31006)
//   /razxroute house|fam|off   GPS route to your house / family house, or remove it
// ======================================================================================

#define RAZX_UI_STATS      31006
#define RAZX_ROUTE_CP      1

new RazxOnlineMin[MAX_PLAYERS];
new RazxLastBank[MAX_PLAYERS] = {-1, ...};
new SV_DLSTREAM:RazxVoice[MAX_PLAYERS] = {SV_NULL, ...};

stock RazxHud_Init()
{
    mysql_tquery(connects, "CREATE TABLE IF NOT EXISTS `razx_online` (\
`pid` INT NOT NULL, `day` DATE NOT NULL, `minutes` INT NOT NULL DEFAULT 0, PRIMARY KEY (`pid`, `day`))", "", "");
    SetTimer("RazxHud_MinuteTick", 60000, true);
    SetTimer("RazxHud_SecondTick", 1000, true);
    return 1;
}

stock RazxHud_Reset(playerid)
{
    RazxOnlineMin[playerid] = 0;
    RazxLastBank[playerid] = -1;
    DeletePVar(playerid, "RazxVoiceMuted");
    RazxVoice_Connect(playerid);
    return 1;
}

stock RazxHud_Clean(dest[], const src[], size = sizeof(dest))
{
    format(dest, size, "%s", src);
    for(new i = 0; dest[i] != EOS; i++) if(dest[i] == '|' || dest[i] == '\n' || dest[i] == '\r' || dest[i] == '~') dest[i] = ' ';
    return 1;
}

stock RazxHud_Line(playerid, const text[])
{
    new out[150];
    format(out, sizeof(out), "~em~ui|%s", text);
    SendClientMessage(playerid, -1, out);
    return 1;
}

stock RazxHud_Ticket(playerid, const type[], const title[], const text[])
{
    new t[40], x[90], out[150];
    RazxHud_Clean(t, title);
    RazxHud_Clean(x, text);
    format(out, sizeof(out), "~em~ui|tk|%s|%s|%s", type, t, x);
    SendClientMessage(playerid, -1, out);
    return 1;
}

stock RazxHud_Online(playerid)
{
    new out[48];
    format(out, sizeof(out), "~em~ui|on|%d|%d", Iter_Count(Player), GetMaxPlayers());
    SendClientMessage(playerid, -1, out);
    return 1;
}

stock RazxHud_Flush(playerid)
{
    if(RazxOnlineMin[playerid] <= 0 || PI[playerid][pID] <= 0) return 1;
    new q[180];
    mysql_format(connects, q, sizeof(q), "INSERT INTO `razx_online` (`pid`, `day`, `minutes`) VALUES (%d, CURDATE(), %d) ON DUPLICATE KEY UPDATE `minutes` = `minutes` + %d",
        PI[playerid][pID], RazxOnlineMin[playerid], RazxOnlineMin[playerid]);
    mysql_tquery(connects, q, "", "");
    RazxOnlineMin[playerid] = 0;
    return 1;
}

// called from OnPlayerDisconnect
stock RazxHud_OnDisconnect(playerid)
{
    if(gPlayerLogged[playerid]) RazxHud_Flush(playerid);
    RazxOnlineMin[playerid] = 0;
    RazxVoice_Disconnect(playerid);
    RazxAZ_OnDisconnect(playerid);
    return 1;
}

forward RazxHud_MinuteTick();
public RazxHud_MinuteTick()
{
    static ticks;
    ticks++;
    new out[48];
    format(out, sizeof(out), "~em~ui|on|%d|%d", Iter_Count(Player), GetMaxPlayers());
    foreach(new i : Player)
    {
        if(!gPlayerLogged[i]) continue;
        RazxOnlineMin[i]++;
        if(RazxOnlineMin[i] >= 5) RazxHud_Flush(i);
        SendClientMessage(i, -1, out);
    }
    return 1;
}

// PayDay(): a card with the new bank balance for every player
forward RazxHud_PayDayTicket();
public RazxHud_PayDayTicket()
{
    new text[90];
    foreach(new i : Player)
    {
        if(!gPlayerLogged[i]) continue;
        format(text, sizeof(text), "Bank: $%d - played hours: %d", PI[i][pBank], PI[i][pPayDayHad]);
        RazxHud_Ticket(i, "pay", "PayDay", text);
    }
    return 1;
}

// ----------------------------------------------------------------------------- /razxui
cmd:razxui(playerid, params[])
{
    if(!gPlayerLogged[playerid]) return 1;
    if(!strcmp(params, "stats", true) || isnull(params))
    {
        RazxHud_Flush(playerid);
        new q[200];
        mysql_format(connects, q, sizeof(q), "SELECT `day`, `minutes` FROM `razx_online` WHERE `pid` = %d AND `day` >= CURDATE() - INTERVAL 6 DAY ORDER BY `day`", PI[playerid][pID]);
        mysql_tquery(connects, q, "RazxHud_OnStats", "d", playerid);
        return 1;
    }
    if(!strcmp(params, "online", true)) return RazxHud_Online(playerid);
    if(!strcmp(params, "ranks", true)) return RazxLead_SendRanks(playerid);
    if(!strcmp(params, "admins", true))
    {
        if(PI[playerid][pAdmin] < 1) return 1;     // only admins get the admin team data
        mysql_tquery(connects, "SELECT COUNT(*) AS `n` FROM `razx_reports` WHERE `status` <= 1", "RazxHud_OnAdmins", "d", playerid);
        return 1;
    }
    return 1;
}

forward RazxHud_OnStats(playerid);
public RazxHud_OnStats(playerid)
{
    if(!IsPlayerConnected(playerid) || !gPlayerLogged[playerid]) return 1;
    new out[2600], line[160], org[40], rank[40], fam[40], job[32], day[16];
    new member = PI[playerid][pMember];
    if(member > 0)
    {
        Razx_OrgName(member, org, sizeof(org));
        Razx_RankName(member, PI[playerid][pRank], rank, sizeof(rank));
        RazxHud_Clean(org, org);
        RazxHud_Clean(rank, rank);
    }
    if(player_family[playerid] > 0) RazxHud_Clean(fam, family_info[player_family[playerid] - 1][f_name]);
    if(PI[playerid][pJob] > 0) RazxHud_Clean(job, GetPlayerJobName(PI[playerid][pJob]));
    new house = Razx_HouseOf(playerid);
    new otype[12];
    Razx_OrgType(PI[playerid][pMember], otype, sizeof(otype));
    format(out, sizeof(out), "S|%s|%d|%d|%d|%d|%d|%d|%d|%d|%d|%d|%d|%s|%s|%s|%d|%s|%d|%d|%d|%d|%d|%d|%d|%d|%d|%s\n",
        PI[playerid][pNames], playerid, PI[playerid][pLevel], PI[playerid][pExp], (PI[playerid][pLevel] + 1) * levelexp,
        PI[playerid][pPayDayHad], PI[playerid][pCash], PI[playerid][pBank], PI[playerid][pEvro], PI[playerid][pPnumber],
        PI[playerid][pSex], PI[playerid][pAge], job, org, rank, PI[playerid][pRank], fam, PI[playerid][pWarns],
        PI[playerid][pVigs], PI[playerid][pKills], (house == -1) ? -1 : house, PI[playerid][APARTMENT], PI[playerid][pDonateRank],
        (PI[playerid][pLeader] > 0) ? 1 : 0, PI[playerid][pAdmin], dostup[playerid] ? 1 : 0, otype);

    format(line, sizeof(line), "K|Pistol|%d\nK|Desert Eagle|%d\nK|Shotgun|%d\nK|MP5|%d\nK|AK-47|%d\nK|M4|%d\n",
        PI[playerid][pSDPistol], PI[playerid][pDesertEagle], PI[playerid][pShotGun], PI[playerid][pMP5], PI[playerid][pAK47], PI[playerid][pM4]);
    strcat(out, line);
    format(line, sizeof(line), "L|Driving|%d\nL|Flying|%d\nL|Boat|%d\nL|Fishing|%d\nL|Weapon|%d\nL|Medical card|%d\n",
        PI[playerid][pVodPrava] > 0, PI[playerid][pFlyLic] > 0, PI[playerid][pBoatLic] > 0, PI[playerid][pFishLic] > 0, PI[playerid][pGunLic] > 0, PI[playerid][pMedCard] > 0);
    strcat(out, line);

    new rows, fields;
    cache_get_data(rows, fields);
    for(new r = 0; r < rows && r < 7; r++)
    {
        cache_get_field_content(r, "day", day, connects, sizeof(day));
        format(line, sizeof(line), "D|%s|%d\n", day, cache_get_field_content_int(r, "minutes", connects));
        strcat(out, line);
    }

    // inventory: what the character carries
    new drugs = 0;
    for(new d = 0; d < 7; d++) drugs += PI[playerid][p_drugs][d];
    if(PI[playerid][pEvro] > 0) { format(line, sizeof(line), "I|Euro|%d|\n", PI[playerid][pEvro]); strcat(out, line); }
    if(PI[playerid][pMats] > 0) { format(line, sizeof(line), "I|Materials|%d|\n", PI[playerid][pMats]); strcat(out, line); }
    if(drugs > 0) { format(line, sizeof(line), "I|Drugs (g)|%d|/drugs\n", drugs); strcat(out, line); }
    if(PI[playerid][Texts][2]) { format(line, sizeof(line), "I|Mask|1|/mask\n"); strcat(out, line); }
    if(PI[playerid][pVerevka] > 0) { format(line, sizeof(line), "I|Rope|%d|\n", PI[playerid][pVerevka]); strcat(out, line); }
    if(PI[playerid][pPnumber] > 0) { format(line, sizeof(line), "I|Phone|1|\n"); strcat(out, line); }
    if(PI[playerid][pMedCard] > 0) { format(line, sizeof(line), "I|Medical card|1|\n"); strcat(out, line); }

    RL_AppendData(playerid, out, sizeof(out));   // level + tasks (razx_levels)
    ShowPlayerDialog(playerid, RAZX_UI_STATS, DIALOG_STYLE_MSGBOX, "EM", out, "", "");
    return 1;
}

// admin team (phone app, admins only): dialog 31007
//   H|myLevel|loggedIn|openReports      A|name|id|level|loggedIn|inAdminZone
forward RazxHud_OnAdmins(playerid);
public RazxHud_OnAdmins(playerid)
{
    if(!IsPlayerConnected(playerid) || PI[playerid][pAdmin] < 1) return 1;
    new rows, fields, out[1800], line[80];
    cache_get_data(rows, fields);
    new open = rows ? cache_get_field_content_int(0, "n", connects) : 0;
    format(out, sizeof(out), "H|%d|%d|%d\n", PI[playerid][pAdmin], dostup[playerid] ? 1 : 0, open);
    foreach(new i : Player)
    {
        if(PI[i][pAdmin] < 1 || !gPlayerLogged[i]) continue;
        format(line, sizeof(line), "A|%s|%d|%d|%d|%d\n", PI[i][pNames], i, PI[i][pAdmin], dostup[i] ? 1 : 0, RazxAZ_In[i] ? 1 : 0);
        if(strlen(out) + strlen(line) >= sizeof(out) - 1) break;
        strcat(out, line);
    }
    ShowPlayerDialog(playerid, 31007, DIALOG_STYLE_MSGBOX, "EM", out, "", "");
    return 1;
}

// ----------------------------------------------------------------------------- GPS routes
cmd:razxroute(playerid, params[])
{
    if(!gPlayerLogged[playerid]) return 1;
    if(!strcmp(params, "off", true))
    {
        DisablePlayerCheckpoint(playerid);
        DeletePVar(playerid, "RazxRoute");
        return 1;
    }
    new h = -1;
    if(!strcmp(params, "house", true))
    {
        h = Razx_HouseOf(playerid);
        if(h == -1) return SendClientMessage(playerid, -1, "{FF2D55}[Razx] {FFFFFF}You have no house.");
    }
    else if(!strcmp(params, "fam", true))
    {
        h = Razx_FamilyHouse(playerid);
        if(h == -2) return SendClientMessage(playerid, -1, "{FF2D55}[Razx] {FFFFFF}You are not in a family.");
        if(h < 0) return SendClientMessage(playerid, -1, "{FF2D55}[Razx] {FFFFFF}Your family has no house.");
    }
    else return SendClientMessage(playerid, -1, "{FF2D55}[Razx] {FFFFFF}Use: /razxroute house | fam | off");
    if(h < 0 || h >= MAX_HOUSES) return 1;
    DisablePlayerCheckpoint(playerid);
    SetPlayerCheckpoint(playerid, HouseInfo[h][hEntrancex], HouseInfo[h][hEntrancey], HouseInfo[h][hEntrancez], 3.0);
    SetPVarInt(playerid, "RazxRoute", 1);
    SendClientMessage(playerid, -1, "{FF2D55}[Razx] {FFFFFF}Route set. Follow the red marker on the map.");
    return 1;
}

// called from OnPlayerEnterCheckpoint: removes our route marker when reached
stock RazxHud_OnCheckpoint(playerid)
{
    if(!GetPVarInt(playerid, "RazxRoute")) return 0;
    DisablePlayerCheckpoint(playerid);
    DeletePVar(playerid, "RazxRoute");
    SendClientMessage(playerid, -1, "{FF2D55}[Razx] {FFFFFF}You have arrived.");
    return 1;
}

// ======================================================================================
// Live bank, weapon switch button, voice chat, EM toasts -> Razx cards
// ======================================================================================


forward RazxHud_SecondTick();
public RazxHud_SecondTick()
{
    new out[40];
    foreach(new i : Player)
    {
        if(!gPlayerLogged[i]) continue;
        if(RazxAZ_In[i]) RazxAZ_Safety(i);
        if(PI[i][pBank] == RazxLastBank[i]) continue;
        RazxLastBank[i] = PI[i][pBank];
        format(out, sizeof(out), "~em~ui|bk|%d", PI[i][pBank]);
        SendClientMessage(i, -1, out);
    }
    return 1;
}

// EM toasts / banners (old Endless channel) are shown as Razx cards
stock RazxHud_FromEM(playerid, channel, const text[])
{
    new p1 = strfind(text, "|");
    if(p1 == -1) return RazxHud_Ticket(playerid, "info", "Razx", text);
    new p2 = strfind(text, "|", false, p1 + 1);
    new a[64], b[100];
    strmid(a, text, 0, p1, sizeof(a));
    if(channel == 1)    // toast: type|seconds|text
    {
        if(p2 == -1) return 1;
        strmid(b, text, p2 + 1, strlen(text), sizeof(b));
        new type = strval(a);
        if(type == 2) return RazxHud_Ticket(playerid, "err", "Not done", b);
        if(type == 3) return RazxHud_Ticket(playerid, "ok", "Done", b);
        return RazxHud_Ticket(playerid, "info", "Info", b);
    }
    // banner: title|subtitle|seconds|kind
    strmid(b, text, p1 + 1, (p2 == -1) ? strlen(text) : p2, sizeof(b));
    return RazxHud_Ticket(playerid, "info", a, b);
}

// ----------------------------------------------------------------------------- weapon button
stock RazxHud_WeaponSlot(weaponid)
{
    switch(weaponid)
    {
        case 0, 1: return 0;
        case 2..9: return 1;
        case 22..24: return 2;
        case 25..27: return 3;
        case 28, 29, 32: return 4;
        case 30, 31: return 5;
        case 33, 34: return 6;
        case 35..38: return 7;
        case 16..18, 39: return 8;
        case 41..43: return 9;
        case 10..15: return 10;
        case 44..46: return 11;
        case 40: return 12;
    }
    return 0;
}

// next weapon the player owns; after the last one: fists
cmd:razxweap(playerid, params[])
{
    if(!gPlayerLogged[playerid]) return 1;
    if(GetPlayerState(playerid) != PLAYER_STATE_ONFOOT) return 1;
    new cur = RazxHud_WeaponSlot(GetPlayerWeapon(playerid)), w, a;
    for(new s = cur + 1; s <= 12; s++)
    {
        GetPlayerWeaponData(playerid, s, w, a);
        if(w > 0 && (a > 0 || s == 1 || s == 10)) { SetPlayerArmedWeapon(playerid, w); return 1; }
    }
    SetPlayerArmedWeapon(playerid, 0);
    return 1;
}

// ----------------------------------------------------------------------------- voice chat (sampvoice)
// The client has the sampvoice plugin: the MIC button sends key 0x42 while it is on.
// Players near you (40 m) hear you. plugins line in server.cfg must have sampvoice.so
#define RAZX_VOICE_KEY      0x42
#define RAZX_VOICE_RANGE    40.0


stock RazxVoice_Connect(playerid)
{
    RazxVoice[playerid] = SV_NULL;
    if(SvGetVersion(playerid) == SV_NULL) return 0;          // client without voice
    if(SvHasMicro(playerid) == SV_FALSE) return 0;           // no microphone permission
    RazxVoice[playerid] = SvCreateDLStreamAtPlayer(RAZX_VOICE_RANGE, SV_INFINITY, playerid, 0x3DDC84FF, "");
    if(RazxVoice[playerid] != SV_NULL) SvAddKey(playerid, RAZX_VOICE_KEY);
    return 1;
}

stock RazxVoice_Disconnect(playerid)
{
    if(RazxVoice[playerid] != SV_NULL)
    {
        SvDeleteStream(RazxVoice[playerid]);
        RazxVoice[playerid] = SV_NULL;
    }
    return 1;
}

public SV_VOID:OnPlayerActivationKeyPress(SV_UINT:playerid, SV_UINT:keyid)
{
    if(keyid == RAZX_VOICE_KEY && RazxVoice[playerid] != SV_NULL && !GetPVarInt(playerid, "RazxVoiceMuted"))
        SvAttachSpeakerToStream(RazxVoice[playerid], playerid);
}

public SV_VOID:OnPlayerActivationKeyRelease(SV_UINT:playerid, SV_UINT:keyid)
{
    if(keyid == RAZX_VOICE_KEY && RazxVoice[playerid] != SV_NULL)
        SvDetachSpeakerFromStream(RazxVoice[playerid], playerid);
}

// admins: /vmute [id] - turns the microphone of a player off / on
cmd:vmute(playerid, params[])
{
    if(PI[playerid][pAdmin] < 1 || !dostup[playerid]) return 0;
    new id;
    if(sscanf(params, "d", id) || !IsPlayerConnected(id)) return SendClientMessage(playerid, -1, "{FF2D55}[Razx] {FFFFFF}Use: /vmute [player id]");
    new m = !GetPVarInt(id, "RazxVoiceMuted");
    SetPVarInt(id, "RazxVoiceMuted", m);
    if(m && RazxVoice[id] != SV_NULL) SvDetachSpeakerFromStream(RazxVoice[id], id);
    new s[110];
    format(s, sizeof(s), "{FF2D55}[Razx] {FFFFFF}Microphone of %s is now %s.", PI[id][pNames], m ? "muted" : "on");
    SendClientMessage(playerid, -1, s);
    if(m) RazxHud_Ticket(id, "err", "Microphone muted", "An admin turned your voice chat off");
    return 1;
}

// ======================================================================================
// Leader app (phone): dialog 31008 + /razxlead actions. Members come from /emorg (31001).
//   L|isLeader|maxRank|hireRank|fireRank|promoteRank|warnRank|myRank|mafiaBank(-1 none)
//   R|rank|name
// ======================================================================================

stock RazxLead_MaxRank(member)
{
    new n = 0, nm[40];
    for(new r = 1; r <= 15; r++)
    {
        Razx_RankName(member, r, nm, sizeof(nm));
        if(nm[0] != EOS) n = r;
    }
    return n;
}

stock RazxLead_SendRanks(playerid)
{
    new member = PI[playerid][pMember];
    if(member < 1) return 1;
    new out[2400], line[64], nm[40], mx = RazxLead_MaxRank(member);
    format(out, sizeof(out), "L|%d|%d|%d|%d|%d|%d|%d|%d\n", (PI[playerid][pLeader] > 0) ? 1 : 0, mx,
        Razx_FracPerm(member, 0), Razx_FracPerm(member, 1), Razx_FracPerm(member, 2), Razx_FracPerm(member, 3), PI[playerid][pRank], -1);
    for(new r = 1; r <= mx; r++)
    {
        Razx_RankName(member, r, nm, sizeof(nm));
        RazxHud_Clean(nm, nm);
        format(line, sizeof(line), "R|%d|%s\n", r, nm);
        strcat(out, line);
    }
    RF_AppendData(playerid, out, sizeof(out));   // rights, vehicles, warehouse
    ShowPlayerDialog(playerid, 31008, DIALOG_STYLE_MSGBOX, "EM", out, "", "");
    return 1;
}

cmd:razxlead(playerid, params[])
{
    if(!gPlayerLogged[playerid]) return 1;
    new member = PI[playerid][pMember];
    if(member < 1) return SendClientMessage(playerid, -1, "{FF2D55}[Razx] {FFFFFF}You are not in an organization.");
    new act[12], rest[128];
    if(sscanf(params, "s[12]S()[128]", act, rest)) return 1;

    if(!strcmp(act, "ranks", true)) return RazxLead_SendRanks(playerid);

    // announcement to every online member of the faction
    if(!strcmp(act, "ann", true))
    {
        if(!RF_Can(playerid, RF_ANNOUNCE)) return RF_NoRight(playerid, RF_ANNOUNCE);
        if(isnull(rest) || strlen(rest) > 100) return SendClientMessage(playerid, -1, "{FF2D55}[Razx] {FFFFFF}Announcement: 1 - 100 characters.");
        new org[40], msg[160];
        Razx_OrgName(member, org, sizeof(org));
        format(msg, sizeof(msg), "{FF2D55}[%s] {FFFFFF}%s: %s", org, PI[playerid][pNames], rest);
        foreach(new i : Player)
        {
            if(!gPlayerLogged[i] || PI[i][pMember] != member) continue;
            SendClientMessage(i, -1, msg);
            RazxHud_Ticket(i, "info", "Faction announcement", rest);
        }
        return 1;
    }

    // rights / vehicles / warehouse / rank names (razx_faction.inc)
    if(RF_LeadAction(playerid, act, rest)) return 1;

    // offline members: rank / remove (only the leader, only members who are not online)
    new name[24], rank;
    if(!strcmp(act, "offrank", true) || !strcmp(act, "offkick", true))
    {
        if(!RF_Can(playerid, RF_OFFLINE)) return RF_NoRight(playerid, RF_OFFLINE);
        if(sscanf(rest, "s[24]D(0)", name, rank)) return 1;
        foreach(new i : Player) if(!strcmp(PI[i][pNames], name, true)) return SendClientMessage(playerid, -1, "{FF2D55}[Razx] {FFFFFF}This member is online: use the buttons of online members.");
        new q[260];
        if(!strcmp(act, "offrank", true))
        {
            new mx = RazxLead_MaxRank(member);
            if(rank < 1 || rank > mx) return SendClientMessage(playerid, -1, "{FF2D55}[Razx] {FFFFFF}Wrong rank.");
            mysql_format(connects, q, sizeof(q), "UPDATE `accounts` SET `pRank` = %d WHERE `Name` = '%e' AND `pMember` = %d AND `pLeader` = 0 AND `pOnline` = 0", rank, name, member);
        }
        else mysql_format(connects, q, sizeof(q), "UPDATE `accounts` SET `pMember` = 0, `pRank` = 0 WHERE `Name` = '%e' AND `pMember` = %d AND `pLeader` = 0 AND `pOnline` = 0", name, member);
        mysql_tquery(connects, q, "RazxLead_OnOffline", "dsd", playerid, name, !strcmp(act, "offkick", true) ? 0 : rank);
        return 1;
    }
    return 1;
}

forward RazxLead_OnOffline(playerid, name[], rank);
public RazxLead_OnOffline(playerid, name[], rank)
{
    if(!IsPlayerConnected(playerid)) return 1;
    new s[120];
    if(cache_affected_rows(connects) < 1) format(s, sizeof(s), "%s was not changed (not in your faction, a leader, or online).", name);
    else if(rank == 0) format(s, sizeof(s), "%s was removed from the faction.", name);
    else format(s, sizeof(s), "%s now has rank %d.", name, rank);
    RazxHud_Ticket(playerid, cache_affected_rows(connects) < 1 ? "err" : "ok", "Leader", s);
    return 1;
}
