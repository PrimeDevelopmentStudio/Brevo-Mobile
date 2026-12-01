// ======================================================================================
// Brevo Mobile RP - Razx Admin Zone (custom mapping)
//   /az     admins (logged in with /alogin) teleport into the zone; /az again takes you back
//   Lobby with the RAZX ADMIN ZONE wall, ADMIN DUTY desk, live screens (open reports,
//   players / admins online) and a control room with a video wall behind glass.
//   Own virtual world high in the sky, so nobody else can walk in.
// ======================================================================================

#define RAZX_AZ_VW      7171
#define RAZX_AZ_INT     3
#define RAZX_AZ_X       (384.8086)
#define RAZX_AZ_Y       (173.8050)
#define RAZX_AZ_Z       (1007.3828)

#define RAZX_AZ_FLOOR   (0xFF121215)
#define RAZX_AZ_WALL    (0xFF4A0C16)
#define RAZX_AZ_CEIL    (0xFF0B0B0D)
#define RAZX_AZ_DESK    (0xFFFFFFFF)
#define RAZX_AZ_RED     (0xFFFF2D55)

new RazxAZ_Reports = INVALID_STREAMER_ID, RazxAZ_Status = INVALID_STREAMER_ID, RazxAZ_Clock = INVALID_STREAMER_ID;
new bool:RazxAZ_In[MAX_PLAYERS];
new Float:RazxAZ_Back[MAX_PLAYERS][4], RazxAZ_BackInt[MAX_PLAYERS], RazxAZ_BackVW[MAX_PLAYERS];

// one object in the zone (coordinates relative to the zone centre floor)
stock RazxAZ_Obj(model, Float:x, Float:y, Float:z, Float:rx, Float:ry, Float:rz)
{
    return CreateDynamicObject(model, RAZX_AZ_X + x, RAZX_AZ_Y + y, RAZX_AZ_Z + z, rx, ry, rz, RAZX_AZ_VW, RAZX_AZ_INT, -1, 300.0, 300.0);
}

stock RazxAZ_Paint(obj, color)
{
    // only SA-MP textures: this cache has no GTA SA props/textures (those IDs are Criminal Russia map parts)
    // keep the object's own texture (it exists in this cache) and only tint it
    SetDynamicObjectMaterial(obj, 0, -1, "none", "none", color);
    return obj;
}

// Solid colour that works in this cache: material text with an empty text and a background
// colour replaces the object's texture (texture tint / matcolours do not work here).
stock RazxAZ_Color(obj, color)
{
    SetDynamicObjectMaterialText(obj, 0, " ", OBJECT_MATERIAL_SIZE_256x256, "Arial", 24, 0, 0x00000000, color, 0);
    return obj;
}

// board (19458, long wall piece) with text written on it
stock RazxAZ_Board(Float:x, Float:y, Float:z, Float:rz, const text[], fontsize, bg = 0xFF0B0B0E)
{
    new o = RazxAZ_Obj(19458, x, y, z, 0.0, 0.0, rz);
    SetDynamicObjectMaterialText(o, 0, text, OBJECT_MATERIAL_SIZE_512x256, "Arial", fontsize, 1, 0xFFFFFFFF, bg, 1);
    return o;
}

// 19377 panel (9.63 x 10.5). floor/ceiling: ry = 90. wall along Y: ry = 0, rz = 0. wall along X: rz = 90
stock RazxAZ_Panel(Float:x, Float:y, Float:z, Float:ry, Float:rz, color)
{
    // 19381 = dark plain 10 m wall in this cache (picked from /aztest); colour tint has no effect here
    return RazxAZ_Color(RazxAZ_Obj(19381, x, y, z, 0.0, ry, rz), color);
}

// text plane (object 19482) with material text. ry = 0: standing, ry = 90: lying on the floor
stock RazxAZ_Text(Float:x, Float:y, Float:z, Float:ry, Float:rz, const text[], size, fontsize, color, bg = 0, align = 1)
{
    new o = RazxAZ_Obj(19482, x, y, z, 0.0, ry, rz);
    SetDynamicObjectMaterialText(o, 0, text, size, "Arial", fontsize, 1, color, bg, align);
    return o;
}

