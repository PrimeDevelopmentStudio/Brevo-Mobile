// ===================================================================
//  Brevo Mobile RP - /create (house / apartment / business) + /preview
//  Dialogs 31720 - 31729. Full-access admins only (FD).
// ===================================================================
#if defined _razx_create_included
    #endinput
#endif
#define _razx_create_included

#define RAZX_CR_MAIN    31720
#define RAZX_CR_CLASS   31721
#define RAZX_CR_PRICE   31722
#define RAZX_CR_BIZ     31723
#define RAZX_CR_PREV    31724

// Business types shown in /create
static const RazxCr_BizName[][] = {
    "24/7 Shop", "Petrol Pump", "Diner", "Bar", "Club",
    "Clothes Store", "Ammo Shop", "Car Dealer", "Accessory Shop", "Bathhouse"
};
// Razx interior kind for each business type (-1 = old /addbiz preset without interior)
static const RazxCr_BizKind[] = {RIN_SHOP, -1, RIN_DINER, RIN_BAR, RIN_CLUB, RIN_CLOTHES, RIN_AMMO, -1, -1, -1};
// old /addbiz (dialog 9150) list item for types without a Razx interior
static const RazxCr_BizOld[] = {0, 1, 0, 0, 0, 0, 0, 16, 14, 15};
// Suggested price by class
static const RazxCr_HousePrice[3] = {150000, 450000, 1200000};
static const RazxCr_AptPrice[3]   = {80000, 220000, 600000};
static const RazxCr_BizPrice[3]   = {500000, 1500000, 4000000};
static const RazxCr_ClassName[3][] = {"Low", "Medium", "High"};

static RazxCr_Kind[MAX_PLAYERS];     // 0 house, 1 apartment, 2 business
static RazxCr_Class[MAX_PLAYERS];
static RazxCr_Biz[MAX_PLAYERS];

// ---------------- Preview points ----------------
// 0-2 houses (old maps that work), 3 hallway, 4-6 apartments, 7.. businesses (kind * 3 + class)
static const RazxPrev_Kind[6][] = {"24/7 Shop", "Diner", "Bar", "Club", "Clothes", "Ammo"};
static const RazxPrev_Class[3][] = {"Low", "Medium", "High"};
#define RAZX_PREV_COUNT (7 + 18)

stock RazxPrev_Point(idx, name[], size, &Float:x, &Float:y, &Float:z, &intid)
{
    intid = 0;
    switch(idx)
    {
        case 0: { format(name, size, "House - Low"); x = -2030.7173; y = 1973.6438; z = 1164.0964; }
        case 1: { format(name, size, "House - Medium"); x = 3.1637; y = 208.8916; z = 1201.9314; }
        case 2: { format(name, size, "House - High"); x = -1138.8965; y = -1097.2928; z = 1231.2622; }
        case 3: { format(name, size, "Apartment hallway"); intid = RIN_INTID; x = -2808.5; y = -2800.0; z = 2001.0; }
        case 4: { format(name, size, "Apartment - Low"); intid = RIN_INTID; x = apartment_enter_bich[0]; y = apartment_enter_bich[1]; z = apartment_enter_bich[2]; }
        case 5: { format(name, size, "Apartment - Medium"); intid = RIN_INTID; x = apartment_enter_medium[0]; y = apartment_enter_medium[1]; z = apartment_enter_medium[2]; }
        case 6: { format(name, size, "Apartment - High"); intid = RIN_INTID; x = apartment_enter_top[0]; y = apartment_enter_top[1]; z = apartment_enter_top[2]; }
        default:
        {
            new k = (idx - 7) / 3, t = (idx - 7) % 3, Float:mx, Float:my, Float:mz;
            format(name, size, "Biz %s - %s", RazxPrev_Kind[k], RazxPrev_Class[t]);
            RIn_BizPoints(k, t, x, y, z, mx, my, mz);
            intid = RIN_INTID;
        }
    }
    return 1;
}

static bool:RazxPrev_In[MAX_PLAYERS];
static Float:RazxPrev_Back[MAX_PLAYERS][4];
static RazxPrev_BackInt[MAX_PLAYERS], RazxPrev_BackVW[MAX_PLAYERS];

stock RazxCr_ShowMain(playerid)
{
    return ShowPlayerDialog(playerid, RAZX_CR_MAIN, DIALOG_STYLE_LIST, "{FF2D55}Razx {FFFFFF}| Create",
        "{FFFFFF}House\n{FFFFFF}Apartment building\n{FFFFFF}Business\n{A3A1B0}Preview interiors", "Next", "Close");
}

