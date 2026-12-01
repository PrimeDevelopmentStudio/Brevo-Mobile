// ======================================================================================
//  Brevo Mobile RP - world: amusement park, sky light beams, /setday, player tags
//    /parkset              (admin 10+) build the Razx amusement park where you stand (saved)
//    /beamadd | /beamdel   (admin 10+) sky light beam here / remove the nearest (saved)
//    /setday <morning|midday|evening|night|0-23|real>   (admin 10+, secret) server time
//  Player tags above the head (seen by others): family, ADMIN / FOUNDER, ID, level, live HP.
// ======================================================================================
#if defined _razx_world_included
    #endinput
#endif
#define _razx_world_included

#define RWD_MAX_BEAMS   24

new RazxTimeLock = -1;                     // -1 = real time, 0-23 = locked by /setday

// all SetWorldTime calls of the gamemode go through here
stock Razx_SetWorldTime(hour)
{
    if(RazxTimeLock >= 0) hour = RazxTimeLock;
    return SetWorldTime(hour);
}

static Float:RWD_Park[4], bool:RWD_ParkOn, RWD_Wheel = -1, RWD_ParkObj[160], RWD_ParkCount, Float:RWD_WheelRot, RWD_WheelDir = 1;
static Float:RWD_Beam[RWD_MAX_BEAMS][3], RWD_BeamDb[RWD_MAX_BEAMS], RWD_BeamObj[RWD_MAX_BEAMS] = {-1, ...}, RWD_BeamCount, bool:RWD_BeamUp;
static RWD_Balloon[3] = {-1, -1, -1}, bool:RWD_BalloonUp;

stock RWD_Init()
{
    mysql_tquery(connects, "CREATE TABLE IF NOT EXISTS `razx_world` (`id` INT NOT NULL AUTO_INCREMENT PRIMARY KEY, `kind` VARCHAR(12) NOT NULL, `x` FLOAT NOT NULL, `y` FLOAT NOT NULL, `z` FLOAT NOT NULL, `a` FLOAT NOT NULL DEFAULT 0)", "", "");
    mysql_tquery(connects, "SELECT `id`,`kind`,`x`,`y`,`z`,`a` FROM `razx_world` ORDER BY `id`", "RWD_OnLoad", "");
    SetTimer("RWD_Tick", 6000, true);
    SetTimer("RT_Tick", 1500, true);
    return 1;
}

forward RWD_OnLoad();
public RWD_OnLoad()
{
    new rows, fields, kind[12];
    cache_get_data(rows, fields);
    RWD_BeamCount = 0;
    for(new i = 0; i < rows; i++)
    {
        cache_get_row(i, 1, kind, connects, sizeof(kind));
        new Float:x = cache_get_row_float(i, 2, connects), Float:y = cache_get_row_float(i, 3, connects), Float:z = cache_get_row_float(i, 4, connects);
        if(!strcmp(kind, "park")) { RWD_Park[0] = x; RWD_Park[1] = y; RWD_Park[2] = z; RWD_Park[3] = cache_get_row_float(i, 5, connects); RWD_ParkOn = true; }
        else if(!strcmp(kind, "beam") && RWD_BeamCount < RWD_MAX_BEAMS)
        {
            RWD_BeamDb[RWD_BeamCount] = cache_get_row_int(i, 0, connects);
            RWD_Beam[RWD_BeamCount][0] = x; RWD_Beam[RWD_BeamCount][1] = y; RWD_Beam[RWD_BeamCount][2] = z;
            RWD_BeamCount++;
        }
    }
    RWD_BuildPark();
    RWD_BuildBeams();
    return 1;
}

