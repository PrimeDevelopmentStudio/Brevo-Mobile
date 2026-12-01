/*
    razx_menu.inc  -  Brevo Mobile RP: every player action without typing commands.
    Generated from brp.pwn. The MENU button in the game client sends /endlessmenu.
    Each entry runs the existing command (PC_EmulateCommand), so the original logic is unchanged.
    Commands that need values (an id, an amount...) ask for them in an input box.
*/
#if defined _razx_menu_included
    #endinput
#endif
#define _razx_menu_included

#define EM_DIALOG_MAIN   31510
#define EM_DIALOG_LIST   31511
#define EM_DIALOG_INPUT  31512
#define EM_MAX_ROWS      90

// stop walking at a door / counter / job point and its ALT action runs by itself (1 = on, 0 = off)
#define EM_AUTO_ALT      0   // replaced by the action pop-up (EM_POPUPS)
#define EM_POPUPS        1   // context pop-up with a button instead of ALT / Y / N

enum E_EM_ITEM { emCat, emCmd[20], emUsage[64] }

static EM_CatNames[][] = {
    "Chat & roleplay",
    "Phone",
    "Money & bank",
    "Vehicles",
    "House & business",
    "Job & faction",
    "Family",
    "Games & fun",
    "Other"
};

static EM_Items[][E_EM_ITEM] = {
    {0, "animlist", "/animlist [...]"},
    {0, "b", "/b [...]"},
    {0, "box", ""},
    {0, "divorce", ""},
    {0, "do", "/do [...]"},
    {0, "fgstyle", ""},
    {0, "fight", "/fight [...]"},
    {0, "hi", "/hi [id]"},
    {0, "kickbox", ""},
    {0, "kiss", "/kiss [...]"},
    {0, "kongfu", ""},
    {0, "me", "/me [...]"},
    {0, "myskill", "/myskill [...]"},
    {0, "mystyle", ""},
    {0, "present", "/present [...]"},
    {0, "propose", "/propose [...]"},
    {0, "shout", "/shout [...]"},
    {0, "skill", "/skill [...]"},
    {0, "todo", "/todo [phrase*action]"},
    {0, "try", "/try [...]"},
    {0, "wisper", "/wisper [...]"},
    {0, "witness", "/witness [...]"},
    {1, "call", "/call [...]"},
    {1, "directory", ""},
    {1, "givephone", "/givephone [...]"},
    {1, "hangup", ""},
    {1, "number", "/number [...]"},
    {1, "pickup", ""},
    {1, "sms", "/sms [id] [text]"},
    {1, "takephone", "/takephone [...]"},
    {1, "time", ""},
    {2, "atm", ""},
    {2, "bank", ""},
    {2, "bankup", ""},
    {2, "donate", ""},
    {2, "donaterub", ""},
    {2, "everyprize", ""},
    {2, "listprize", ""},
    {2, "pay", "/pay [id] [amount]"},
    {2, "prizeday", ""},
    {2, "rewards", ""},
    {2, "withdraw", "/withdraw [...]"},
    {3, "breakcar", ""},
    {3, "car", ""},
    {3, "car_music", ""},
    {3, "carm", ""},
    {3, "carmat", ""},
    {3, "ceject", "/ceject [...]"},
    {3, "dropcar", ""},
    {3, "eject", "/eject [...]"},
    {3, "en", ""},
    {3, "fill", ""},
    {3, "fillcar", ""},
    {3, "getmycar", ""},
    {3, "light", ""},
    {3, "limit", "/limit [speed]"},
    {3, "lock", ""},
    {3, "nismo", ""},
    {3, "park", "/park [...]"},
    {3, "ptune", ""},
    {3, "refill", "/refill [...]"},
    {3, "remcar", ""},
    {3, "repair", "/repair [...]"},
    {3, "sellcar", ""},
    {3, "sellmycar", ""},
    {3, "strobs", ""},
    {3, "trailer", ""},
    {3, "untrailer", ""},
    {3, "window", ""},
    {4, "backskin", ""},
    {4, "bizlist", ""},
    {4, "bizlock", ""},
    {4, "bizwar", ""},
    {4, "business", ""},
    {4, "buyskin", ""},
    {4, "changeapartment", "/changeapartment [id] [price]"},
    {4, "changeskin", "/changeskin [player id]"},
    {4, "enter", ""},
    {4, "exit", ""},
    {4, "exitgarage", ""},
    {4, "exitskin", ""},
    {4, "gethome", "/gethome [house id]"},
    {4, "healhouse", ""},
    {4, "home", ""},
    {4, "leave", ""},
    {4, "nextskin", ""},
    {4, "sellapartment", ""},
    {4, "sellhouse", "/sellhouse [player ID] [Price])  Warning! You only get half "},
    {5, "accept", "/accept [...]"},
    {5, "advertise", "/advertise [...]"},
    {5, "arrest", "/arrest [...]"},
    {5, "bankdoor", ""},
    {5, "change", "/change [...]"},
    {5, "crashcuff", "/crashcuff [...]"},
    {5, "cuff", "/cuff [...]"},
    {5, "ddrug", "/ddrug [drug id] [amount]"},
    {5, "demote", "/demote [...]"},
    {5, "departments", "/departments [...]"},
    {5, "dgun", ""},
    {5, "drugs", "/drugs [...]"},
    {5, "duty", ""},
    {5, "f", "/f [...]"},
    {5, "fare", "/fare [...]"},
    {5, "find", ""},
    {5, "finds", "/finds [id]"},
    {5, "free", "/free [...]"},
    {5, "frisk", "/frisk [...]"},
    {5, "getgun", ""},
    {5, "getweapon", ""},
    {5, "givecopkeys", "/givecopkeys [id]"},
    {5, "givedrug", "/givedrug [player id] [drug id] [amount]"},
    {5, "gofbi", ""},
    {5, "government", "/government [...]"},
    {5, "gps", ""},
    {5, "heal", "/heal [...]"},
    {5, "healaddict", "/healaddict [id]"},
    {5, "healme", ""},
    {5, "hotdog", "/hotdog [...]"},
    {5, "iinvite", "/iinvite [...]"},
    {5, "invite", "/invite [...]"},
    {5, "klyap", "/klyap [...]"},
    {5, "klyapoff", ""},
    {5, "licenses", "/licenses [...]"},
    {5, "live", "/live [...]"},
    {5, "lomka", "/lomka [...]"},
    {5, "mafiabalance", ""},
    {5, "mafiabankput", "/mafiabankput [...]"},
    {5, "mafiawithdraw", "/mafiawithdraw [amount]"},
    {5, "mask", ""},
    {5, "megaphone", "/megaphone [...]"},
    {5, "menu", ""},
    {5, "mmenu", ""},
    {5, "nalog", "/nalog [...]"},
    {5, "narkoz", "/narkoz [id]"},
    {5, "news", "/news [...]"},
    {5, "newswithdraw", "/newswithdraw [...]"},
    {5, "pdrug", ""},
    {5, "pgun", ""},
    {5, "plant", ""},
    {5, "putkazna", "/putkazna [...]"},
    {5, "radio", "/radio [...]"},
    {5, "rang", "/rang [id] [rank]"},
    {5, "robbank", ""},
    {5, "shield", ""},
    {5, "showmedcard", "/showmedcard [...]"},
    {5, "showpass", "/showpass [...]"},
    {5, "showudost", "/showudost [...]"},
    {5, "suspect", "/suspect [...]"},
    {5, "take", ""},
    {5, "takekazna", "/takekazna [...]"},
    {5, "tazer", "/tazer [1/2/3]"},
    {5, "ticket", "/ticket [id] [price] [reason]"},
    {5, "tie", "/tie [...]"},
    {5, "uncuff", "/uncuff [...]"},
    {5, "uninvite", "/uninvite [id] [reason]"},
    {5, "untie", "/untie [...]"},
    {5, "vipad", "/vipad [...]"},
    {5, "wanted", ""},
    {6, "cfamily", ""},
    {6, "fam", "/fam [...]"},
    {6, "family", ""},
    {6, "faminvite", "/faminvite [...]"},
    {6, "famuninvite", "/famuninvite [...]"},
    {6, "topfam", ""},
    {7, "dice", "/dice [player id] [bet]"},
    {7, "dm", ""},
    {7, "dmexit", ""},
    {7, "or_cancel", ""},
    {7, "orel", "/orel [player id] [bet]"},
    {7, "play", ""},
    {7, "race", "/race [player id] [bet]"},
    {7, "racelist", ""},
    {7, "reshka", "/reshka [player id] [bet]"},
    {8, "back", ""},
    {8, "clist", ""},
    {8, "dj", ""},
    {8, "gomp", ""},
    {8, "hm", ""},
    {8, "id", "/id [...]"},
    {8, "no", ""},
    {8, "plist", ""},
    {8, "complaint", ""},
    {8, "report", ""},
    {8, "viphelp", ""},
    {8, "vips", ""},
    {8, "voice", ""},
    {8, "weather", "/weather [...]"},
    {8, "yes", ""}
};