stock RazxAZ_Build()
{
    // Built only from SA-MP objects that /aztest showed are in this cache (walls 193xx,
    // neon tubes, TVs, text planes, laptops, worktops, chairs, plants) + matcolours paint.
    new Float:x, Float:y;
    // ---- shell: 31.5 x 38.5 m, 8 m high (19377 is a standing wall; ry = 90 lays it flat)
    // integer loops: with float steps the last panel was lost (holes in the walls)
    for(new ix = -1; ix <= 1; ix++)
    {
        for(new iy = 0; iy < 4; iy++)
        {
            x = ix * 10.5;
            y = -14.445 + iy * 9.63;
            RazxAZ_Panel(x, y, 0.0, 90.0, 0.0, RAZX_AZ_FLOOR);
            RazxAZ_Panel(x, y, 8.0, 90.0, 0.0, RAZX_AZ_CEIL);
        }
    }
    for(new iy = 0; iy < 4; iy++)
    {
        y = -14.445 + iy * 9.63;
        RazxAZ_Panel(-15.75, y, 4.0, 0.0, 0.0, RAZX_AZ_WALL);
        RazxAZ_Panel(15.75, y, 4.0, 0.0, 0.0, RAZX_AZ_WALL);
    }
    for(new ix = 0; ix < 4; ix++)
    {
        x = -14.445 + ix * 9.63;
        RazxAZ_Panel(x, -19.26, 4.0, 0.0, 90.0, RAZX_AZ_WALL);
        RazxAZ_Panel(x, 19.26, 4.0, 0.0, 90.0, RAZX_AZ_WALL);
    }

    // ---- light: white neon strips in the ceiling, red neon lines on walls and floor edges
    for(y = -16.0; y <= 16.0; y += 8.0)
    {
        RazxAZ_Obj(18652, -6.0, y, 7.7, 0.0, 0.0, 90.0);
        RazxAZ_Obj(18652, 6.0, y, 7.7, 0.0, 0.0, 90.0);
    }
    for(x = -12.0; x <= 12.0; x += 6.0)
    {
        RazxAZ_Obj(18647, x, 19.0, 7.0, 0.0, 0.0, 0.0);
        RazxAZ_Obj(18647, x, 19.0, 0.2, 0.0, 0.0, 0.0);
        RazxAZ_Obj(18647, x, -19.0, 0.2, 0.0, 0.0, 0.0);
    }
    for(y = -16.0; y <= 16.0; y += 6.0)
    {
        RazxAZ_Obj(18647, -15.5, y, 0.2, 0.0, 0.0, 90.0);
        RazxAZ_Obj(18647, 15.5, y, 0.2, 0.0, 0.0, 90.0);
    }

    // ---- back wall: logo plate with red frame + red neon around it
    RazxAZ_Board(0.0, 18.9, 4.6, 90.0, "{FF2D55}RAZX\n{FFFFFF}MOBILE RP\n{FFFFFF}ADMIN ZONE", 64);
    RazxAZ_Obj(18647, -5.6, 18.8, 4.6, 0.0, 90.0, 0.0);
    RazxAZ_Obj(18647, 5.6, 18.8, 4.6, 0.0, 90.0, 0.0);

    // ---- ADMIN DUTY counter (white wall pieces) with monitors, laptops and chairs
    for(x = -4.8; x <= 4.8; x += 3.2)
    {
        RazxAZ_Paint(RazxAZ_Obj(19353, x, 12.6, -0.65, 0.0, 0.0, 90.0), RAZX_AZ_DESK);
        RazxAZ_Paint(RazxAZ_Obj(19353, x, 13.4, -0.65, 0.0, 0.0, 90.0), RAZX_AZ_DESK);
        RazxAZ_Paint(RazxAZ_Obj(19353, x, 13.0, 1.1, 0.0, 90.0, 90.0), RAZX_AZ_DESK);
    }
    RazxAZ_Obj(18647, -3.0, 12.45, 0.15, 0.0, 0.0, 0.0);
    RazxAZ_Obj(18647, 3.0, 12.45, 0.15, 0.0, 0.0, 0.0);
    // ADMIN DUTY written on the two middle front pieces of the counter
    SetDynamicObjectMaterialText(RazxAZ_Obj(19353, -1.6, 12.5, -0.65, 0.0, 0.0, 90.0), 0, "ADMIN\n\n\n\n", OBJECT_MATERIAL_SIZE_256x256, "Arial", 40, 1, RAZX_AZ_RED, 0xFFF2F2F4, 1);
    SetDynamicObjectMaterialText(RazxAZ_Obj(19353, 1.6, 12.5, -0.65, 0.0, 0.0, 90.0), 0, "DUTY\n\n\n\n", OBJECT_MATERIAL_SIZE_256x256, "Arial", 40, 1, RAZX_AZ_RED, 0xFFF2F2F4, 1);
    for(x = -3.0; x <= 3.0; x += 3.0)
    {
        RazxAZ_Obj(19787, x, 13.2, 1.75, 0.0, 0.0, 180.0);
        RazxAZ_Obj(19893, x + 0.8, 12.9, 1.22, 0.0, 0.0, 180.0);
        RazxAZ_Obj(19999, x, 14.4, 0.1, 0.0, 0.0, 0.0);
    }


    // ---- left: glass wall + control room with video wall
    for(y = -16.0; y <= 8.0; y += 4.8) RazxAZ_Color(RazxAZ_Obj(19325, -5.5, y, 2.5, 0.0, 0.0, 0.0), 0x55FF2D55);   // red glass
    RazxAZ_Board(-15.5, -7.8, 6.9, 0.0, "{FF2D55}LIVE {FFFFFF}CAMERAS", 60);
    for(new row = 0; row < 2; row++)
    {
        for(new c = 0; c < 3; c++)
        {
            new Float:sy = -12.0 + c * 4.2, Float:sz = 2.4 + row * 2.4;
            RazxAZ_Obj(19786, -15.4, sy, sz, 0.0, 0.0, 90.0);
        }
    }
    for(new r = 0; r < 3; r++)
    {
        new Float:dx = -12.0 + r * 2.4;
        for(y = -15.0; y <= -3.0; y += 3.0)
        {
            RazxAZ_Paint(RazxAZ_Obj(19929, dx, y, 0.1, 0.0, 0.0, 90.0), RAZX_AZ_DESK);
            RazxAZ_Obj(19893, dx, y, 1.05, 0.0, 0.0, 270.0);
            RazxAZ_Obj(19999, dx + 1.0, y, 0.1, 0.0, 0.0, 270.0);
        }
    }

    // ---- right wall: live screens (updated every 30 seconds)
    RazxAZ_Reports = RazxAZ_Board(15.5, -5.5, 2.6, 0.0, "LIVE REPORTS", 26);
    RazxAZ_Status = RazxAZ_Board(15.5, 5.5, 2.6, 0.0, "SERVER", 30);
    RazxAZ_Clock = RazxAZ_Board(15.5, 0.0, 6.2, 0.0, "00:00", 60);


    SetTimer("RazxAZ_Update", 30000, true);
    RazxAZ_Update();
    return 1;
}