stock RWD_P(model, Float:ox, Float:oy, Float:oz, Float:rx = 0.0, Float:ry = 0.0, Float:rz = 0.0)
{
    // offset in the park's own direction
    new Float:a = RWD_Park[3], Float:x = RWD_Park[0] + ox * floatcos(a, degrees) - oy * floatsin(a, degrees), Float:y = RWD_Park[1] + ox * floatsin(a, degrees) + oy * floatcos(a, degrees);
    new o = CreateDynamicObject(model, x, y, RWD_Park[2] + oz, rx, ry, rz + a, 0, 0, -1, 400.0, 400.0);
    if(RWD_ParkCount < sizeof(RWD_ParkObj)) RWD_ParkObj[RWD_ParkCount++] = o;
    return o;
}

stock RWD_BuildPark()
{
    for(new i = 0; i < RWD_ParkCount; i++) if(IsValidDynamicObject(RWD_ParkObj[i])) DestroyDynamicObject(RWD_ParkObj[i]);
    for(new i = 0; i < 3; i++) if(RWD_Balloon[i] != -1) { DestroyDynamicObject(RWD_Balloon[i]); RWD_Balloon[i] = -1; }
    RWD_ParkCount = 0; RWD_Wheel = -1;
    if(!RWD_ParkOn) return 0;
    new Float:g = -1.0;                        // ground (the admin stood 1 m above it)

    // ---- ferris wheel (centre 14.2 m above the ground) with 10 cages turning with it
    RWD_P(18878, 0.0, 0.0, g + 15.2);
    RWD_Wheel = RWD_P(18877, 0.0, 0.0, g + 15.2);
    static const Float:cage[10][3] = {
        {0.0699, 0.0600, -11.7500}, {-6.9100, -0.0899, -9.5000}, {11.1600, 0.0000, -3.6300}, {-11.1600, -0.0399, 3.6499}, {-6.9100, -0.0899, 9.4799},
        {0.0699, 0.0600, 11.7500}, {6.9599, 0.0100, -9.5000}, {-11.1600, -0.0399, -3.6300}, {11.1600, 0.0000, 3.6499}, {7.0399, -0.0200, 9.3600}
    };
    for(new i = 0; i < 10; i++)
    {
        new c = RWD_P(18879, 0.0, 0.0, g + 15.2);
        AttachDynamicObjectToObject(c, RWD_Wheel, cage[i][0], cage[i][1], cage[i][2], 0.0, 0.0, 0.0, 0);
    }
    // neon ring around the wheel base + coloured disco lights on top of the wheel
    for(new i = 0; i < 8; i++)
    {
        new Float:ang = i * 45.0, model = (i % 2) ? 18651 : 18648;
        RWD_P(model, 9.0 * floatcos(ang, degrees), 9.0 * floatsin(ang, degrees), g + 0.15, 0.0, 0.0, ang + 90.0);
    }
    RWD_P(18653, 0.0, 0.0, g + 29.8);
    RWD_P(18655, 0.0, 0.0, g + 29.6);

    // ---- light plaza in front: pin spot lights on poles, coloured neon paths
    for(new i = 0; i < 6; i++)
    {
        new Float:ox = -18.0 + i * 7.2;
        RWD_P(19143 + i, ox, -16.0, g + 4.2, 0.0, 0.0, 0.0);
        RWD_P(19121 + (i % 7), ox, -16.0, g + 0.5);
        RWD_P(i % 2 ? 18651 : 18650, ox, -19.0, g + 0.12, 0.0, 0.0, 90.0);
    }
    // ---- ticket booth / sign
    new s = RWD_P(19458, 0.0, -24.0, g + 6.0, 0.0, 0.0, 90.0);
    SetDynamicObjectMaterialText(s, 0, "{FF2D55}RAZX {FFFFFF}FUN PARK\n{FFC23D}open every night", OBJECT_MATERIAL_SIZE_512x256, "Arial", 52, 1, 0xFFFFFFFF, 0xFF0B0B10, 1);
    RWD_P(18652, -5.2, -24.0, g + 4.2, 0.0, 0.0, 0.0);
    RWD_P(18652, 5.2, -24.0, g + 4.2, 0.0, 0.0, 0.0);
    // ---- disco corner + point lights
    RWD_P(18653, -22.0, 10.0, g + 5.0);
    RWD_P(18654, 22.0, 10.0, g + 5.0);
    for(new i = 0; i < 6; i++) RWD_P(19281 + i, -20.0 + i * 8.0, 18.0, g + 3.5);
    // ---- 3 light beams of the park (sky)
    RWD_P(18657, -14.0, -10.0, g + 0.5, 15.0, 0.0, 0.0);
    RWD_P(18658, 14.0, -10.0, g + 0.5, -15.0, 0.0, 0.0);
    RWD_P(18656, 0.0, 14.0, g + 0.5, 0.0, 15.0, 0.0);
    // ---- hot air balloons over the park
    for(new i = 0; i < 3; i++)
    {
        new Float:a = RWD_Park[3] + i * 120.0;
        RWD_Balloon[i] = CreateDynamicObject(19332 + i * 2, RWD_Park[0] + 45.0 * floatcos(a, degrees), RWD_Park[1] + 45.0 * floatsin(a, degrees), RWD_Park[2] + 40.0 + i * 8.0, 0.0, 0.0, 0.0, 0, 0, -1, 900.0, 900.0);
    }
    CreateDynamicMapIcon(RWD_Park[0], RWD_Park[1], RWD_Park[2], 25, 0, 0, 0, -1, 600.0);
    return 1;
}