stock RazxCr_ShowClass(playerid)
{
    new t[48], body[200];
    switch(RazxCr_Kind[playerid])
    {
        case 0: format(t, sizeof(t), "{FF2D55}Create {FFFFFF}| House class");
        case 1: format(t, sizeof(t), "{FF2D55}Create {FFFFFF}| Apartment class");
        default: format(t, sizeof(t), "{FF2D55}Create {FFFFFF}| %s class", RazxCr_BizName[RazxCr_Biz[playerid]]);
    }
    format(body, sizeof(body), "{9CA3AF}Low\t{FFFFFF}basic interior\n{38BDF8}Medium\t{FFFFFF}better interior\n{FFD166}High\t{FFFFFF}premium interior");
    return ShowPlayerDialog(playerid, RAZX_CR_CLASS, DIALOG_STYLE_TABLIST, t, body, "Next", "Back");
}

stock RazxCr_ShowPrice(playerid)
{
    new c = RazxCr_Class[playerid], body[256];
    switch(RazxCr_Kind[playerid])
    {
        case 0: format(body, sizeof(body), "{FFFFFF}House ({FF2D55}%s{FFFFFF})\n\nEnter the price.\nSuggested: {33AA33}%d", RazxCr_ClassName[c], RazxCr_HousePrice[c]);
        case 1: format(body, sizeof(body), "{FFFFFF}Apartment building ({FF2D55}%s{FFFFFF})\n\nEnter: price per apartment , floors (1-10)\nExample: {33AA33}%d , 5", RazxCr_ClassName[c], RazxCr_AptPrice[c]);
        default: format(body, sizeof(body), "{FFFFFF}%s ({FF2D55}%s{FFFFFF})\n\nEnter: price , name\nExample: {33AA33}%d , Downtown %s", RazxCr_BizName[RazxCr_Biz[playerid]], RazxCr_ClassName[c], RazxCr_BizPrice[c], RazxCr_BizName[RazxCr_Biz[playerid]]);
    }
    return ShowPlayerDialog(playerid, RAZX_CR_PRICE, DIALOG_STYLE_INPUT, "{FF2D55}Razx {FFFFFF}| Create", body, "Create", "Back");
}

stock RazxCr_ShowBiz(playerid)
{
    new body[300];
    for(new i = 0; i < sizeof(RazxCr_BizName); i++) { strcat(body, "{FFFFFF}"); strcat(body, RazxCr_BizName[i]); strcat(body, "\n"); }
    return ShowPlayerDialog(playerid, RAZX_CR_BIZ, DIALOG_STYLE_LIST, "{FF2D55}Create {FFFFFF}| Business type", body, "Next", "Back");
}

stock RazxPrev_Show(playerid)
{
    new body[1200], n[40], Float:x, Float:y, Float:z, it;
    for(new i = 0; i < RAZX_PREV_COUNT; i++) { RazxPrev_Point(i, n, sizeof(n), x, y, z, it); strcat(body, "{FFFFFF}"); strcat(body, n); strcat(body, "\n"); }
    return ShowPlayerDialog(playerid, RAZX_CR_PREV, DIALOG_STYLE_LIST, "{FF2D55}Razx {FFFFFF}| Preview interiors", body, "Go", "Close");
}

stock RazxPrev_Go(playerid, idx)
{
    if(!RazxPrev_In[playerid])
    {
        GetPlayerPos(playerid, RazxPrev_Back[playerid][0], RazxPrev_Back[playerid][1], RazxPrev_Back[playerid][2]);
        GetPlayerFacingAngle(playerid, RazxPrev_Back[playerid][3]);
        RazxPrev_BackInt[playerid] = GetPlayerInterior(playerid);
        RazxPrev_BackVW[playerid] = GetPlayerVirtualWorld(playerid);
        RazxPrev_In[playerid] = true;
    }
    new vw = 7400 + playerid, n[40], Float:x, Float:y, Float:z, it;
    RazxPrev_Point(idx, n, sizeof(n), x, y, z, it);
    SetPlayerInterior(playerid, it);
    SetPlayerVirtualWorld(playerid, vw);
    Streamer_UpdateEx(playerid, x, y, z, vw, it);
    SetPlayerPos(playerid, x, y, z + 0.3);
    SetPlayerFacingAngle(playerid, 270.0);
    SetCameraBehindPlayer(playerid);
    TogglePlayerControllable(playerid, false);
    SetTimerEx("RazxAZ_Unfreeze", 1200, false, "d", playerid);
    new s[128];
    format(s, sizeof(s), "{FF2D55}[Preview] {FFFFFF}%s  {A3A1B0}- /preview = list, /preview exit = go back", n);
    SendClientMessage(playerid, -1, s);
    return 1;
}

