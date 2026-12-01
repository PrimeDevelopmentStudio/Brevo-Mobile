/*
    razx_reports.inc  -  Brevo Mobile RP (included at the end of brp.pwn)

    1) LOGIN WITHOUT A WEBSITE
       The game client sends  /endlesskey <key> <sex> <age> <region> [email]  right after connecting.
       The key is a secret made by the launcher for every character and stays on that phone.
       First join of a name: the key is saved (table razx_charkeys) and the game profile is created.
       Next joins: the key must match, then the profile is loaded. No password, no registration dialogs.
       A launcher ticket (/endlessauth, only when a website/API is used) still works as before.

    2) PLAYER REPORTS IN THE GAME   (/complaint, also in the MENU button)
       Players: new report (violator, rule, description, screenshot/video link) + their own reports.
       Admins (pAdmin > 0): the same report window shows the buttons to answer it
       (Accept / Reject / In review / Reply). Players only see the answer, no buttons.
       Table razx_reports (created automatically).
*/

#if defined _razx_reports_included
    #endinput
#endif
#define _razx_reports_included

#define RR_DLG_MAIN         31680
#define RR_DLG_VIOLATOR     31681
#define RR_DLG_RULE         31682
#define RR_DLG_DESC         31683
#define RR_DLG_PROOF        31684
#define RR_DLG_CONFIRM      31685
#define RR_DLG_LIST         31686
#define RR_DLG_VIEW         31687
#define RR_DLG_ACTION       31688
#define RR_DLG_TEXT         31689

#define RR_MAX_OPEN         3       // open reports per player at the same time
#define RR_LIST_MAX         20

#define RR_COLOR            0xFF2D55FF
#define RR_TAG              "{FF2D55}[Reports]{FFFFFF} "

new const RR_Rules[][] = {
    "01. General rules", "02. Complaint rules", "03. Green zone", "04. Roleplay (RP) rules",
    "05. Leaders and deputies", "06. State organizations", "07. Family and gang rules",
    "08. Organization events", "09. OCG rules", "10. Property war", "11. Battle for the VAN",
    "12. Robbery and crime", "13. Vehicles and driving", "14. Administrative rules",
    "15. Account and security", "16. Punishments", "Other / not listed"
};

new RR_ListIds[MAX_PLAYERS][RR_LIST_MAX];
new RR_ListCount[MAX_PLAYERS];

// ================================================================================== init

stock RazxRep_Init()
{
    mysql_tquery(connects, "CREATE TABLE IF NOT EXISTS `razx_charkeys` (\
`name` VARCHAR(24) NOT NULL PRIMARY KEY, `key_hash` CHAR(64) NOT NULL, \
`created` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP)", "", "");
    mysql_tquery(connects, "CREATE TABLE IF NOT EXISTS `razx_reports` (\
`id` INT NOT NULL AUTO_INCREMENT PRIMARY KEY, `reporter` VARCHAR(24) NOT NULL, `violator` VARCHAR(24) NOT NULL, \
`rule` TINYINT NOT NULL DEFAULT 0, `description` VARCHAR(255) NOT NULL, `proof` VARCHAR(160) NOT NULL DEFAULT '', \
`status` TINYINT NOT NULL DEFAULT 0, `verdict` VARCHAR(120) NOT NULL DEFAULT '', `admin` VARCHAR(24) NOT NULL DEFAULT '', \
`seen` TINYINT NOT NULL DEFAULT 1, `created` DATETIME NOT NULL, `answered` DATETIME NULL, \
KEY `rep` (`reporter`), KEY `st` (`status`))", "", "");
    return 1;
}

// ================================================================================== 1) key login

stock RazxKey_Valid(const key[])
{
    new len = strlen(key);
    if(len < 16 || len > 32) return 0;
    for(new i = 0; i < len; i++)
    {
        switch(key[i])
        {
            case '0'..'9', 'a'..'z', 'A'..'Z': {}
            default: return 0;
        }
    }
    return 1;
}