stock RWD_BuildBeams()
{
    for(new i = 0; i < RWD_MAX_BEAMS; i++) if(RWD_BeamObj[i] != -1) { DestroyDynamicObject(RWD_BeamObj[i]); RWD_BeamObj[i] = -1; }
    for(new i = 0; i < RWD_BeamCount; i++)
        RWD_BeamObj[i] = CreateDynamicObject(18656 + (i % 3), RWD_Beam[i][0], RWD_Beam[i][1], RWD_Beam[i][2] - 0.5, 12.0, 0.0, i * 40.0, 0, 0, -1, 1500.0, 1500.0);
    return 1;
}

// wheel turns, beams sweep the sky, balloons float
forward RWD_Tick();
public RWD_Tick()
{
    if(RWD_Wheel != -1)
    {
        new Float:x, Float:y, Float:z;
        GetDynamicObjectPos(RWD_Wheel, x, y, z);
        RWD_WheelRot += 60.0;
        if(RWD_WheelRot >= 360.0) RWD_WheelRot -= 360.0;
        RWD_WheelDir = -RWD_WheelDir;
        MoveDynamicObject(RWD_Wheel, x, y, z + 0.0005 * RWD_WheelDir, 0.0005 / 6.0, RWD_WheelRot, 0.0, RWD_Park[3]);
    }
    RWD_BeamUp = !RWD_BeamUp;
    for(new i = 0; i < RWD_BeamCount; i++)
    {
        if(RWD_BeamObj[i] == -1) continue;
        MoveDynamicObject(RWD_BeamObj[i], RWD_Beam[i][0], RWD_Beam[i][1], RWD_Beam[i][2] - 0.5 + (RWD_BeamUp ? 0.001 : 0.0), 0.001 / 6.0,
            RWD_BeamUp ? 22.0 : 6.0, RWD_BeamUp ? 10.0 : -10.0, i * 40.0 + (RWD_BeamUp ? 70.0 : 0.0));
    }
    RWD_BalloonUp = !RWD_BalloonUp;
    for(new i = 0; i < 3; i++)
    {
        if(RWD_Balloon[i] == -1) continue;
        new Float:x, Float:y, Float:z;
        GetDynamicObjectPos(RWD_Balloon[i], x, y, z);
        MoveDynamicObject(RWD_Balloon[i], x, y, z + (RWD_BalloonUp ? 4.0 : -4.0), 4.0 / 6.0);
    }
    return 1;
}

