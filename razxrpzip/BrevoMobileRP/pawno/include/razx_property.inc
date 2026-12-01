// ======================================================================================
//  Brevo Mobile RP - property system (business / house / apartment)
//    * buy a business with cash + bank (/buybiz), state shops always sell (state stock)
//    * owners order products (delivered by Razx Logistics after a few minutes)
//    * /buypro inside any shop shows the product list (also the "Products" pop-up)
//    * house upgrade Low -> Medium -> High, apartment upgrade Low -> Medium -> High
//    * phone "Property" app data: dialog bridge 31009 (caption "EM")
//  Commands used by the phone: /razxprop <data|open|order N|withdraw|deposit|price|entry|sell|ad|houseup|aptup>
// ======================================================================================
#if defined _razx_property_included
    #endinput
#endif
#define _razx_property_included

#define RP_DLG_DEPOSIT   31741
#define RP_DLG_ORDER     31742
#define RP_DLG_HOUSEUP   31743
#define RP_DLG_APTUP     31744
#define RP_DLG_DATA      31009

#define RP_UNIT_PRICE    (4)       // $ per product unit
#define RP_ORDER_TIME    (180)     // seconds until the order arrives
#define RP_STATE_STOCK   (5000)    // products a state (unowned) business always has

static RP_OrderQty[200], RP_OrderEnd[200];
static RP_Timer = -1;

// house classes: Low (klass 0), Medium (klass 1/2), High (klass 3/4)
static const RP_HouseUpCost[2] = {300000, 750000};
// apartment types 1 Low, 2 Medium, 3 High
static const RP_AptUpCost[2] = {140000, 380000};
static const RP_ClassName[3][] = {"Low", "Medium", "High"};

stock RP_TypeName(type, dest[], size = sizeof dest)
{
    switch(type)
    {
        case 1, 9: format(dest, size, "24/7 Shop");
        case 2: format(dest, size, "Petrol station");
        case 3: format(dest, size, "Diner");
        case 4: format(dest, size, "Club");
        case 5: format(dest, size, "Bar");
        case 6: format(dest, size, "Clothes store");
        case 7: format(dest, size, "Ammunition");
        case 10: format(dest, size, "Car dealer");
        default: format(dest, size, "Business");
    }
    return 1;
}

stock RP_MaxProd(idx) return (BizzInfo[idx][bType] == 2) ? 50000 : 20000;

stock bool:RP_IsState(idx) return !strcmp(BizzInfo[idx][bOwner], "None", true);

// pay from bank first, then cash. returns 0 if the player can't pay
stock RP_Pay(playerid, amount)
{
    if(amount <= 0) return 1;
    if(PI[playerid][pBank] + PI[playerid][pCash] < amount) return 0;
    new fromBank = (PI[playerid][pBank] >= amount) ? amount : PI[playerid][pBank];
    PI[playerid][pBank] -= fromBank;
    if(amount - fromBank > 0) GiveMoney(playerid, -(amount - fromBank));
    return 1;
}

// a state business always sells: open and with stock
stock RP_StateStock(idx)
{
    if(!RP_IsState(idx)) return 0;
    BizzInfo[idx][bLock] = 0;
    if(BizzInfo[idx][bProduct] < RP_STATE_STOCK) BizzInfo[idx][bProduct] = RP_STATE_STOCK;
    return 1;
}

stock RP_Init()
{
    if(RP_Timer == -1) RP_Timer = SetTimer("RP_Tick", 5000, true);
    return 1;
}