// sent automatically by the game client (net/netrpc.cpp -> SendLauncherCharacterKey)
CMD:endlesskey(playerid, params[])
{
    printf("[RazxKey] %d %s: /endlesskey received (state %d, logged %d, ban checked %d)", playerid, PI[playerid][pNames], LauncherAuth[playerid][LA_STATE], gPlayerLogged[playerid], LauncherAuth[playerid][LA_BAN_CHECKED]);
    if(gPlayerLogged[playerid] || LauncherAuth[playerid][LA_STATE] != LA_STATE_WAIT) return 1;
    if(GetPVarType(playerid, "RazxKey") != 0) return 1;     // one key per connection

    new key[40], sex, age, region, email[64];
    if(sscanf(params, "s[40]D(1)D(18)D(1)S()[64]", key, sex, age, region, email))
    {
        printf("[RazxKey] %d: bad /endlesskey params '%s'", playerid, params);
        return LauncherAuth_Reject(playerid, "The game did not send the character key. Open the game from the Brevo Mobile RP launcher.");
    }
    if(!RazxKey_Valid(key)) return LauncherAuth_Reject(playerid, "Invalid character key. Create the character again in the launcher.");

    SetPVarString(playerid, "RazxKey", key);
    LauncherAuth[playerid][LA_SEX] = (sex == 2) ? 2 : 1;
    LauncherAuth[playerid][LA_AGE] = (age >= 15 && age <= 90) ? age : 18;
    LauncherAuth[playerid][LA_NATIONALITY] = (region >= 1 && region <= 8) ? region : 1;
    if(strfind(email, "@") > 0) strmid(LauncherAuth[playerid][LA_EMAIL], email, 0, strlen(email), 64);

    // a launcher ticket has priority; without one the key logs the player in
    if(LauncherAuth[playerid][LA_BAN_CHECKED] && LauncherAuth[playerid][LA_TICKET][0] == EOS) RazxKey_Verify(playerid);
    return 1;
}

stock RazxKey_Verify(playerid)
{
    if(LauncherAuth[playerid][LA_STATE] != LA_STATE_WAIT || GetPVarType(playerid, "RazxKey") == 0) return 0;
    LauncherAuth[playerid][LA_STATE] = LA_STATE_CHECK;
    printf("[RazxKey] %d %s: checking the key", playerid, PI[playerid][pNames]);
    new key[40], query[256];
    GetPVarString(playerid, "RazxKey", key, sizeof(key));
    mysql_format(connects, query, sizeof(query), "SELECT IF(`key_hash` = SHA2('%e', 256), 1, 0) AS ok FROM `razx_charkeys` WHERE `name` = '%e' LIMIT 1", key, PI[playerid][pNames]);
    mysql_tquery(connects, query, "RazxKey_OnKeyRow", "dd", playerid, LauncherAuth[playerid][LA_SERIAL]);
    return 1;
}

publics: RazxKey_OnKeyRow(playerid, serial)
{
    if(!IsPlayerConnected(playerid) || LauncherAuth[playerid][LA_SERIAL] != serial) return 1;
    if(LauncherAuth[playerid][LA_STATE] != LA_STATE_CHECK) return 1;
    new rows, fields, hasKey = 0;
    cache_get_data(rows, fields);
    printf("[RazxKey] %d %s: key rows %d", playerid, PI[playerid][pNames], rows);
    if(rows)
    {
        if(cache_get_field_content_int(0, "ok", connects) != 1)
            return LauncherAuth_Reject(playerid, "This name belongs to another player (character key does not match).");
        hasKey = 1;
    }
    mysql_format(connects, mysql_query_, sizeof(mysql_query_), "SELECT * FROM `"TABLE_ACCOUNT"` WHERE `Name` = '%e' LIMIT 1", PI[playerid][pNames]);
    mysql_tquery(connects, mysql_query_, "RazxKey_OnProfile", "ddd", playerid, serial, hasKey);
    return 1;
}

stock RazxKey_Save(playerid)
{
    new key[40], query[256];
    GetPVarString(playerid, "RazxKey", key, sizeof(key));
    mysql_format(connects, query, sizeof(query), "INSERT IGNORE INTO `razx_charkeys` (`name`, `key_hash`) VALUES ('%e', SHA2('%e', 256))", PI[playerid][pNames], key);
    mysql_tquery(connects, query, "", "");
    return 1;
}