cmd:parkset(playerid, params[])
{
    if(PI[playerid][pAdmin] < 10 || !dostup[playerid]) return 1;
    if(GetPlayerInterior(playerid) || GetPlayerVirtualWorld(playerid)) return SendClientMessage(playerid, -1, "Stand outside (interior 0, world 0), on flat ground with ~60 m free space.");
    GetPlayerPos(playerid, RWD_Park[0], RWD_Park[1], RWD_Park[2]);
    GetPlayerFacingAngle(playerid, RWD_Park[3]);
    RWD_ParkOn = true;
    mysql_tquery(connects, "DELETE FROM `razx_world` WHERE `kind` = 'park'", "", "");
    new q[200];
    mysql_format(connects, q, sizeof(q), "INSERT INTO `razx_world` (`kind`,`x`,`y`,`z`,`a`) VALUES ('park',%f,%f,%f,%f)", RWD_Park[0], RWD_Park[1], RWD_Park[2], RWD_Park[3]);
    mysql_tquery(connects, q, "", "");
    RWD_BuildPark();
    SetPlayerPos(playerid, RWD_Park[0], RWD_Park[1] - 30.0, RWD_Park[2] + 1.0);
    return SendClientMessage(playerid, 0x3DDC84FF, "[World] Razx Fun Park built here and saved. /parkset again to move it.");
}

cmd:beamadd(playerid, params[])
{
    if(PI[playerid][pAdmin] < 10 || !dostup[playerid]) return 1;
    if(RWD_BeamCount >= RWD_MAX_BEAMS) return SendClientMessage(playerid, -1, "Maximum light beams reached.");
    new Float:x, Float:y, Float:z, q[200];
    GetPlayerPos(playerid, x, y, z);
    mysql_format(connects, q, sizeof(q), "INSERT INTO `razx_world` (`kind`,`x`,`y`,`z`) VALUES ('beam',%f,%f,%f)", x, y, z);
    mysql_tquery(connects, q, "", "");
    mysql_tquery(connects, "SELECT `id`,`kind`,`x`,`y`,`z`,`a` FROM `razx_world` ORDER BY `id`", "RWD_OnLoad", "");
    return SendClientMessage(playerid, 0x3DDC84FF, "[World] Sky light beam added here (best on roofs and in the centre).");
}

cmd:beamdel(playerid, params[])
{
    if(PI[playerid][pAdmin] < 10 || !dostup[playerid]) return 1;
    new best = -1, Float:bd = 30.0;
    for(new i = 0; i < RWD_BeamCount; i++)
    {
        new Float:d = GetPlayerDistanceFromPoint(playerid, RWD_Beam[i][0], RWD_Beam[i][1], RWD_Beam[i][2]);
        if(d < bd) { bd = d; best = i; }
    }
    if(best == -1) return SendClientMessage(playerid, -1, "No light beam within 30 m.");
    new q[96];
    mysql_format(connects, q, sizeof(q), "DELETE FROM `razx_world` WHERE `id` = %d", RWD_BeamDb[best]);
    mysql_tquery(connects, q, "", "");
    mysql_tquery(connects, "SELECT `id`,`kind`,`x`,`y`,`z`,`a` FROM `razx_world` ORDER BY `id`", "RWD_OnLoad", "");
    return SendClientMessage(playerid, 0x3DDC84FF, "[World] Light beam removed.");
}