forward RP_Tick();
public RP_Tick()
{
    new now = gettime();
    static last_stock;
    for(new idx = 1; idx <= TOTALBIZZ; idx++)
    {
        if(RP_OrderQty[idx] > 0 && now >= RP_OrderEnd[idx])
        {
            BizzInfo[idx][bProduct] += RP_OrderQty[idx];
            if(BizzInfo[idx][bProduct] > RP_MaxProd(idx)) BizzInfo[idx][bProduct] = RP_MaxProd(idx);
            BizzInfo[idx][bProdStat] = false;
            new owner = GetPlayerID(BizzInfo[idx][bOwner]), t[96];
            if(owner != INVALID_PLAYER_ID && IsPlayerConnected(owner))
            {
                format(t, sizeof(t), "%d products delivered to %s", RP_OrderQty[idx], BizzInfo[idx][bName]);
                RazxHud_Ticket(owner, "ok", "Razx Logistics", t);
                SendClientMessage(owner, 0x3DDC84FF, "[Business] Your product order was delivered.");
            }
            RP_OrderQty[idx] = 0;
            SaveBizz(idx);
        }
    }
    if(now - last_stock >= 60)
    {
        last_stock = now;
        for(new idx = 1; idx <= TOTALBIZZ; idx++) if(RP_IsState(idx) && BizzInfo[idx][bProduct] < RP_STATE_STOCK) RP_StateStock(idx);
    }
    return 1;
}

// business the player stands in (inside its interior), 0 = none
stock RP_BizInside(playerid)
{
    new vw = GetPlayerVirtualWorld(playerid);
    if(vw == 0) return 0;
    for(new idx = 1; idx <= TOTALBIZZ; idx++)
    {
        if(BizzInfo[idx][bVirtual] != vw) continue;
        if(BizzInfo[idx][bType] == 2) continue;
        if(IsPlayerInRangeOfPoint(playerid, 60.0, BizzInfo[idx][bExitx], BizzInfo[idx][bExity], BizzInfo[idx][bExitz])) return idx;
    }
    return 0;
}

// the product list of a business (same menus as the counter)
stock RP_ShowProducts(playerid, idx)
{
    if(BizzInfo[idx][bLock] > 0) return SendClientMessage(playerid, COLOR_GREY, "This business is closed right now.");
    switch(BizzInfo[idx][bType])
    {
        case 1: return MagazineList(playerid, idx);
        case 3: return EatList(playerid, idx);
        case 4, 5: return ClubList(playerid, idx);
        case 6: return BuySkin(playerid, idx);
        case 7: return MagazineAmmoList(playerid, idx);
        case 9: return ActsMagazine(playerid, idx);
        case 10: return ShowAutosalon(playerid, idx);
    }
    return SendClientMessage(playerid, COLOR_GREY, "This business has no product list.");
}

cmd:buypro(playerid, params[])
{
    new idx = RP_BizInside(playerid);
    if(!idx) return SendClientMessage(playerid, COLOR_GREY, "Go inside a shop first (24/7, diner, bar, club, clothes, ammo).");
    return RP_ShowProducts(playerid, idx);
}
alias:buypro("products", "shop");

// ------------------------------------------------------------------ phone data (31009)
stock RP_SendData(playerid)
{
    new out[3600], line[256], tname[24];
    format(out, sizeof(out), "X|%d|%d\n", PI[playerid][pCash], PI[playerid][pBank]);
    if(GetPlayerBizz(playerid) > 0)
    {
        new b = GetPVarInt(playerid, "PlayerBizz");
        RP_TypeName(BizzInfo[b][bType], tname);
        new left = (RP_OrderQty[b] > 0) ? (RP_OrderEnd[b] - gettime()) : 0;
        if(left < 0) left = 0;
        new days = floatround((BizzInfo[b][bMoney] / 100) / 24);
        format(line, sizeof(line), "B|%d|%s|%s|%d|%d|%d|%d|%d|%d|%d|%d|%d|%d|%d|%d\n",
            b, BizzInfo[b][bName], tname, BizzInfo[b][bMoney], BizzInfo[b][bProduct], RP_MaxProd(b), BizzInfo[b][bTill],
            BizzInfo[b][bEnter], BizzInfo[b][bLock] > 0 ? 1 : 0, RP_OrderQty[b], left, BizzInfo[b][bBuyPrice], days, BizzPay[b],
            BizzInfo[b][bType] == 2 ? 1 : 0);
        strcat(out, line);
    }
    new h = PI[playerid][pPhousekey];
    if(h != 255 && h >= 0 && h < MAX_HOUSES && !strcmp(HouseInfo[h][hOwner], PI[playerid][pNames], true))
    {
        new tier = RP_HouseTier(h);
        format(line, sizeof(line), "H|%d|%d|%d|%d|%d|%d\n", h, tier, HouseInfo[h][hValue], tier < 2 ? RP_HouseUpCost[tier] : 0, HouseInfo[h][hLock], HouseInfo[h][hTakings]);
        strcat(out, line);
    }
    new a = PI[playerid][APARTMENT];
    if(a > 0)
    {
        new i = a - 1, ty = ap_info[i][ap_type];
        if(ty < 1) ty = 1;
        if(ty > 3) ty = 3;
        format(line, sizeof(line), "A|%d|%d|%d|%d\n", a, ty, ty < 3 ? RP_AptUpCost[ty - 1] : 0, ap_info[i][ap_closed]);
        strcat(out, line);
    }
    RA_AppendData(playerid, out, sizeof(out));   // auction lots for the phone
    ShowPlayerDialog(playerid, RP_DLG_DATA, DIALOG_STYLE_MSGBOX, "EM", out, "", "");
    return 1;
}