publics: RazxKey_OnProfile(playerid, serial, hasKey)
{
    if(!IsPlayerConnected(playerid) || LauncherAuth[playerid][LA_SERIAL] != serial) return 1;
    if(LauncherAuth[playerid][LA_STATE] != LA_STATE_CHECK) return 1;

    new rows, fields;
    cache_get_data(rows, fields);
    printf("[RazxKey] %d %s: profile rows %d (has key %d)", playerid, PI[playerid][pNames], rows, hasKey);
    if(rows)
    {
        if(!hasKey)
        {
            // profile without a key yet: only profiles without an in-game password can be taken over
            new dbpass[66];
            cache_get_field_content(0, "password", dbpass, connects, sizeof(dbpass));
            if(dbpass[0] != EOS) return LauncherAuth_Reject(playerid, "This name belongs to an old game profile. Choose another name in the launcher.");
            RazxKey_Save(playerid);
        }
        LauncherAuth_Complete(playerid);
        return LoginCallback(playerid);    // the cache of this query is still active
    }
    RazxKey_Save(playerid);
    LauncherAuth_Complete(playerid);
    return LauncherAuth_CreateProfile(playerid);
}

// A player reinstalled the app / changed phone -> his key is gone. An admin frees the name, the next join
// from the new phone saves the new key.  /resetkey Name_Surname
CMD:resetkey(playerid, params[])
{
    if(!gPlayerLogged[playerid] || PI[playerid][pAdmin] < 3) return 1;
    new name[25], query[128], msg[144];
    if(sscanf(params, "s[25]", name)) return SendClientMessage(playerid, -1, RR_TAG "Use: /resetkey [Name_Surname] - lets this player log in from a new phone");
    mysql_format(connects, query, sizeof(query), "DELETE FROM `razx_charkeys` WHERE `name` = '%e'", name);
    mysql_tquery(connects, query, "", "");
    format(msg, sizeof(msg), RR_TAG "Key of %s removed. The next join of this name saves the new phone.", name);
    SendClientMessage(playerid, -1, msg);
    printf("[RazxKey] %s reset the key of %s", PI[playerid][pNames], name);
    return 1;
}

// ================================================================================== 2) reports

stock RR_StatusName(st)
{
    new s[16];
    switch(st)
    {
        case 1: s = "In review";
        case 2: s = "Accepted";
        case 3: s = "Rejected";
        default: s = "Waiting";
    }
    return s;
}

stock RR_StatusColor(st)
{
    new s[10];
    switch(st)
    {
        case 1: s = "{FFC23D}";
        case 2: s = "{3DDC84}";
        case 3: s = "{FF4D6D}";
        default: s = "{AFAFAF}";
    }
    return s;
}

stock RR_IsAdmin(playerid) return PI[playerid][pAdmin] > 0;

// only letters, digits, _ and spaces + basic punctuation, no colour codes
stock RR_Clean(str[])
{
    for(new i = 0; str[i] != EOS; i++)
    {
        if(str[i] == '{' || str[i] == '}' || str[i] == '%' || str[i] == '\n' || str[i] == '\r' || str[i] == '\t') str[i] = ' ';
    }
    return 1;
}

CMD:complaint(playerid, params[])
{
    if(!gPlayerLogged[playerid]) return 1;
    return RazxRep_ShowMain(playerid);
}
alias:complaint("preport");

stock RazxRep_ShowMain(playerid)
{
    if(RR_IsAdmin(playerid))
        return SPD(playerid, RR_DLG_MAIN, DIALOG_STYLE_LIST, "{FF2D55}Player reports",
            "{FFFFFF}New report\n{FFFFFF}My reports\n{FFC23D}Open reports (admin)\n{AFAFAF}Last 20 reports (admin)", "Open", "Close");
    return SPD(playerid, RR_DLG_MAIN, DIALOG_STYLE_LIST, "{FF2D55}Player reports",
        "{FFFFFF}New report\n{FFFFFF}My reports", "Open", "Close");
}

// ---------------------------------------------------------------------------------- new report

stock RazxRep_StartNew(playerid)
{
    new query[160];
    mysql_format(connects, query, sizeof(query), "SELECT COUNT(*) AS c FROM `razx_reports` WHERE `reporter` = '%e' AND `status` < 2", PI[playerid][pNames]);
    mysql_tquery(connects, query, "RazxRep_OnOpenCount", "d", playerid);
    return 1;
}

publics: RazxRep_OnOpenCount(playerid)
{
    if(!IsPlayerConnected(playerid)) return 1;
    new rows, fields;
    cache_get_data(rows, fields);
    if(rows && cache_get_field_content_int(0, "c", connects) >= RR_MAX_OPEN)
    {
        new msg[160];
        format(msg, sizeof(msg), "{FFFFFF}You already have {FF2D55}%d open reports{FFFFFF}.\nWait until an admin answers them.", RR_MAX_OPEN);
        return SPD(playerid, 0, DIALOG_STYLE_MSGBOX, "{FF2D55}Player reports", msg, "OK", "");
    }
    return RazxRep_AskViolator(playerid, "");
}