new EM_Rows[MAX_PLAYERS][EM_MAX_ROWS];
new EM_RowCount[MAX_PLAYERS];
new EM_Cat[MAX_PLAYERS];
new EM_Pending[MAX_PLAYERS];
new bool:EM_Moving[MAX_PLAYERS];
new Float:EM_LastAuto[MAX_PLAYERS][3];
new EM_Timer = -1;
new EM_PopupTimer = -1;
new EM_PopSig[MAX_PLAYERS][128];
new EM_LastSat[MAX_PLAYERS];

forward EM_PopupTick();

forward EM_AutoTick();

stock EM_Reset(playerid)
{
    EM_RowCount[playerid] = 0;
    EM_Cat[playerid] = 0;
    EM_Pending[playerid] = -1;
    EM_Moving[playerid] = false;
    EM_LastAuto[playerid][0] = 99999.0;
    EM_LastAuto[playerid][1] = 99999.0;
    EM_LastAuto[playerid][2] = 99999.0;
    EM_PopSig[playerid][0] = 0;
    EM_LastSat[playerid] = -1;
    return 1;
}

stock EM_Init()
{
    #if EM_AUTO_ALT == 1
        if(EM_Timer == -1) EM_Timer = SetTimer("EM_AutoTick", 800, true);
    #endif
    #if EM_POPUPS == 1
        if(EM_PopupTimer == -1) EM_PopupTimer = SetTimer("EM_PopupTick", 600, true);
    #endif
    printf("[RAZX] Player menu ready (%d actions)", sizeof(EM_Items));
    return 1;
}