stock RazxPrev_Leave(playerid)
{
    if(!RazxPrev_In[playerid]) return 0;
    RazxPrev_In[playerid] = false;
    SetPlayerInterior(playerid, RazxPrev_BackInt[playerid]);
    SetPlayerVirtualWorld(playerid, RazxPrev_BackVW[playerid]);
    SetPlayerPos(playerid, RazxPrev_Back[playerid][0], RazxPrev_Back[playerid][1], RazxPrev_Back[playerid][2]);
    SetPlayerFacingAngle(playerid, RazxPrev_Back[playerid][3]);
    SetCameraBehindPlayer(playerid);
    SendClientMessage(playerid, -1, "{FF2D55}[Preview] {FFFFFF}You are back.");
    return 1;
}

stock RazxCr_OnDisconnect(playerid)
{
    RazxPrev_In[playerid] = false;
    return 1;
}

stock RazxCr_Do(playerid, const input[])
{
    new c = RazxCr_Class[playerid], cmd[96];
    switch(RazxCr_Kind[playerid])
    {
        case 0:
        {
            new price;
            if(sscanf(input, "d", price) || price < 1) return RazxCr_ShowPrice(playerid);
            static const hclass[3] = {0, 1, 3};
            format(cmd, sizeof(cmd), "/createhouse %d %d", hclass[c], price);
            PC_EmulateCommand(playerid, cmd);
        }
        case 1:
        {
            new price, floors;
            if(sscanf(input, "p<,>dd", price, floors) || price < 1 || floors < 1 || floors > 10) return RazxCr_ShowPrice(playerid);
            format(cmd, sizeof(cmd), "/createpodezd %d %d %d", c + 1, price, floors);
            PC_EmulateCommand(playerid, cmd);
        }
        default:
        {
            new price, name[32];
            if(sscanf(input, "p<,>ds[32]", price, name) || price < 1) return RazxCr_ShowPrice(playerid);
            new b = RazxCr_Biz[playerid], kind = RazxCr_BizKind[b];
            if(kind >= 0) RIn_BizString(kind, c, addbizz[playerid], 256);
            else CallLocalFunction("OnDialogResponse", "iiiis", playerid, 9150, 1, RazxCr_BizOld[b], " ");
            // answer the price / name dialog straight away
            CallLocalFunction("OnDialogResponse", "iiiis", playerid, 9151, 1, 0, input);
            ShowPlayerDialog(playerid, -1, 0, " ", " ", " ", "");
        }
    }
    return 1;
}

stock RazxCr_OnDialog(playerid, dialogid, response, listitem, inputtext[])
{
    if(!FD(playerid)) return 1;
    switch(dialogid)
    {
        case RAZX_CR_MAIN:
        {
            if(!response) return 1;
            switch(listitem)
            {
                case 0: { RazxCr_Kind[playerid] = 0; RazxCr_ShowClass(playerid); }
                case 1: { RazxCr_Kind[playerid] = 1; RazxCr_ShowClass(playerid); }
                case 2: { RazxCr_Kind[playerid] = 2; RazxCr_ShowBiz(playerid); }
                default: RazxPrev_Show(playerid);
            }
        }
        case RAZX_CR_BIZ:
        {
            if(!response) return RazxCr_ShowMain(playerid);
            if(listitem < 0 || listitem >= sizeof(RazxCr_BizName)) return 1;
            RazxCr_Biz[playerid] = listitem;
            RazxCr_ShowClass(playerid);
        }
        case RAZX_CR_CLASS:
        {
            if(!response) return (RazxCr_Kind[playerid] == 2) ? RazxCr_ShowBiz(playerid) : RazxCr_ShowMain(playerid);
            if(listitem < 0 || listitem > 2) return 1;
            RazxCr_Class[playerid] = listitem;
            RazxCr_ShowPrice(playerid);
        }
        case RAZX_CR_PRICE:
        {
            if(!response) return RazxCr_ShowClass(playerid);
            RazxCr_Do(playerid, inputtext);
        }
        case RAZX_CR_PREV:
        {
            if(!response) return 1;
            if(listitem < 0 || listitem >= RAZX_PREV_COUNT) return 1;
            RazxPrev_Go(playerid, listitem);
        }
    }
    return 1;
}

cmd:create(playerid, params[])
{
    if(!FD(playerid)) return 1;
    return RazxCr_ShowMain(playerid);
}

cmd:preview(playerid, params[])
{
    if(PI[playerid][pAdmin] < 1 || !dostup[playerid]) return 1;
    if(!strcmp(params, "exit", true) && params[0]) return RazxPrev_Leave(playerid);
    return RazxPrev_Show(playerid);
}