forward RazxAZ_Update();
public RazxAZ_Update()
{
    // players / admins online + clock
    new admins = 0, players = Iter_Count(Player), s[260], h, m, sec;
    foreach(new i : Player) if(PI[i][pAdmin] > 0 && dostup[i]) admins++;
    gettime(h, m, sec);
    format(s, sizeof(s), "{FF2D55}RAZX 01{FFFFFF}\nPlayers online: {3DDC84}%d / %d{FFFFFF}\nAdmins on duty: {3DDC84}%d{FFFFFF}\nAdmins in zone: %d", players, GetMaxPlayers(), admins, RazxAZ_Count());
    if(RazxAZ_Status != INVALID_STREAMER_ID) SetDynamicObjectMaterialText(RazxAZ_Status, 0, s, OBJECT_MATERIAL_SIZE_512x256, "Arial", 30, 1, 0xFFFFFFFF, 0xFF0B0B0E, 0);
    format(s, sizeof(s), "{FF2D55}RAZX\n{FFFFFF}ADMIN ZONE\n{A3A1B0}%02d:%02d", h, m);
    if(RazxAZ_Clock != INVALID_STREAMER_ID) SetDynamicObjectMaterialText(RazxAZ_Clock, 0, s, OBJECT_MATERIAL_SIZE_512x256, "Arial", 60, 1, 0xFFFFFFFF, 0xFF0B0B0E, 1);
    // open reports from the database
    mysql_tquery(connects, "SELECT `id`, `reporter`, `violator` FROM `razx_reports` WHERE `status` <= 1 ORDER BY `id` DESC LIMIT 6", "RazxAZ_OnReports", "");
    return 1;
}