stock EM_ShowMain(playerid)
{
    new str[700];
    str = "{22D3EE}Main menu\n{FFFFFF}Use this place (ALT)\n{34D399}Accept offer (Y)\n{FF4D6D}Decline offer (N)";
    for(new i = 0; i < sizeof(EM_CatNames); i++) format(str, sizeof(str), "%s\n{FFFFFF}%s", str, EM_CatNames[i]);
    SPD(playerid, EM_DIALOG_MAIN, DIALOG_STYLE_LIST, "Brevo Mobile RP - Menu", str, "Open", "Close");
    return 1;
}

stock EM_ShowCategory(playerid, cat)
{
    new str[3800], row[100], n = 0;
    for(new i = 0; i < sizeof(EM_Items) && n < EM_MAX_ROWS; i++)
    {
        if(EM_Items[i][emCat] != cat) continue;
        if(EM_Items[i][emUsage][0]) format(row, sizeof(row), "{FFFFFF}%s", EM_Items[i][emUsage]);
        else format(row, sizeof(row), "{FFFFFF}/%s", EM_Items[i][emCmd]);
        if(n > 0) strcat(str, "\n");
        strcat(str, row);
        EM_Rows[playerid][n] = i;
        n++;
    }
    EM_RowCount[playerid] = n;
    EM_Cat[playerid] = cat;
    if(n == 0) return EM_ShowMain(playerid);
    new caption[48];
    format(caption, sizeof(caption), "%s", EM_CatNames[cat]);
    SPD(playerid, EM_DIALOG_LIST, DIALOG_STYLE_LIST, caption, str, "Run", "Back");
    return 1;
}