stock RazxRep_AskViolator(playerid, const err[])
{
    new info[300];
    format(info, sizeof(info), "%s{FFFFFF}Step 1/4 - {FF2D55}Violator\n\n{FFFFFF}Write the nickname (Name_Surname) or the ID of the player\nwho broke the rules:", err);
    return SPD(playerid, RR_DLG_VIOLATOR, DIALOG_STYLE_INPUT, "{FF2D55}New report", info, "Next", "Back");
}

stock RazxRep_AskRule(playerid)
{
    new list[700];
    for(new i = 0; i < sizeof(RR_Rules); i++) format(list, sizeof(list), "%s%s%s", list, (i ? "\n" : ""), RR_Rules[i]);
    return SPD(playerid, RR_DLG_RULE, DIALOG_STYLE_LIST, "{FF2D55}Step 2/4 - Rule violated", list, "Next", "Back");
}

stock RazxRep_AskDesc(playerid, const err[])
{
    new info[300];
    format(info, sizeof(info), "%s{FFFFFF}Step 3/4 - {FF2D55}Description\n\n{FFFFFF}What happened? Where and when?\n{AFAFAF}(10 - 250 letters)", err);
    return SPD(playerid, RR_DLG_DESC, DIALOG_STYLE_INPUT, "{FF2D55}New report", info, "Next", "Back");
}

stock RazxRep_AskProof(playerid)
{
    return SPD(playerid, RR_DLG_PROOF, DIALOG_STYLE_INPUT, "{FF2D55}New report",
        "{FFFFFF}Step 4/4 - {FF2D55}Screenshot / video link\n\n{FFFFFF}Paste a link (imgur, YouTube, Discord...).\n{AFAFAF}Leave it empty if you have no proof.", "Next", "Back");
}

stock RazxRep_Confirm(playerid)
{
    new vio[25], desc[256], proof[161], info[900];
    GetPVarString(playerid, "RR_Vio", vio, sizeof(vio));
    GetPVarString(playerid, "RR_Desc", desc, sizeof(desc));
    GetPVarString(playerid, "RR_Proof", proof, sizeof(proof));
    format(info, sizeof(info), "{AFAFAF}Your name:{FFFFFF} %s\n{AFAFAF}Violator:{FFFFFF} %s\n{AFAFAF}Rule violated:{FFFFFF} %s\n\n{AFAFAF}Description:\n{FFFFFF}%s\n\n{AFAFAF}Screenshot / video:{FFFFFF} %s\n\n{FFC23D}False reports are punished. Send it?",
        PI[playerid][pNames], vio, RR_Rules[GetPVarInt(playerid, "RR_Rule")], desc, proof[0] ? proof : "none");
    return SPD(playerid, RR_DLG_CONFIRM, DIALOG_STYLE_MSGBOX, "{FF2D55}Check your report", info, "Send", "Back");
}

stock RazxRep_Send(playerid)
{
    new vio[25], desc[256], proof[161], query[900];
    GetPVarString(playerid, "RR_Vio", vio, sizeof(vio));
    GetPVarString(playerid, "RR_Desc", desc, sizeof(desc));
    GetPVarString(playerid, "RR_Proof", proof, sizeof(proof));
    mysql_format(connects, query, sizeof(query), "INSERT INTO `razx_reports` (`reporter`,`violator`,`rule`,`description`,`proof`,`status`,`seen`,`created`) VALUES ('%e','%e','%d','%e','%e',0,1,NOW())",
        PI[playerid][pNames], vio, GetPVarInt(playerid, "RR_Rule"), desc, proof);
    mysql_tquery(connects, query, "RazxRep_OnSent", "d", playerid);
    return 1;
}