stock RP_HouseTier(h)
{
    switch(HouseInfo[h][hKlass]) { case 0: return 0; case 1, 2: return 1; }
    return 2;
}

// ------------------------------------------------------------------ upgrades
stock RP_HouseUpgrade(playerid)
{
    new h = PI[playerid][pPhousekey];
    if(h == 255 || h < 0 || h >= MAX_HOUSES || strcmp(HouseInfo[h][hOwner], PI[playerid][pNames], true)) return SendClientMessage(playerid, COLOR_GREY, "You don't own a house.");
    new tier = RP_HouseTier(h);
    if(tier >= 2) return SendClientMessage(playerid, COLOR_GREY, "Your house is already High class.");
    if(GetPlayerVirtualWorld(playerid) == h + 50) return SendClientMessage(playerid, COLOR_GREY, "Go outside the house first, then upgrade.");
    new cost = RP_HouseUpCost[tier];
    if(!RP_Pay(playerid, cost)) return SendMes(playerid, COLOR_GREY, "You need $%s (cash + bank).", formatInt(cost));
    if(tier == 0)
    {
        HouseInfo[h][hKlass] = 1;
        HouseInfo[h][hExitx] = 3.1637; HouseInfo[h][hExity] = 208.8916; HouseInfo[h][hExitz] = 1201.9314;
    }
    else
    {
        HouseInfo[h][hKlass] = 3;
        HouseInfo[h][hExitx] = -1138.8965; HouseInfo[h][hExity] = -1097.2928; HouseInfo[h][hExitz] = 1231.2622;
    }
    HouseInfo[h][hInt] = 0;
    HouseInfo[h][hValue] += cost;
    new q[300];
    mysql_format(connects, q, sizeof(q), "UPDATE `"TABLE_HOUSE"` SET `hKlass`='%d',`hExitx`='%f',`hExity`='%f',`hExitz`='%f',`hInt`='0',`hValue`='%d' WHERE `hID`='%d'",
        HouseInfo[h][hKlass], HouseInfo[h][hExitx], HouseInfo[h][hExity], HouseInfo[h][hExitz], HouseInfo[h][hValue], h);
    mysql_tquery(connects, q, "", "");
    new t[96];
    format(t, sizeof(t), "House upgraded to %s class", RP_ClassName[tier + 1]);
    RazxHud_Ticket(playerid, "ok", "Property", t);
    SendMes(playerid, 0x3DDC84FF, "[House] Upgraded to %s class for $%s.", RP_ClassName[tier + 1], formatInt(cost));
    return RP_SendData(playerid);
}

