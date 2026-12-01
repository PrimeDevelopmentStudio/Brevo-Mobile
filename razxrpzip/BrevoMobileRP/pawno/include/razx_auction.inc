// ======================================================================================
//  Brevo Mobile RP - Razx Auction (houses, apartments, businesses)
//    * state properties are listed automatically (or by an admin: /auctionadd)
//    * a bid is taken from the bank and held; when somebody bids more, the money goes
//      back to the bank at once (also to offline players)
//    * minimum step 5 %, bid in the last 2 minutes = the timer goes back to 2 minutes
//    * one property of each kind per player; the winner gets the property automatically
//  Players: /auction (dialogs) or the phone Auction app (data on dialog 31009: U / L lines)
// ======================================================================================
#if defined _razx_auction_included
    #endinput
#endif
#define _razx_auction_included

#define RA_HOUSE      1
#define RA_APT        2
#define RA_BIZ        3

#define RA_MAX        30
#define RA_DLG_KIND   31747
#define RA_DLG_LIST   31748
#define RA_DLG_LOT    31749
#define RA_DLG_BID    31750
#define RA_SNIPE      (120)
#define RA_LEN        (24 * 3600)
#define RA_PER_KIND   (4)

enum E_RA { ra_db, ra_kind, ra_prop, ra_title[40], ra_start, ra_bid, ra_lid, ra_lname[MAX_PLAYER_NAME], ra_end, bool:ra_used }
static RA[RA_MAX][E_RA];
static RA_Timer = -1, RA_NextAuto;
static const RA_KindName[4][] = {"", "Houses", "Apartments", "Businesses"};

stock RA_Init()
{
    mysql_tquery(connects, "CREATE TABLE IF NOT EXISTS `razx_auction` (`id` INT NOT NULL AUTO_INCREMENT PRIMARY KEY, `kind` INT NOT NULL, `prop` INT NOT NULL, `title` VARCHAR(40) NOT NULL, `start` INT NOT NULL, `bid` INT NOT NULL DEFAULT 0, `lid` INT NOT NULL DEFAULT 0, `lname` VARCHAR(24) NOT NULL DEFAULT '', `ends` INT NOT NULL, `status` INT NOT NULL DEFAULT 0)", "", "");
    mysql_tquery(connects, "SELECT `id`,`kind`,`prop`,`title`,`start`,`bid`,`lid`,`lname`,`ends` FROM `razx_auction` WHERE `status` = 0", "RA_OnLoad", "");
    RA_NextAuto = gettime() + 120;
    if(RA_Timer == -1) RA_Timer = SetTimer("RA_Tick", 5000, true);
    return 1;
}

forward RA_OnLoad();
public RA_OnLoad()
{
    new rows, fields;
    cache_get_data(rows, fields);
    for(new i = 0; i < rows && i < RA_MAX; i++)
    {
        RA[i][ra_used] = true;
        RA[i][ra_db] = cache_get_row_int(i, 0, connects);
        RA[i][ra_kind] = cache_get_row_int(i, 1, connects);
        RA[i][ra_prop] = cache_get_row_int(i, 2, connects);
        cache_get_row(i, 3, RA[i][ra_title], connects, 40);
        RA[i][ra_start] = cache_get_row_int(i, 4, connects);
        RA[i][ra_bid] = cache_get_row_int(i, 5, connects);
        RA[i][ra_lid] = cache_get_row_int(i, 6, connects);
        cache_get_row(i, 7, RA[i][ra_lname], connects, MAX_PLAYER_NAME);
        RA[i][ra_end] = cache_get_row_int(i, 8, connects);
    }
    return 1;
}

// ------------------------------------------------------------------ helpers
stock bool:RA_IsListed(kind, prop)
{
    for(new i = 0; i < RA_MAX; i++) if(RA[i][ra_used] && RA[i][ra_kind] == kind && RA[i][ra_prop] == prop) return true;
    return false;
}