stock EM_Run(playerid, item, const args[])
{
    new cmd[160];
    if(args[0]) format(cmd, sizeof(cmd), "/%s %s", EM_Items[item][emCmd], args);
    else format(cmd, sizeof(cmd), "/%s", EM_Items[item][emCmd]);
    PC_EmulateCommand(playerid, cmd);
    return 1;
}

stock EM_AskInput(playerid, item)
{
    EM_Pending[playerid] = item;
    new info[200];
    format(info, sizeof(info), "{FFFFFF}Enter the values for {22D3EE}/%s\n\n{9CA3AF}%s", EM_Items[item][emCmd], EM_Items[item][emUsage]);
    SPD(playerid, EM_DIALOG_INPUT, DIALOG_STYLE_INPUT, "Brevo Mobile RP", info, "Run", "Back");
    return 1;
}

// returns 1 when the dialog belonged to this menu
stock EM_OnDialogResponse(playerid, dialogid, response, listitem, inputtext[])
{
    switch(dialogid)
    {
        case EM_DIALOG_MAIN:
        {
            if(!response) return 1;
            switch(listitem)
            {
                case 0: PC_EmulateCommand(playerid, "/mainmenu");
                case 1: CallLocalFunction("OnPlayerKeyStateChange", "ddd", playerid, KEY_WALK, 0);
                case 2: CallLocalFunction("OnPlayerKeyStateChange", "ddd", playerid, KEY_YES, 0);
                case 3: CallLocalFunction("OnPlayerKeyStateChange", "ddd", playerid, KEY_NO, 0);
                default:
                {
                    new cat = listitem - 4;
                    if(cat >= 0 && cat < sizeof(EM_CatNames)) EM_ShowCategory(playerid, cat);
                }
            }
            return 1;
        }
        case EM_DIALOG_LIST:
        {
            if(!response) return EM_ShowMain(playerid);
            if(listitem < 0 || listitem >= EM_RowCount[playerid]) return 1;
            new item = EM_Rows[playerid][listitem];
            if(EM_Items[item][emUsage][0]) EM_AskInput(playerid, item);
            else EM_Run(playerid, item, "");
            return 1;
        }
        case EM_DIALOG_INPUT:
        {
            new item = EM_Pending[playerid];
            EM_Pending[playerid] = -1;
            if(!response || item < 0 || item >= sizeof(EM_Items)) return EM_ShowCategory(playerid, EM_Cat[playerid]);
            new args[128], n = 0;
            for(new i = 0; inputtext[i] != 0 && n < sizeof(args) - 1; i++)
            {
                if(inputtext[i] >= ' ') { args[n] = inputtext[i]; n++; }
            }
            args[n] = 0;
            EM_Run(playerid, item, args);
            return 1;
        }
    }
    return 0;
}

CMD:endlessmenu(playerid, params[])
{
    return EM_ShowMain(playerid);
}

// "automatic at places": when a player stops walking at a new spot, its ALT action runs
// (business counters, job start points, couriers, benches...). Each spot fires once until the player
// moves more than 2.5 m away from it.
public EM_AutoTick()
{
    new Float:vx, Float:vy, Float:vz, Float:x, Float:y, Float:z, Float:dx, Float:dy, Float:dz;
    foreach(new i : Player)
    {
        if(!gPlayerLogged[i] || GetPlayerState(i) != PLAYER_STATE_ONFOOT)
        {
            EM_Moving[i] = false;
            continue;
        }
        GetPlayerVelocity(i, vx, vy, vz);
        if(vx * vx + vy * vy > 0.0004)
        {
            EM_Moving[i] = true;
            continue;
        }
        if(!EM_Moving[i]) continue;
        EM_Moving[i] = false;

        GetPlayerPos(i, x, y, z);
        dx = x - EM_LastAuto[i][0];
        dy = y - EM_LastAuto[i][1];
        dz = z - EM_LastAuto[i][2];
        if(dx * dx + dy * dy + dz * dz < 6.25) continue;
        EM_LastAuto[i][0] = x;
        EM_LastAuto[i][1] = y;
        EM_LastAuto[i][2] = z;
        CallLocalFunction("OnPlayerKeyStateChange", "ddd", i, KEY_WALK, 0);
    }
    return 1;
}