forward RazxAZ_OnReports();
public RazxAZ_OnReports()
{
    if(RazxAZ_Reports == INVALID_STREAMER_ID) return 1;
    new rows, fields, s[400], line[64], rep[24], vio[24];
    cache_get_data(rows, fields);
    format(s, sizeof(s), "{FF2D55}LIVE REPORTS  {FFFFFF}%d open\n", rows);
    if(rows == 0) strcat(s, "{A3A1B0}No open reports");
    for(new r = 0; r < rows; r++)
    {
        cache_get_field_content(r, "reporter", rep, connects, sizeof(rep));
        cache_get_field_content(r, "violator", vio, connects, sizeof(vio));
        format(line, sizeof(line), "{FF2D55}#%d {FFFFFF}%s > %s\n", cache_get_field_content_int(r, "id", connects), rep, vio);
        strcat(s, line);
    }
    SetDynamicObjectMaterialText(RazxAZ_Reports, 0, s, OBJECT_MATERIAL_SIZE_512x256, "Arial", 24, 1, 0xFFFFFFFF, 0xFF0B0B0E, 0);
    return 1;
}

// fell through the floor (objects not loaded yet): back to the spawn mark
stock RazxAZ_Safety(playerid)
{
    new Float:x, Float:y, Float:z;
    GetPlayerPos(playerid, x, y, z);
    if(z < RAZX_AZ_Z - 3.0 || floatabs(x - RAZX_AZ_X) > 40.0 || floatabs(y - RAZX_AZ_Y) > 40.0)
    {
        Streamer_UpdateEx(playerid, RAZX_AZ_X, RAZX_AZ_Y + 2.0, RAZX_AZ_Z + 1.0, RAZX_AZ_VW, RAZX_AZ_INT);
        SetPlayerPos(playerid, RAZX_AZ_X, RAZX_AZ_Y + 2.0, RAZX_AZ_Z + 1.2);
    }
    return 1;
}

stock RazxAZ_Count()
{
    new n = 0;
    foreach(new i : Player) if(RazxAZ_In[i]) n++;
    return n;
}

stock RazxAZ_OnDisconnect(playerid)
{
    // left the game inside the zone: save the place where the admin came from, not the sky
    if(RazxAZ_In[playerid])
    {
        SetPlayerInterior(playerid, RazxAZ_BackInt[playerid]);
        SetPlayerVirtualWorld(playerid, RazxAZ_BackVW[playerid]);
        SetPlayerPos(playerid, RazxAZ_Back[playerid][0], RazxAZ_Back[playerid][1], RazxAZ_Back[playerid][2]);
    }
    RazxAZ_In[playerid] = false;
    return 1;
}

stock RazxAZ_Enter(playerid)
{
    GetPlayerPos(playerid, RazxAZ_Back[playerid][0], RazxAZ_Back[playerid][1], RazxAZ_Back[playerid][2]);
    GetPlayerFacingAngle(playerid, RazxAZ_Back[playerid][3]);
    RazxAZ_BackInt[playerid] = GetPlayerInterior(playerid);
    RazxAZ_BackVW[playerid] = GetPlayerVirtualWorld(playerid);
    RazxAZ_In[playerid] = true;
    SetPlayerInterior(playerid, RAZX_AZ_INT);
    SetPlayerVirtualWorld(playerid, RAZX_AZ_VW);
    Streamer_UpdateEx(playerid, RAZX_AZ_X, RAZX_AZ_Y + 2.0, RAZX_AZ_Z + 1.0, RAZX_AZ_VW, RAZX_AZ_INT);
    SetPlayerPos(playerid, RAZX_AZ_X, RAZX_AZ_Y + 2.0, RAZX_AZ_Z + 1.2);
    SetPlayerFacingAngle(playerid, 0.0);
    SetCameraBehindPlayer(playerid);
    TogglePlayerControllable(playerid, false);
    SetTimerEx("RazxAZ_Unfreeze", 1200, false, "d", playerid);
    SendClientMessage(playerid, -1, "{FF2D55}[Razx] {FFFFFF}Welcome to the Razx Admin Zone. Type {FF2D55}/az{FFFFFF} again to go back.");
    new s[100];
    format(s, sizeof(s), "%s entered the admin zone", PI[playerid][pNames]);
    foreach(new i : Player) if(i != playerid && PI[i][pAdmin] > 0 && dostup[i]) RazxHud_Ticket(i, "info", "Admin zone", s);
    RazxAZ_Update();
    return 1;
}

forward RazxAZ_Unfreeze(playerid);
public RazxAZ_Unfreeze(playerid)
{
    if(IsPlayerConnected(playerid)) TogglePlayerControllable(playerid, true);
    return 1;
}

stock RazxAZ_Leave(playerid)
{
    RazxAZ_In[playerid] = false;
    SetPlayerInterior(playerid, RazxAZ_BackInt[playerid]);
    SetPlayerVirtualWorld(playerid, RazxAZ_BackVW[playerid]);
    SetPlayerPos(playerid, RazxAZ_Back[playerid][0], RazxAZ_Back[playerid][1], RazxAZ_Back[playerid][2]);
    SetPlayerFacingAngle(playerid, RazxAZ_Back[playerid][3]);
    SetCameraBehindPlayer(playerid);
    SendClientMessage(playerid, -1, "{FF2D55}[Razx] {FFFFFF}You left the admin zone.");
    return 1;
}