publics: RazxRep_OnSent(playerid)
{
    new id = cache_insert_id();
    if(!IsPlayerConnected(playerid)) return 1;
    new vio[25], msg[180];
    GetPVarString(playerid, "RR_Vio", vio, sizeof(vio));
    format(msg, sizeof(msg), "{FFFFFF}Report {FF2D55}#%d{FFFFFF} was sent.\n\nAn admin will check it. You get a message when it is answered.\nSee it any time: {FF2D55}/complaint{FFFFFF} -> My reports.", id);
    SPD(playerid, 0, DIALOG_STYLE_MSGBOX, "{FF2D55}Report sent", msg, "OK", "");
    format(msg, sizeof(msg), RR_TAG "New report {FF2D55}#%d{FFFFFF}: %s -> %s. Answer it: /complaint", id, PI[playerid][pNames], vio);
    foreach(new i : Player) if(gPlayerLogged[i] && RR_IsAdmin(i)) SendClientMessage(i, -1, msg);
    DeletePVar(playerid, "RR_Vio");
    DeletePVar(playerid, "RR_Desc");
    DeletePVar(playerid, "RR_Proof");
    DeletePVar(playerid, "RR_Rule");
    return 1;
}

// ---------------------------------------------------------------------------------- lists

// mode 0 = my reports, 1 = open reports (admin), 2 = last 20 (admin)
stock RazxRep_ShowList(playerid, mode)
{
    new query[300];
    switch(mode)
    {
        case 1: format(query, sizeof(query), "SELECT `id`,`reporter`,`violator`,`status`,DATE_FORMAT(`created`,'%%d.%%m %%H:%%i') AS d FROM `razx_reports` WHERE `status` < 2 ORDER BY `id` ASC LIMIT %d", RR_LIST_MAX);
        case 2: format(query, sizeof(query), "SELECT `id`,`reporter`,`violator`,`status`,DATE_FORMAT(`created`,'%%d.%%m %%H:%%i') AS d FROM `razx_reports` ORDER BY `id` DESC LIMIT %d", RR_LIST_MAX);
        default: mysql_format(connects, query, sizeof(query), "SELECT `id`,`reporter`,`violator`,`status`,DATE_FORMAT(`created`,'%%d.%%m %%H:%%i') AS d FROM `razx_reports` WHERE `reporter` = '%e' ORDER BY `id` DESC LIMIT %d", PI[playerid][pNames], RR_LIST_MAX);
    }
    SetPVarInt(playerid, "RR_Mode", mode);
    mysql_tquery(connects, query, "RazxRep_OnList", "dd", playerid, mode);
    return 1;
}

publics: RazxRep_OnList(playerid, mode)
{
    if(!IsPlayerConnected(playerid)) return 1;
    new rows, fields;
    cache_get_data(rows, fields);
    if(!rows)
    {
        SPD(playerid, RR_DLG_LIST, DIALOG_STYLE_MSGBOX, "{FF2D55}Player reports", mode ? "{FFFFFF}There are no open reports." : "{FFFFFF}You have not sent any reports yet.", "Back", "");
        RR_ListCount[playerid] = 0;
        return 1;
    }
    new list[2000], rep[25], vio[25], d[16], st;
    list = "{AFAFAF}#\t{AFAFAF}Report\t{AFAFAF}Status";
    RR_ListCount[playerid] = 0;
    for(new r = 0; r < rows && r < RR_LIST_MAX; r++)
    {
        RR_ListIds[playerid][r] = cache_get_field_content_int(r, "id", connects);
        cache_get_field_content(r, "reporter", rep, connects, sizeof(rep));
        cache_get_field_content(r, "violator", vio, connects, sizeof(vio));
        cache_get_field_content(r, "d", d, connects, sizeof(d));
        st = cache_get_field_content_int(r, "status", connects);
        if(mode == 0) format(list, sizeof(list), "%s\n{FFFFFF}#%d\t{FFFFFF}against %s  {AFAFAF}%s\t%s%s", list, RR_ListIds[playerid][r], vio, d, RR_StatusColor(st), RR_StatusName(st));
        else format(list, sizeof(list), "%s\n{FFFFFF}#%d\t{FFFFFF}%s -> %s  {AFAFAF}%s\t%s%s", list, RR_ListIds[playerid][r], rep, vio, d, RR_StatusColor(st), RR_StatusName(st));
        RR_ListCount[playerid]++;
    }
    return SPD(playerid, RR_DLG_LIST, DIALOG_STYLE_TABLIST_HEADERS, "{FF2D55}Player reports", list, "Open", "Back");
}

// ---------------------------------------------------------------------------------- one report

stock RazxRep_ShowReport(playerid, id)
{
    new query[200];
    format(query, sizeof(query), "SELECT *, DATE_FORMAT(`created`,'%%d.%%m.%%Y %%H:%%i') AS d FROM `razx_reports` WHERE `id` = %d LIMIT 1", id);
    mysql_tquery(connects, query, "RazxRep_OnReport", "dd", playerid, id);
    return 1;
}