// ------------------------------------------------------------------------------------------------
// Action pop-up: the game client shows a small panel ("24/7 Store  [Buy]") instead of needing ALT / Y / N.
// Server -> client: chat line "~em~pop|title|button1|action1|button2|action2" or "~em~hide"
// (the client hides these lines from the chat). Client -> server: /endlessact <1 ALT | 2 Y | 3 N>
// ------------------------------------------------------------------------------------------------
stock EM_SetPopup(playerid, const title[], const b1[], a1, const b2[], a2)
{
    new msg[128];
    if(!title[0]) msg = "~em~hide";
    else format(msg, sizeof(msg), "~em~pop|%s|%s|%d|%s|%d", title, b1, a1, b2, a2);
    if(EM_PopSig[playerid][0] && !strcmp(msg, EM_PopSig[playerid])) return 1;   // unchanged
    format(EM_PopSig[playerid], 128, "%s", msg);
    SendClientMessage(playerid, 0xFFFFFFFF, msg);
    return 1;
}

stock EM_UpdatePopup(i)
{
    // offers from other players (trade, handshake, ...) - was Y / N
    if(PI[i][pTargetAction] > 0) return EM_SetPopup(i, "Offer received", "Accept", 2, "Decline", 3);

    if(GetPlayerState(i) != PLAYER_STATE_ONFOOT) return EM_SetPopup(i, "", "", 0, "", 0);

    // business counters (same check as the ALT handler)
    for(new idx = 1; idx <= TOTALBIZZ; idx++)
    {
        if(GetPlayerVirtualWorld(i) != BizzInfo[idx][bVirtual]) continue;
        if(!IsPlayerInRangeOfPoint(i, 2.5, BizzInfo[idx][bMenux], BizzInfo[idx][bMenuy], BizzInfo[idx][bMenuz])) continue;
        if(BizzInfo[idx][bLock] > 0) return EM_SetPopup(i, "Business closed", "OK", 1, "", 0);
        switch(BizzInfo[idx][bType])
        {
            case 1: return EM_SetPopup(i, "24/7 Store", "Purchase", 1, "", 0);
            case 3: return EM_SetPopup(i, "Food", "Order", 1, "", 0);
            case 4, 5: return EM_SetPopup(i, "Bar", "Menu", 1, "", 0);
            case 6: return EM_SetPopup(i, "Clothes shop", "Change clothes", 1, "", 0);
            case 7: return EM_SetPopup(i, "Ammunition", "Buy", 1, "", 0);
            case 9: return EM_SetPopup(i, "Shop", "Open", 1, "", 0);
            case 10: return EM_SetPopup(i, "Car dealership", "Browse cars", 1, "", 0);
        }
        return EM_SetPopup(i, "Business", "Open", 1, "", 0);
    }

    // inside a shop: product list from anywhere in the room (also /buypro)
    new rb = RP_BizInside(i);
    if(rb) return EM_SetPopup(i, "Shop", "Products", 7, "", 0);

    // business for sale at its entrance
    if(GetPlayerVirtualWorld(i) == 0)
    {
        for(new idx = 1; idx <= TOTALBIZZ; idx++)
        {
            if(!RP_IsState(idx)) continue;
            if(IsPlayerInRangeOfPoint(i, 3.0, BizzInfo[idx][bEntrx], BizzInfo[idx][bEntry], BizzInfo[idx][bEntrz]))
                return EM_SetPopup(i, "Business for sale", "Buy", 6, "", 0);
        }
    }

    // apartment hallway lift (Razx hallway)
    if(IsPlayerInRangeOfPoint(i, 1.8, RAZX_LIFT_POS)) return EM_SetPopup(i, "Lift", "Choose floor", 1, "", 0);

    // job start points
    for(new g = 0; g < START_JOB; g++)
    {
        if(!IsPlayerInRangeOfPoint(i, 2.0, start_job[g][0], start_job[g][1], start_job[g][2])) continue;
        if(GetPVarInt(i, "InJob") == 1) return EM_SetPopup(i, "Loader job", "Finish work", 1, "", 0);
        return EM_SetPopup(i, "Loader job", "Start work", 1, "", 0);
    }

    // courier point
    if(IsPlayerInRangeOfPoint(i, 2.0, -42.7930, 921.9846, 12.0020)) return EM_SetPopup(i, "Courier", "Open", 1, "", 0);

    // house doors (were /enter and /exit)
    new vw = GetPlayerVirtualWorld(i);
    for(new h = 0; h < sizeof(HouseInfo); h++)
    {
        if(vw == 0 && IsPlayerInRangeOfPoint(i, 2.0, HouseInfo[h][hEntrancex], HouseInfo[h][hEntrancey], HouseInfo[h][hEntrancez]))
        {
            if(PI[i][pPhousekey] == h) return EM_SetPopup(i, "Your house", "Enter", 4, "", 0);
            if(HouseInfo[h][hLock] == 0) return EM_SetPopup(i, "House", "Enter", 4, "", 0);
            return EM_SetPopup(i, "House - locked", "Try the door", 4, "", 0);
        }
        if(vw == h + 50 && IsPlayerInRangeOfPoint(i, 2.0, HouseInfo[h][hExitx], HouseInfo[h][hExity], HouseInfo[h][hExitz]))
            return EM_SetPopup(i, "Front door", "Go outside", 5, "", 0);
    }

    // seats
    for(new d = 0; d < TOTALDOWNS; d++)
    {
        if(!IsPlayerInRangeOfPoint(i, 1.0, SeatDownX[d], SeatDownY[d], SeatDownZ[d])) continue;
        if(GetPVarInt(i, "seat") == 1) return EM_SetPopup(i, "Seat", "Stand up", 1, "", 0);
        return EM_SetPopup(i, "Seat", "Sit down", 1, "", 0);
    }

    return EM_SetPopup(i, "", "", 0, "", 0);
}