stock RP_AptUpgrade(playerid)
{
    new a = PI[playerid][APARTMENT];
    if(a <= 0) return SendClientMessage(playerid, COLOR_GREY, "You don't own an apartment.");
    new i = a - 1, ty = ap_info[i][ap_type];
    if(ty >= 3) return SendClientMessage(playerid, COLOR_GREY, "Your apartment is already High class.");
    if(ty < 1) ty = 1;
    if(GetPlayerVirtualWorld(playerid) == ap_info[i][ap_id]) return SendClientMessage(playerid, COLOR_GREY, "Leave the apartment first, then upgrade.");
    new cost = RP_AptUpCost[ty - 1];
    if(!RP_Pay(playerid, cost)) return SendMes(playerid, COLOR_GREY, "You need $%s (cash + bank).", formatInt(cost));
    ap_info[i][ap_type] = ty + 1;
    if(IsValidDynamicPickup(ap_info[i][ap_exit_pickup])) DestroyDynamicPickup(ap_info[i][ap_exit_pickup]);
    switch(ap_info[i][ap_type])
    {
        case 2: ap_info[i][ap_exit_pickup] = CreateDynamicPickup(1318, 23, apartment_exit_medium[0], apartment_exit_medium[1], apartment_exit_medium[2], -1, -1);
        default: ap_info[i][ap_exit_pickup] = CreateDynamicPickup(1318, 23, apartment_exit_top[0], apartment_exit_top[1], apartment_exit_top[2], -1, -1);
    }
    new q[128];
    mysql_format(connects, q, sizeof(q), "UPDATE `apartment` SET `a_type`='%d' WHERE `a_id`='%d'", ap_info[i][ap_type], ap_info[i][ap_id]);
    mysql_tquery(connects, q, "", "");
    new t[96];
    format(t, sizeof(t), "Apartment upgraded to %s class", RP_ClassName[ty]);
    RazxHud_Ticket(playerid, "ok", "Property", t);
    SendMes(playerid, 0x3DDC84FF, "[Apartment] Upgraded to %s class for $%s.", RP_ClassName[ty], formatInt(cost));
    return RP_SendData(playerid);
}

// ------------------------------------------------------------------ business control
stock RP_Order(playerid, qty)
{
    if(GetPlayerBizz(playerid) == 0) return SendClientMessage(playerid, COLOR_GREY, "You don't own a business.");
    new b = GetPVarInt(playerid, "PlayerBizz");
    if(RP_OrderQty[b] > 0) return SendClientMessage(playerid, COLOR_GREY, "An order is already on the way. Wait for the delivery.");
    new room = RP_MaxProd(b) - BizzInfo[b][bProduct];
    if(room <= 0) return SendClientMessage(playerid, COLOR_GREY, "The storage is full.");
    if(qty > room) qty = room;
    if(qty < 50) return SendClientMessage(playerid, COLOR_GREY, "Minimum order is 50 products.");
    new cost = qty * RP_UNIT_PRICE;
    if(!RP_Pay(playerid, cost)) return SendMes(playerid, COLOR_GREY, "You need $%s (cash + bank) for %d products.", formatInt(cost), qty);
    RP_OrderQty[b] = qty;
    RP_OrderEnd[b] = gettime() + RP_ORDER_TIME;
    BizzInfo[b][bProdStat] = true;
    SendMes(playerid, 0x3DDC84FF, "[Business] Ordered %d products for $%s. Delivery in %d minutes.", qty, formatInt(cost), RP_ORDER_TIME / 60);
    RazxHud_Ticket(playerid, "money", "Order placed", "Razx Logistics is on the way");
    return RP_SendData(playerid);
}