stock bool:RA_StateOwned(kind, prop)
{
    switch(kind)
    {
        case RA_HOUSE: return prop >= 0 && prop < MAX_HOUSES && HouseInfo[prop][hValue] > 0 && HouseInfo[prop][hOwned] == 0;
        case RA_APT: return prop >= 0 && prop < apartment_count && ap_info[prop][ap_owner] == -1;
        case RA_BIZ: return prop >= 1 && prop <= TOTALBIZZ && RP_IsState(prop) && BizzInfo[prop][bType] != 8;
    }
    return false;
}

stock RA_PropPrice(kind, prop)
{
    switch(kind)
    {
        case RA_HOUSE: return HouseInfo[prop][hValue];
        case RA_APT: return ap_info[prop][ap_price];
        case RA_BIZ: return BizzInfo[prop][bPrice];
    }
    return 0;
}

stock RA_Add(kind, prop, start, seconds)
{
    if(!RA_StateOwned(kind, prop) || RA_IsListed(kind, prop)) return -1;
    new slot = -1;
    for(new i = 0; i < RA_MAX; i++) if(!RA[i][ra_used]) { slot = i; break; }
    if(slot == -1) return -1;
    RA[slot][ra_used] = true;
    RA[slot][ra_kind] = kind; RA[slot][ra_prop] = prop;
    switch(kind)
    {
        case RA_HOUSE: format(RA[slot][ra_title], 40, "House #%d", prop);
        case RA_APT: format(RA[slot][ra_title], 40, "Apartment #%d", ap_info[prop][ap_id]);
        default: { new tn[24]; RP_TypeName(BizzInfo[prop][bType], tn); format(RA[slot][ra_title], 40, "%s #%d", tn, prop); }
    }
    if(start < 1000) start = 1000;
    RA[slot][ra_start] = start; RA[slot][ra_bid] = 0; RA[slot][ra_lid] = 0; RA[slot][ra_lname][0] = EOS;
    RA[slot][ra_end] = gettime() + seconds;
    RA[slot][ra_db] = 0;
    new q[300];
    mysql_format(connects, q, sizeof(q), "INSERT INTO `razx_auction` (`kind`,`prop`,`title`,`start`,`ends`) VALUES (%d,%d,'%e',%d,%d)", kind, prop, RA[slot][ra_title], start, RA[slot][ra_end]);
    mysql_tquery(connects, q, "RA_OnInsert", "d", slot);
    return slot;
}

forward RA_OnInsert(slot);
public RA_OnInsert(slot) { RA[slot][ra_db] = cache_insert_id(); return 1; }

stock RA_Save(slot, status = 0)
{
    if(!RA[slot][ra_db]) return 0;
    new q[260];
    mysql_format(connects, q, sizeof(q), "UPDATE `razx_auction` SET `bid`=%d,`lid`=%d,`lname`='%e',`ends`=%d,`status`=%d WHERE `id`=%d",
        RA[slot][ra_bid], RA[slot][ra_lid], RA[slot][ra_lname], RA[slot][ra_end], status, RA[slot][ra_db]);
    mysql_tquery(connects, q, "", "");
    return 1;
}

stock RA_PlayerById(pid)
{
    foreach(new i : Player) if(gPlayerLogged[i] && PI[i][pID] == pid) return i;
    return INVALID_PLAYER_ID;
}

// money back to the bank (online or offline)
stock RA_Refund(pid, amount, const title[])
{
    if(pid <= 0 || amount <= 0) return 0;
    new p = RA_PlayerById(pid);
    if(p != INVALID_PLAYER_ID)
    {
        PI[p][pBank] += amount;
        UpdatePlayerData(p, "pBank", PI[p][pBank]);
        new s[128];
        format(s, sizeof(s), "Outbid on %s: $%d back to your bank", title, amount);
        RazxHud_Ticket(p, "money", "Auction", s);
    }
    else
    {
        new q[140];
        mysql_format(connects, q, sizeof(q), "UPDATE `accounts` SET `pBank` = `pBank` + %d WHERE `pID` = %d LIMIT 1", amount, pid);
        mysql_tquery(connects, q, "", "");
    }
    return 1;
}