// hunger for the HUD food bar (the client expects: id 251, uint16 0x29, float hunger, float drink)
stock EM_SendSatiety(playerid, value)
{
    new BitStream:bs = BS_New();
    BS_WriteValue(bs, PR_UINT8, PACKET_CUSTOMRPC, PR_UINT16, 0x29, PR_FLOAT, float(value), PR_FLOAT, 100.0);
    BS_Send(bs, playerid, PR_HIGH_PRIORITY, PR_RELIABLE);
    BS_Delete(bs);
    return 1;
}

public EM_PopupTick()
{
    foreach(new i : Player)
    {
        if(!gPlayerLogged[i]) continue;
        if(PI[i][pSatiety] != EM_LastSat[i])
        {
            EM_LastSat[i] = PI[i][pSatiety];
            EM_SendSatiety(i, PI[i][pSatiety]);
        }
        EM_UpdatePopup(i);
    }
    return 1;
}

CMD:endlessact(playerid, params[])
{
    new a = strval(params);
    switch(a)
    {
        case 1: CallLocalFunction("OnPlayerKeyStateChange", "ddd", playerid, KEY_WALK, 0);
        case 2: CallLocalFunction("OnPlayerKeyStateChange", "ddd", playerid, KEY_YES, 0);
        case 3: CallLocalFunction("OnPlayerKeyStateChange", "ddd", playerid, KEY_NO, 0);
        case 4: PC_EmulateCommand(playerid, "/enter");   // house door
        case 5: PC_EmulateCommand(playerid, "/exit");    // leave house
        case 6: PC_EmulateCommand(playerid, "/buybiz");  // buy a state business
        case 7: PC_EmulateCommand(playerid, "/buypro");  // shop product list
    }
    EM_PopSig[playerid][0] = 0;   // re-evaluate and re-send on the next tick
    return 1;
}