publics: RazxRep_OnReport(playerid, id)
{
    if(!IsPlayerConnected(playerid)) return 1;
    new rows, fields;
    cache_get_data(rows, fields);
    if(!rows) return SPD(playerid, 0, DIALOG_STYLE_MSGBOX, "{FF2D55}Player reports", "{FFFFFF}This report does not exist any more.", "OK", "");

    new rep[25], vio[25], desc[256], proof[161], verdict[121], adm[25], d[20], info[1400], rule, st;
    cache_get_field_content(0, "reporter", rep, connects, sizeof(rep));
    cache_get_field_content(0, "violator", vio, connects, sizeof(vio));
    cache_get_field_content(0, "description", desc, connects, sizeof(desc));
    cache_get_field_content(0, "proof", proof, connects, sizeof(proof));
    cache_get_field_content(0, "verdict", verdict, connects, sizeof(verdict));
    cache_get_field_content(0, "admin", adm, connects, sizeof(adm));
    cache_get_field_content(0, "d", d, connects, sizeof(d));
    rule = cache_get_field_content_int(0, "rule", connects);
    st = cache_get_field_content_int(0, "status", connects);
    if(rule < 0 || rule >= sizeof(RR_Rules)) rule = sizeof(RR_Rules) - 1;

    // a player cannot open somebody else's report
    if(!RR_IsAdmin(playerid) && strcmp(rep, PI[playerid][pNames], true) != 0) return 1;

    format(info, sizeof(info), "{AFAFAF}Report #%d  |  %s\n\n{AFAFAF}Your name:{FFFFFF} %s\n{AFAFAF}Violator:{FFFFFF} %s\n{AFAFAF}Rule violated:{FFFFFF} %s\n\n{AFAFAF}Description:\n{FFFFFF}%s\n\n{AFAFAF}Screenshot / video:{FFFFFF} %s\n\n{AFAFAF}Status: %s%s",
        id, d, rep, vio, RR_Rules[rule], desc, proof[0] ? proof : "none", RR_StatusColor(st), RR_StatusName(st));
    if(adm[0] || verdict[0]) format(info, sizeof(info), "%s\n{AFAFAF}Admin answer%s%s:{FFFFFF} %s", info, adm[0] ? " by " : "", adm, verdict[0] ? verdict : "-");

    SetPVarInt(playerid, "RR_View", id);
    if(!strcmp(rep, PI[playerid][pNames], true) && st >= 2)
    {
        new q[96];
        format(q, sizeof(q), "UPDATE `razx_reports` SET `seen` = 1 WHERE `id` = %d", id);
        mysql_tquery(connects, q, "", "");
    }
    // admins get the answer button, players only "Close"
    if(RR_IsAdmin(playerid)) return SPD(playerid, RR_DLG_VIEW, DIALOG_STYLE_MSGBOX, "{FF2D55}Player report", info, "Answer", "Back");
    return SPD(playerid, RR_DLG_VIEW, DIALOG_STYLE_MSGBOX, "{FF2D55}Player report", info, "Back", "");
}

// ---------------------------------------------------------------------------------- admin answer

stock RazxRep_AskAction(playerid)
{
    new cap[48];
    format(cap, sizeof(cap), "{FF2D55}Answer report #%d", GetPVarInt(playerid, "RR_View"));
    return SPD(playerid, RR_DLG_ACTION, DIALOG_STYLE_LIST, cap,
        "{3DDC84}Accept{FFFFFF} - the player was punished\n{FF4D6D}Reject{FFFFFF} - no violation / no proof\n{FFC23D}In review{FFFFFF} - I am checking it\n{FFFFFF}Only write a reply", "Next", "Back");
}

stock RazxRep_AskText(playerid)
{
    new info[300];
    switch(GetPVarInt(playerid, "RR_Act"))
    {
        case 0: info = "{FFFFFF}Write the punishment / answer for the player.\n{AFAFAF}Example: Jail 30 min for DM (rule 4.3)";
        case 1: info = "{FFFFFF}Write why the report is rejected.\n{AFAFAF}Example: No video proof";
        case 2: info = "{FFFFFF}Write a short note for the player (or leave it empty).";
        default: info = "{FFFFFF}Write your reply to the player:";
    }
    return SPD(playerid, RR_DLG_TEXT, DIALOG_STYLE_INPUT, "{FF2D55}Admin answer", info, "Send", "Back");
}