stock RA_Leader(slot)
{
    new who[MAX_PLAYER_NAME];
    if(RA[slot][ra_lname][0]) format(who, sizeof(who), "%s", RA[slot][ra_lname]); else who = "-";
    return who;
}

stock RA_MinBid(slot) return RA[slot][ra_bid] > 0 ? (RA[slot][ra_bid] + (RA[slot][ra_bid] / 20 > 1000 ? RA[slot][ra_bid] / 20 : 1000)) : RA[slot][ra_start];

stock bool:RA_OwnsKind(playerid, kind)
{
    switch(kind)
    {
        case RA_HOUSE: return PI[playerid][pPhousekey] != 255;
        case RA_APT: return PI[playerid][APARTMENT] > 0;
        case RA_BIZ: return GetPlayerBizz(playerid) > 0;
    }
    return false;
}

stock RA_Bid(playerid, slot, amount)
{
    if(slot < 0 || slot >= RA_MAX || !RA[slot][ra_used] || gettime() >= RA[slot][ra_end]) return SendClientMessage(playerid, COLOR_GREY, "This auction is over.");
    new kind = RA[slot][ra_kind];
    if(RA_OwnsKind(playerid, kind)) return SendMes(playerid, COLOR_GREY, "You already own one of: %s. One property of each type per player.", RA_KindName[kind]);
    for(new i = 0; i < RA_MAX; i++)
        if(i != slot && RA[i][ra_used] && RA[i][ra_kind] == kind && RA[i][ra_lid] == PI[playerid][pID])
            return SendClientMessage(playerid, COLOR_GREY, "You are already leading another auction of this type.");
    if(RA[slot][ra_lid] == PI[playerid][pID]) return SendClientMessage(playerid, COLOR_GREY, "You are already the leader of this auction.");
    new minb = RA_MinBid(slot);
    if(amount < minb) return SendMes(playerid, COLOR_GREY, "Minimum bid: $%s", formatInt(minb));
    if(PI[playerid][pBank] < amount) return SendClientMessage(playerid, COLOR_GREY, "Bids are taken from your bank account: not enough money in the bank.");
    // hold the new bid, give the old one back
    PI[playerid][pBank] -= amount;
    UpdatePlayerData(playerid, "pBank", PI[playerid][pBank]);
    RA_Refund(RA[slot][ra_lid], RA[slot][ra_bid], RA[slot][ra_title]);
    RA[slot][ra_bid] = amount;
    RA[slot][ra_lid] = PI[playerid][pID];
    format(RA[slot][ra_lname], MAX_PLAYER_NAME, "%s", PI[playerid][pNames]);
    if(RA[slot][ra_end] - gettime() < RA_SNIPE) RA[slot][ra_end] = gettime() + RA_SNIPE;
    RA_Save(slot);
    new s[128];
    format(s, sizeof(s), "You lead %s with $%s", RA[slot][ra_title], formatInt(amount));
    RazxHud_Ticket(playerid, "ok", "Auction", s);
    return 1;
}