stock RazxAZ_Command(playerid)
{
    if(PI[playerid][pAdmin] < 1) return 0;
    if(!dostup[playerid]) return SendClientMessage(playerid, -1, "{FF2D55}[Razx] {FFFFFF}Log in as admin first: /alogin");
    if(GetPlayerState(playerid) == PLAYER_STATE_DRIVER || GetPlayerState(playerid) == PLAYER_STATE_PASSENGER) RemovePlayerFromVehicle(playerid);
    if(RazxAZ_In[playerid]) return RazxAZ_Leave(playerid);
    return RazxAZ_Enter(playerid);
}

// ======================================================================================
// /aztest - model test field for admins (virtual world 7172 at the bus station square).
// Every object stands with its ID number above it. Screenshots of this field show which
// objects this game cache really has, so the admin zone can be built only from those.
// /aztest again removes the field and takes you back.
// ======================================================================================

#define RAZX_TEST_VW    7172

new const RazxTestModels[] = {
    // big walls (10 m) - which texture looks best for the admin zone
    19375, 19376, 19377, 19378, 19379, 19380, 19381, 19382, 19383, 19384, 19385, 19386, 19387, 19388, 19389,
    19445, 19446, 19447, 19448, 19449, 19450, 19451, 19452, 19453, 19454, 19455, 19456, 19457, 19458, 19459,
    19460, 19461, 19462, 19463, 19464, 19465, 19353, 19325
};
new RazxTestObj[sizeof(RazxTestModels)] = {-1, ...};
new Text3D:RazxTestLbl[sizeof(RazxTestModels)];
new bool:RazxTestOn, RazxTestBy = -1;

cmd:aztest(playerid, params[])
{
    if(PI[playerid][pAdmin] < 1 || !dostup[playerid]) return 0;
    if(RazxTestOn)
    {
        for(new i = 0; i < sizeof(RazxTestModels); i++)
        {
            if(RazxTestObj[i] != -1) DestroyDynamicObject(RazxTestObj[i]);
            DestroyDynamic3DTextLabel(RazxTestLbl[i]);
            RazxTestObj[i] = -1;
        }
        RazxTestOn = false;
        SetPlayerVirtualWorld(playerid, 0);
        SendClientMessage(playerid, -1, "{FF2D55}[Razx] {FFFFFF}Test field removed.");
        return 1;
    }
    new Float:bx = 1872.94, Float:by = 2243.97, Float:bz = 14.30, s[16];
    for(new i = 0; i < sizeof(RazxTestModels); i++)
    {
        new Float:x = bx + (i % 10) * 13.0, Float:y = by + (i / 10) * 16.0;
        RazxTestObj[i] = CreateDynamicObject(RazxTestModels[i], x, y, bz + 3.0, 0.0, 0.0, 90.0, RAZX_TEST_VW, -1, -1, 250.0, 250.0);
        if(RazxTestModels[i] == 19482 || RazxTestModels[i] == 19483)
            SetDynamicObjectMaterialText(RazxTestObj[i], 0, "RAZX", OBJECT_MATERIAL_SIZE_256x128, "Arial", 60, 1, 0xFFFF2D55, 0xFF000000, 1);
        format(s, sizeof(s), "%d", RazxTestModels[i]);
        RazxTestLbl[i] = CreateDynamic3DTextLabel(s, 0xFFFF2D55, x, y - 1.0, bz + 2.0, 60.0, INVALID_PLAYER_ID, INVALID_VEHICLE_ID, 0, RAZX_TEST_VW);
    }
    RazxTestOn = true;
    RazxTestBy = playerid;
    SetPlayerVirtualWorld(playerid, RAZX_TEST_VW);
    SetPlayerInterior(playerid, 0);
    Streamer_UpdateEx(playerid, bx, by - 12.0, bz + 1.0, RAZX_TEST_VW, 0);
    SetPlayerPos(playerid, bx, by - 12.0, bz + 1.0);
    SetPlayerFacingAngle(playerid, 0.0);
    SendClientMessage(playerid, -1, "{FF2D55}[Razx] {FFFFFF}Test field: walk along the rows and take screenshots (the number = object ID). /aztest again = remove.");
    return 1;
}