stock RazxRep_SaveAnswer(playerid, text[])
{
    new id = GetPVarInt(playerid, "RR_View"), act = GetPVarInt(playerid, "RR_Act"), query[512];
    RR_Clean(text);
    switch(act)
    {
        case 0: mysql_format(connects, query, sizeof(query), "UPDATE `razx_reports` SET `status` = 2, `verdict` = '%e', `admin` = '%e', `seen` = 0, `answered` = NOW() WHERE `id` = %d", text, PI[playerid][pNames], id);
        case 1: mysql_format(connects, query, sizeof(query), "UPDATE `razx_reports` SET `status` = 3, `verdict` = '%e', `admin` = '%e', `seen` = 0, `answered` = NOW() WHERE `id` = %d", text, PI[playerid][pNames], id);
        case 2: mysql_format(connects, query, sizeof(query), "UPDATE `razx_reports` SET `status` = 1, `verdict` = '%e', `admin` = '%e' WHERE `id` = %d", text, PI[playerid][pNames], id);
        default: mysql_format(connects, query, sizeof(query), "UPDATE `razx_reports` SET `verdict` = '%e', `admin` = '%e', `seen` = 0 WHERE `id` = %d", text, PI[playerid][pNames], id);
    }
    mysql_tquery(connects, query, "", "");
    format(query, sizeof(query), "SELECT `reporter`, `status` FROM `razx_reports` WHERE `id` = %d", id);
    mysql_tquery(connects, query, "RazxRep_OnAnswered", "dd", playerid, id);
    return 1;
}

publics: RazxRep_OnAnswered(playerid, id)
{
    new rows, fields;
    cache_get_data(rows, fields);
    if(!rows) return 1;
    new rep[25], msg[160], st = cache_get_field_content_int(0, "status", connects);
    cache_get_field_content(0, "reporter", rep, connects, sizeof(rep));
    format(msg, sizeof(msg), RR_TAG "An admin answered your report {FF2D55}#%d{FFFFFF}: %s%s{FFFFFF}. Open it: /complaint", id, RR_StatusColor(st), RR_StatusName(st));
    foreach(new i : Player)
    {
        if(gPlayerLogged[i] && !strcmp(PI[i][pNames], rep, true)) { new tt[24]; format(tt, sizeof(tt), "Report #%d", id); SendClientMessage(i, -1, msg); RazxHud_Ticket(i, "rep", tt, RR_StatusName(st)); break; }
    }
    if(IsPlayerConnected(playerid))
    {
        format(msg, sizeof(msg), RR_TAG "Report #%d saved (%s).", id, RR_StatusName(st));
        SendClientMessage(playerid, -1, msg);
        RazxRep_ShowReport(playerid, id);
    }
    return 1;
}

// after spawning: tell the player about answers he has not read yet
stock RazxRep_Notify(playerid)
{
    new query[160];
    mysql_format(connects, query, sizeof(query), "SELECT COUNT(*) AS c FROM `razx_reports` WHERE `reporter` = '%e' AND `seen` = 0", PI[playerid][pNames]);
    mysql_tquery(connects, query, "RazxRep_OnNotify", "d", playerid);
    return 1;
}

publics: RazxRep_OnNotify(playerid)
{
    if(!IsPlayerConnected(playerid)) return 1;
    new rows, fields;
    cache_get_data(rows, fields);
    if(rows)
    {
        new c = cache_get_field_content_int(0, "c", connects);
        if(c > 0)
        {
            new msg[128];
            format(msg, sizeof(msg), RR_TAG "Admins answered %d of your reports. Open them: /complaint", c);
            SendClientMessage(playerid, -1, msg);
        }
    }
    return 1;
}

// ---------------------------------------------------------------------------------- dialogs