// ------------------------------------------------------------------ ending
stock RA_GiveProperty(slot)
{
    new kind = RA[slot][ra_kind], prop = RA[slot][ra_prop], pid = RA[slot][ra_lid], p = RA_PlayerById(pid);
    new q[200];
    switch(kind)
    {
        case RA_BIZ:
        {
            format(BizzInfo[prop][bOwner], MAX_PLAYER_NAME, "%s", RA[slot][ra_lname]);
            BizzInfo[prop][bBuyPrice] = RA[slot][ra_bid];
            BizzInfo[prop][bTill] = 50;
            SaveBizz(prop);
            UpdateBizz(prop);
        }
        case RA_HOUSE:
        {
            HouseInfo[prop][hOwned] = 1;
            HouseInfo[prop][hHel] = 0;
            HouseInfo[prop][hTakings] = 1500;
            format(HouseInfo[prop][hOwner], 24, "%s", RA[slot][ra_lname]);
            SaveHouse(prop);
            BuyHouse(prop);
            if(p != INVALID_PLAYER_ID) PI[p][pPhousekey] = prop;
            mysql_format(connects, q, sizeof(q), "UPDATE `accounts` SET `pPhousekey` = %d WHERE `pID` = %d LIMIT 1", prop, pid);
            mysql_tquery(connects, q, "", "");
        }
        case RA_APT:
        {
            ap_info[prop][ap_owner] = pid;
            format(ap_info[prop][ap_owner_name], MAX_PLAYER_NAME, "%s", RA[slot][ra_lname]);
            ap_info[prop][ap_closed] = 0;
            save_apartment(prop);
            if(p != INVALID_PLAYER_ID) PI[p][APARTMENT] = ap_info[prop][ap_id];
            mysql_format(connects, q, sizeof(q), "UPDATE `accounts` SET `apartment` = %d WHERE `pID` = %d LIMIT 1", ap_info[prop][ap_id], pid);
            mysql_tquery(connects, q, "", "");
        }
    }
    if(p != INVALID_PLAYER_ID)
    {
        new s[128];
        format(s, sizeof(s), "You won %s for $%s", RA[slot][ra_title], formatInt(RA[slot][ra_bid]));
        RazxHud_Ticket(p, "money", "Auction won", s);
        SendMes(p, 0x3DDC84FF, "[Auction] %s. It's yours now (phone: Property).", s);
    }
    return 1;
}

forward RA_Tick();
public RA_Tick()
{
    new now = gettime();
    for(new i = 0; i < RA_MAX; i++)
    {
        if(!RA[i][ra_used] || now < RA[i][ra_end]) continue;
        // still state owned? (an admin may have sold it meanwhile)
        if(RA[i][ra_lid] > 0 && RA_StateOwned(RA[i][ra_kind], RA[i][ra_prop]))
        {
            RA_GiveProperty(i);
            new s[160];
            format(s, sizeof(s), "{FFC23D}[Auction] {FFFFFF}%s sold to {3DDC84}%s{FFFFFF} for $%s.", RA[i][ra_title], RA[i][ra_lname], formatInt(RA[i][ra_bid]));
            SendClientMessageToAll(-1, s);
            RA_Save(i, 1);
        }
        else
        {
            RA_Refund(RA[i][ra_lid], RA[i][ra_bid], RA[i][ra_title]);
            RA_Save(i, 2);
        }
        RA[i][ra_used] = false;
    }
    // automatic lots from state property
    if(now >= RA_NextAuto)
    {
        RA_NextAuto = now + 3600;
        for(new kind = RA_HOUSE; kind <= RA_BIZ; kind++)
        {
            new cnt = 0;
            for(new i = 0; i < RA_MAX; i++) if(RA[i][ra_used] && RA[i][ra_kind] == kind) cnt++;
            for(new tries = 0; tries < 40 && cnt < RA_PER_KIND; tries++)
            {
                new prop, maxp;
                switch(kind) { case RA_HOUSE: maxp = TOTALHOUSE; case RA_APT: maxp = apartment_count; default: maxp = TOTALBIZZ; }
                if(maxp <= 0) break;
                prop = random(maxp) + (kind == RA_BIZ ? 1 : 0);
                if(!RA_StateOwned(kind, prop) || RA_IsListed(kind, prop)) continue;
                new price = RA_PropPrice(kind, prop) / 2;
                if(RA_Add(kind, prop, price, RA_LEN) != -1) cnt++;
            }
        }
    }
    return 1;
}

// ------------------------------------------------------------------ dialogs
cmd:auction(playerid, params[])
{
    new body[256], c[4];
    for(new i = 0; i < RA_MAX; i++) if(RA[i][ra_used]) c[RA[i][ra_kind]]++;
    format(body, sizeof(body), "{FFFFFF}Houses\t{A3A1B0}%d lots\n{FFFFFF}Apartments\t{A3A1B0}%d lots\n{FFFFFF}Businesses\t{A3A1B0}%d lots\n{FFC23D}My leading bids", c[1], c[2], c[3]);
    return ShowPlayerDialog(playerid, RA_DLG_KIND, DIALOG_STYLE_TABLIST, "{FF2D55}Razx {FFFFFF}Auction", body, "Open", "Close");
}