cmd:razxprop(playerid, params[])
{
    new act[16], arg;
    if(sscanf(params, "s[16]D(0)", act, arg)) return RP_SendData(playerid);
    if(!strcmp(act, "data", true)) return RP_SendData(playerid);
    if(!strcmp(act, "houseup", true))
        return ShowPlayerDialog(playerid, RP_DLG_HOUSEUP, DIALOG_STYLE_MSGBOX, "{FF2D55}Razx {FFFFFF}| House upgrade", "{FFFFFF}Upgrade your house to the next class?\nThe money is taken from your bank first, then cash.\nThe new interior is ready right away.", "Upgrade", "Cancel");
    if(!strcmp(act, "aptup", true))
        return ShowPlayerDialog(playerid, RP_DLG_APTUP, DIALOG_STYLE_MSGBOX, "{FF2D55}Razx {FFFFFF}| Apartment upgrade", "{FFFFFF}Upgrade your apartment to the next class?\nThe money is taken from your bank first, then cash.", "Upgrade", "Cancel");

    if(GetPlayerBizz(playerid) == 0) return SendClientMessage(playerid, COLOR_GREY, "You don't own a business.");
    new b = GetPVarInt(playerid, "PlayerBizz");
    if(!strcmp(act, "open", true))
    {
        if(BizzInfo[b][bLock] == 0)
        {
            BizzInfo[b][bLock] = 1;
            SendClientMessage(playerid, 0xFFC23DFF, "[Business] Closed. Customers can't buy now.");
        }
        else
        {
            if(BizzInfo[b][bProduct] < 50) return SendClientMessage(playerid, COLOR_GREY, "Order products first (min 50 in stock).");
            BizzInfo[b][bLock] = 0;
            BizzInfo[b][bLockTime] = 0;
            SendClientMessage(playerid, 0x3DDC84FF, "[Business] Open. Keep products in stock.");
        }
        SaveBizz(b);
        UpdateBizz(b);
        return RP_SendData(playerid);
    }
    if(!strcmp(act, "order", true))
    {
        if(arg <= 0)
        {
            new t[200];
            format(t, sizeof(t), "{FFFFFF}How many products?\nPrice: {3DDC84}$%d{FFFFFF} per product\nIn stock: %d / %d\nDelivery: %d minutes", RP_UNIT_PRICE, BizzInfo[b][bProduct], RP_MaxProd(b), RP_ORDER_TIME / 60);
            return ShowPlayerDialog(playerid, RP_DLG_ORDER, DIALOG_STYLE_INPUT, "{FF2D55}Razx {FFFFFF}| Order products", t, "Order", "Cancel");
        }
        return RP_Order(playerid, arg);
    }
    if(!strcmp(act, "withdraw", true)) return ShowPlayerDialog(playerid, 9156, 1, "Withdraw", "Enter amount to withdraw:", "Accept", "Cancel");
    if(!strcmp(act, "deposit", true)) return ShowPlayerDialog(playerid, RP_DLG_DEPOSIT, DIALOG_STYLE_INPUT, "{FF2D55}Razx {FFFFFF}| Deposit", "{FFFFFF}Amount to put into the business balance\n(pays the business rent, from your cash):", "Deposit", "Cancel");
    if(!strcmp(act, "price", true)) return ShowPlayerDialog(playerid, 9157, 1, "Price", "Enter item price in percent:", "Accept", "Cancel");
    if(!strcmp(act, "entry", true)) return ShowPlayerDialog(playerid, 9158, 1, "Price", "Enter entry price in rub.:", "Accept", "Cancel");
    if(!strcmp(act, "sell", true))
    {
        new t[256];
        format(t, sizeof(t), "{FFFFFF}Sell %s to the state?\n\nYou get: {3DDC84}$%s{FFFFFF} (half the price) + business balance {3DDC84}$%s\n{FFFFFF}The money goes to your bank account.",
            BizzInfo[b][bName], formatInt(BizzInfo[b][bBuyPrice] / 2), formatInt(BizzInfo[b][bMoney]));
        return ShowPlayerDialog(playerid, 9159, 0, "Sell business", t, "Sell", "Cancel");
    }
    if(!strcmp(act, "ad", true)) return PC_EmulateCommand(playerid, "/business");
    return RP_SendData(playerid);
}

stock RP_OnDialog(playerid, dialogid, response, listitem, inputtext[])
{
    #pragma unused listitem
    switch(dialogid)
    {
        case RP_DLG_ORDER: if(response) RP_Order(playerid, strval(inputtext));
        case RP_DLG_DEPOSIT:
        {
            if(!response || GetPlayerBizz(playerid) == 0) return 1;
            new b = GetPVarInt(playerid, "PlayerBizz"), amount = strval(inputtext);
            if(amount < 1 || amount > PI[playerid][pCash]) return SendClientMessage(playerid, COLOR_GREY, "Wrong amount (cash only).");
            GiveMoney(playerid, -amount);
            BizzInfo[b][bMoney] += amount;
            SaveBizz(b);
            SendMes(playerid, 0x3DDC84FF, "[Business] Deposited $%s. Balance: $%s", formatInt(amount), formatInt(BizzInfo[b][bMoney]));
            RP_SendData(playerid);
        }
        case RP_DLG_HOUSEUP: if(response) RP_HouseUpgrade(playerid);
        case RP_DLG_APTUP: if(response) RP_AptUpgrade(playerid);
    }
    return 1;
}