// ------------------------------------------------------------------ /setday
cmd:setday(playerid, params[])
{
    if(PI[playerid][pAdmin] < 10 || !dostup[playerid]) return 1;
    new h = -2;
    if(!strcmp(params, "morning", true)) h = 7;
    else if(!strcmp(params, "midday", true) || !strcmp(params, "day", true)) h = 12;
    else if(!strcmp(params, "evening", true) || !strcmp(params, "sunset", true)) h = 19;
    else if(!strcmp(params, "night", true)) h = 23;
    else if(!strcmp(params, "real", true)) h = -1;
    else if(!isnull(params) && strval(params) >= 0 && strval(params) <= 23 && params[0] >= '0' && params[0] <= '9') h = strval(params);
    if(h == -2) return SendClientMessage(playerid, -1, "/setday morning | midday | evening | night | 0-23 | real");
    RazxTimeLock = h;
    new now = (h >= 0) ? h : ghour;
    SetWorldTime(now);
    foreach(new i : Player) SetPlayerTime(i, now, 0);
    new s[96];
    if(h >= 0) format(s, sizeof(s), "[World] Server time locked at %02d:00 (only admins see this). /setday real = normal clock.", h);
    else format(s, sizeof(s), "[World] Server time follows the normal clock again (%02d:00).", now);
    return SendClientMessage(playerid, 0xFFC23DFF, s);
}

// ------------------------------------------------------------------ player tags (3D label above the head)
static Text3D:RT_Label[MAX_PLAYERS] = {Text3D:INVALID_3DTEXT_ID, ...}, RT_Last[MAX_PLAYERS][144];

stock RT_Build(playerid, out[], size)
{
    new fam[48], tag[48], Float:hp, Float:ar;
    fam[0] = EOS; tag[0] = EOS;
    if(player_family[playerid] > 0) format(fam, sizeof(fam), "{FFC23D}%s\n", family_info[player_family[playerid] - 1][f_name]);
    if(PI[playerid][pAdmin] >= 13 && dostup[playerid]) tag = "{FFC23D}[FOUNDER] ";
    else if(PI[playerid][pAdmin] > 0 && dostup[playerid]) tag = "{FF2D55}[ADMIN] ";
    GetPlayerHealth(playerid, hp);
    GetPlayerArmour(playerid, ar);
    new bars = floatround(hp / 10.0, floatround_ceil), hb[16];
    if(bars < 0) bars = 0;
    if(bars > 10) bars = 10;
    for(new i = 0; i < 10; i++) hb[i] = (i < bars) ? '|' : '.';
    hb[10] = EOS;
    format(out, size, "%s%s{FFFFFF}ID %d  {3DDC84}%d LVL\n%s%s {A3A1B0}%d HP%s", fam, tag, playerid, PI[playerid][pLevel],
        hp > 30.0 ? ("{FF2D55}") : ("{FFC23D}"), hb, floatround(hp), ar > 0.0 ? (" {38BDF8}+ARM") : (""));
    return 1;
}

stock RT_Update(playerid)
{
    if(!IsPlayerConnected(playerid) || !gPlayerLogged[playerid]) return 0;
    new txt[144];
    RT_Build(playerid, txt, sizeof(txt));
    if(RT_Label[playerid] == Text3D:INVALID_3DTEXT_ID)
    {
        RT_Label[playerid] = Create3DTextLabel(txt, 0xFFFFFFFF, 0.0, 0.0, 0.0, 18.0, 0, 1);
        Attach3DTextLabelToPlayer(RT_Label[playerid], playerid, 0.0, 0.0, 0.45);
        format(RT_Last[playerid], 144, "%s", txt);
        return 1;
    }
    if(strcmp(txt, RT_Last[playerid]))
    {
        Update3DTextLabelText(RT_Label[playerid], 0xFFFFFFFF, txt);
        format(RT_Last[playerid], 144, "%s", txt);
    }
    return 1;
}

forward RT_Tick();
public RT_Tick()
{
    foreach(new i : Player) RT_Update(i);
    return 1;
}

stock RT_OnDisconnect(playerid)
{
    if(RT_Label[playerid] != Text3D:INVALID_3DTEXT_ID) { Delete3DTextLabel(RT_Label[playerid]); RT_Label[playerid] = Text3D:INVALID_3DTEXT_ID; }
    RT_Last[playerid][0] = EOS;
    return 1;
}