stock RA_ShowList(playerid, kind)
{
    new body[2000], line[150], n = 0, now = gettime();
    strcat(body, "Lot\tBid\tLeader\tEnds in\n");
    for(new i = 0; i < RA_MAX; i++)
    {
        if(!RA[i][ra_used]) continue;
        if(kind > 0 && RA[i][ra_kind] != kind) continue;
        if(kind == 0 && RA[i][ra_lid] != PI[playerid][pID]) continue;
        new left = RA[i][ra_end] - now;
        if(left < 0) left = 0;
        new who[MAX_PLAYER_NAME];
        if(RA[i][ra_lname][0]) format(who, sizeof(who), "%s", RA[i][ra_lname]); else who = "No bids yet";
        format(line, sizeof(line), "{FFFFFF}%s\t{3DDC84}$%s\t%s%s\t{FFC23D}%02d:%02d:%02d\n", RA[i][ra_title], formatInt(RA[i][ra_bid] > 0 ? RA[i][ra_bid] : RA[i][ra_start]),
            RA[i][ra_lid] == PI[playerid][pID] ? ("{3DDC84}") : ("{A3A1B0}"), who, left / 3600, (left % 3600) / 60, left % 60);
        strcat(body, line);
        SetPVarInt(playerid, "RA_Row", n);
        new key[12]; format(key, sizeof(key), "RA_R%d", n); SetPVarInt(playerid, key, i);
        n++;
    }
    SetPVarInt(playerid, "RA_Kind", kind);
    if(n == 0) return ShowPlayerDialog(playerid, RA_DLG_LIST, DIALOG_STYLE_MSGBOX, "{FF2D55}Auction", "{A3A1B0}No lots right now. New lots come every hour from state property.", "Back", "");
    return ShowPlayerDialog(playerid, RA_DLG_LIST, DIALOG_STYLE_TABLIST_HEADERS, kind ? RA_KindName[kind] : ("My leading bids"), body, "Details", "Back");
}

stock RA_ShowLot(playerid, slot)
{
    if(slot < 0 || slot >= RA_MAX || !RA[slot][ra_used]) return RA_Back(playerid);
    new body[600], left = RA[slot][ra_end] - gettime(), extra[160];
    if(left < 0) left = 0;
    extra[0] = EOS;
    switch(RA[slot][ra_kind])
    {
        case RA_HOUSE: format(extra, sizeof(extra), "Class: %s\nState price: $%s", RA[slot][ra_prop] >= 0 && HouseInfo[RA[slot][ra_prop]][hKlass] >= 3 ? ("High") : (HouseInfo[RA[slot][ra_prop]][hKlass] >= 1 ? ("Medium") : ("Low")), formatInt(HouseInfo[RA[slot][ra_prop]][hValue]));
        case RA_APT: format(extra, sizeof(extra), "Floor: %d\nState price: $%s", ap_info[RA[slot][ra_prop]][ap_floor], formatInt(ap_info[RA[slot][ra_prop]][ap_price]));
        case RA_BIZ: format(extra, sizeof(extra), "Name: %s\nState price: $%s", BizzInfo[RA[slot][ra_prop]][bName], formatInt(BizzInfo[RA[slot][ra_prop]][bPrice]));
    }
    format(body, sizeof(body), "{FFFFFF}%s\n%s\n\n{A3A1B0}Current bid: {3DDC84}$%s\n{A3A1B0}Leader: {FFFFFF}%s\n{A3A1B0}Ends in: {FFC23D}%02d:%02d:%02d\n{A3A1B0}Minimum next bid: {FFFFFF}$%s\n\n{A3A1B0}Your bank: $%s\nThe bid is held from your bank. If somebody bids more,\nit comes back at once. A bid in the last 2 minutes adds time.",
        RA[slot][ra_title], extra, formatInt(RA[slot][ra_bid]), RA_Leader(slot), left / 3600, (left % 3600) / 60, left % 60, formatInt(RA_MinBid(slot)), formatInt(PI[playerid][pBank]));
    SetPVarInt(playerid, "RA_Slot", slot);
    return ShowPlayerDialog(playerid, RA_DLG_LOT, DIALOG_STYLE_MSGBOX, "{FF2D55}Auction {FFFFFF}| lot", body, "Bid", "Back");
}