stock RazxRep_OnDialog(playerid, dialogid, response, listitem, inputtext[])
{
    switch(dialogid)
    {
        case RR_DLG_MAIN:
        {
            if(!response) return 1;
            switch(listitem)
            {
                case 0: RazxRep_StartNew(playerid);
                case 1: RazxRep_ShowList(playerid, 0);
                case 2: if(RR_IsAdmin(playerid)) RazxRep_ShowList(playerid, 1);
                case 3: if(RR_IsAdmin(playerid)) RazxRep_ShowList(playerid, 2);
            }
            return 1;
        }
        case RR_DLG_VIOLATOR:
        {
            if(!response) return RazxRep_ShowMain(playerid);
            new vio[25], len;
            if(inputtext[0] != EOS && strlen(inputtext) <= 4 && IsNumeric(inputtext))
            {
                new id = strval(inputtext);
                if(!IsPlayerConnected(id) || !gPlayerLogged[id]) return RazxRep_AskViolator(playerid, "{FF4D6D}No player with this ID is online.\n\n");
                format(vio, sizeof(vio), "%s", PI[id][pNames]);
            }
            else
            {
                len = strlen(inputtext);
                if(len < 3 || len > 24) return RazxRep_AskViolator(playerid, "{FF4D6D}Write a nickname like Name_Surname.\n\n");
                for(new i = 0; i < len; i++)
                {
                    switch(inputtext[i])
                    {
                        case 'a'..'z', 'A'..'Z', '0'..'9', '_', '[', ']', '.': {}
                        default: return RazxRep_AskViolator(playerid, "{FF4D6D}Write a nickname like Name_Surname.\n\n");
                    }
                }
                format(vio, sizeof(vio), "%s", inputtext);
            }
            if(!strcmp(vio, PI[playerid][pNames], true)) return RazxRep_AskViolator(playerid, "{FF4D6D}You cannot report yourself.\n\n");
            SetPVarString(playerid, "RR_Vio", vio);
            return RazxRep_AskRule(playerid);
        }
        case RR_DLG_RULE:
        {
            if(!response) return RazxRep_AskViolator(playerid, "");
            if(listitem < 0 || listitem >= sizeof(RR_Rules)) listitem = sizeof(RR_Rules) - 1;
            SetPVarInt(playerid, "RR_Rule", listitem);
            return RazxRep_AskDesc(playerid, "");
        }
        case RR_DLG_DESC:
        {
            if(!response) return RazxRep_AskRule(playerid);
            new len = strlen(inputtext);
            if(len < 10) return RazxRep_AskDesc(playerid, "{FF4D6D}Too short - write at least 10 letters.\n\n");
            if(len > 250) inputtext[250] = EOS;
            RR_Clean(inputtext);
            SetPVarString(playerid, "RR_Desc", inputtext);
            return RazxRep_AskProof(playerid);
        }
        case RR_DLG_PROOF:
        {
            if(!response) return RazxRep_AskDesc(playerid, "");
            if(strlen(inputtext) > 160) inputtext[160] = EOS;
            RR_Clean(inputtext);
            SetPVarString(playerid, "RR_Proof", inputtext);
            return RazxRep_Confirm(playerid);
        }
        case RR_DLG_CONFIRM:
        {
            if(!response) return RazxRep_AskProof(playerid);
            return RazxRep_Send(playerid);
        }
        case RR_DLG_LIST:
        {
            if(!response || RR_ListCount[playerid] == 0) return RazxRep_ShowMain(playerid);
            if(listitem < 0 || listitem >= RR_ListCount[playerid]) return 1;
            return RazxRep_ShowReport(playerid, RR_ListIds[playerid][listitem]);
        }
        case RR_DLG_VIEW:
        {
            if(RR_IsAdmin(playerid))
            {
                if(response) return RazxRep_AskAction(playerid);
                return RazxRep_ShowList(playerid, GetPVarInt(playerid, "RR_Mode"));
            }
            return RazxRep_ShowList(playerid, GetPVarInt(playerid, "RR_Mode"));
        }
        case RR_DLG_ACTION:
        {
            if(!RR_IsAdmin(playerid)) return 1;
            if(!response) return RazxRep_ShowReport(playerid, GetPVarInt(playerid, "RR_View"));
            SetPVarInt(playerid, "RR_Act", listitem);
            return RazxRep_AskText(playerid);
        }
        case RR_DLG_TEXT:
        {
            if(!RR_IsAdmin(playerid)) return 1;
            if(!response) return RazxRep_AskAction(playerid);
            new act = GetPVarInt(playerid, "RR_Act");
            if((act == 0 || act == 1 || act == 3) && strlen(inputtext) < 2) return RazxRep_AskText(playerid);
            if(strlen(inputtext) > 120) inputtext[120] = EOS;
            return RazxRep_SaveAnswer(playerid, inputtext);
        }
    }
    return 0;
}