stock RA_Back(playerid) return PC_EmulateCommand(playerid, "/auction");

stock RA_OnDialog(playerid, dialogid, response, listitem, inputtext[])
{
    switch(dialogid)
    {
        case RA_DLG_KIND:
        {
            if(!response) return 1;
            if(listitem == 3) return RA_ShowList(playerid, 0);
            return RA_ShowList(playerid, listitem + 1);
        }
        case RA_DLG_LIST:
        {
            if(!response) return RA_Back(playerid);
            new key[12]; format(key, sizeof(key), "RA_R%d", listitem);
            return RA_ShowLot(playerid, GetPVarInt(playerid, key));
        }
        case RA_DLG_LOT:
        {
            new slot = GetPVarInt(playerid, "RA_Slot");
            if(!response) return RA_ShowList(playerid, GetPVarInt(playerid, "RA_Kind"));
            new t[160];
            format(t, sizeof(t), "{FFFFFF}Your bid for %s\nMinimum: {3DDC84}$%s", RA[slot][ra_title], formatInt(RA_MinBid(slot)));
            return ShowPlayerDialog(playerid, RA_DLG_BID, DIALOG_STYLE_INPUT, "{FF2D55}Auction {FFFFFF}| bid", t, "Bid", "Back");
        }
        case RA_DLG_BID:
        {
            new slot = GetPVarInt(playerid, "RA_Slot");
            if(!response) return RA_ShowLot(playerid, slot);
            RA_Bid(playerid, slot, strval(inputtext));
            return RA_ShowLot(playerid, slot);
        }
    }
    return 1;
}

// phone data: U|bank and L|slot|kind|title|bid|leader|leftSec|minBid|mine
stock RA_AppendData(playerid, out[], size)
{
    new line[160], now = gettime();
    format(line, sizeof(line), "U|%d\n", PI[playerid][pBank]);
    strcat(out, line, size);
    for(new i = 0; i < RA_MAX; i++)
    {
        if(!RA[i][ra_used]) continue;
        format(line, sizeof(line), "L|%d|%d|%s|%d|%s|%d|%d|%d\n", i, RA[i][ra_kind], RA[i][ra_title], RA[i][ra_bid] > 0 ? RA[i][ra_bid] : RA[i][ra_start],
            RA_Leader(i), RA[i][ra_end] - now, RA_MinBid(i), RA[i][ra_lid] == PI[playerid][pID] ? 1 : 0);
        if(strlen(out) + strlen(line) >= size - 2) break;
        strcat(out, line, size);
    }
    return 1;
}

cmd:razxauc(playerid, params[])
{
    new slot, amount;
    if(!sscanf(params, "dd", slot, amount)) RA_Bid(playerid, slot, amount);
    return RP_SendData(playerid);
}

// admin: /auctionadd <1 house | 2 apartment | 3 business> <id> <start price> [hours]
cmd:auctionadd(playerid, params[])
{
    if(PI[playerid][pAdmin] < 7 || !dostup[playerid]) return 1;
    new kind, prop, price, hours;
    if(sscanf(params, "dddD(24)", kind, prop, price, hours) || kind < 1 || kind > 3 || hours < 1 || hours > 168)
        return SendClientMessage(playerid, -1, "/auctionadd <1 house|2 apartment|3 business> <id> <start price> [hours 1-168]");
    if(RA_Add(kind, prop, price, hours * 3600) == -1) return SendClientMessage(playerid, COLOR_GREY, "Not added: the property is not state owned, already listed, or the auction is full.");
    return SendClientMessage(playerid, 0x3DDC84FF, "Lot added to the auction.");
}
