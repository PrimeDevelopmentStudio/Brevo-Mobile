// ======================================================================================
//  Brevo Mobile RP - own interiors (original Razx design, built only from SA-MP objects)
//    * apartment hallway + apartments Low / Medium / High
//    * businesses: 24/7, Diner, Bar, Club, Clothes, Ammo - each Low / Medium / High
//    * petrol pump props at every petrol station business
//  Everything is solid colour (material text background) because GTA SA props/textures
//  are Criminal Russia map parts in this cache. Objects are in every world (-1), so every
//  apartment / business gets its own copy through its virtual world.
//  The RAZX_* positions are defined at the top of brp.pwn (needed early by the gamemode).
// ======================================================================================
#if defined _razx_interiors_included
    #endinput
#endif
#define _razx_interiors_included

#define RIN_FZ          (2000.0)        // floor height of all Razx interiors
#define RIN_SD          (160.0)         // stream / draw distance
#define RIN_INTID       (3)             // interior id inside Razx interiors: fixed indoor light, no sky / weather

// business kinds RIN_SHOP .. RIN_AMMO are defined at the top of brp.pwn

// palettes per class (Low, Medium, High)
static const RIn_Floor[3] = {0xFF6B5544, 0xFF3E434B, 0xFF141417};
static const RIn_Wall[3]  = {0xFFE4DDD0, 0xFFF3F2EF, 0xFF24242A};
static const RIn_Ceil[3]  = {0xFFF0F0F0, 0xFFFFFFFF, 0xFF0E0E10};
static const RIn_Trim[3]  = {0xFF8C6A4F, 0xFF2E7D9A, 0xFFC9A44C};
static const RIn_Neon[3]  = {18652, 18652, 18650};
// business accent colour per kind
static const RIn_KindAccent[6] = {0xFF2BB673, 0xFFE8543E, 0xFFB5651D, 0xFFB14CFF, 0xFFFF6FA8, 0xFF5F6B3A};
static const RIn_KindTitle[6][] = {"RAZX MART 24/7", "RAZX DINER", "RAZX BAR", "RAZX CLUB", "RAZX WEAR", "RAZX ARMS"};
static const RIn_TierTitle[3][] = {"", "PLUS", "PREMIUM"};

// ---------------------------------------------------------------- basic helpers
stock RIn_O(model, Float:x, Float:y, Float:z, Float:rx = 0.0, Float:ry = 0.0, Float:rz = 0.0)
{
    return CreateDynamicObject(model, x, y, z, rx, ry, rz, -1, -1, -1, RIN_SD, RIN_SD);
}

stock RIn_Col(obj, color)
{
    SetDynamicObjectMaterialText(obj, 0, " ", OBJECT_MATERIAL_SIZE_256x256, "Arial", 24, 0, 0x00000000, color, 0);
    return obj;
}

// big wall/floor panel 19381 (10.5 x 9.63)
stock RIn_Panel(Float:x, Float:y, Float:z, Float:ry, Float:rz, color)
{
    return RIn_Col(RIn_O(19381, x, y, z, 0.0, ry, rz), color);
}

// small plain piece 19353 (3.2 wide, 3.5 high, 0.2 thick) in a solid colour
stock RIn_Piece(Float:x, Float:y, Float:z, Float:ry, Float:rz, color)
{
    return RIn_Col(RIn_O(19353, x, y, z, 0.0, ry, rz), color);
}

// sign board (19458) - the top half goes into the ceiling, text stays visible
stock RIn_Sign(Float:x, Float:y, Float:z, Float:rz, const text[], fontsize, bg, fg = 0xFFFFFFFF)
{
    new o = RIn_O(19458, x, y, z, 0.0, 0.0, rz);
    SetDynamicObjectMaterialText(o, 0, text, OBJECT_MATERIAL_SIZE_512x256, "Arial", fontsize, 1, fg, bg, 1);
    return o;
}

// room: nx * ny floor panels (10.5 x 9.63 each), walls and ceiling
stock RIn_Room(Float:cx, Float:cy, nx, ny, Float:h, fcol, wcol, ccol)
{
    new Float:W = nx * 10.5, Float:D = ny * 9.63, Float:x, Float:y;
    for(new ix = 0; ix < nx; ix++)
    {
        for(new iy = 0; iy < ny; iy++)
        {
            x = cx - W / 2.0 + 5.25 + ix * 10.5;
            y = cy - D / 2.0 + 4.815 + iy * 9.63;
            RIn_Panel(x, y, RIN_FZ, 90.0, 0.0, fcol);
            RIn_Panel(x, y, RIN_FZ + h, 90.0, 0.0, ccol);
        }
    }
    for(new iy = 0; iy < ny; iy++)
    {
        y = cy - D / 2.0 + 4.815 + iy * 9.63;
        RIn_Panel(cx - W / 2.0, y, RIN_FZ + h / 2.0, 0.0, 0.0, wcol);
        RIn_Panel(cx + W / 2.0, y, RIN_FZ + h / 2.0, 0.0, 0.0, wcol);
    }
    new n = floatround(W / 9.63, floatround_ceil);
    for(new i = 0; i < n; i++)
    {
        x = cx - W / 2.0 + 4.815 + i * 9.63;
        if(x > cx + W / 2.0 - 4.815) x = cx + W / 2.0 - 4.815;
        RIn_Panel(x, cy - D / 2.0, RIN_FZ + h / 2.0, 0.0, 90.0, wcol);
        RIn_Panel(x, cy + D / 2.0, RIN_FZ + h / 2.0, 0.0, 90.0, wcol);
    }
    return 1;
}

// low wall cladding (1.1 m) all around the room
stock RIn_Wains(Float:cx, Float:cy, Float:W, Float:D, color)
{
    new Float:p, n;
    n = floatround(W / 3.2, floatround_ceil);
    for(new i = 0; i < n; i++)
    {
        p = cx - W / 2.0 + 1.6 + i * 3.2;
        if(p > cx + W / 2.0 - 1.6) p = cx + W / 2.0 - 1.6;
        RIn_Piece(p, cy - D / 2.0 + 0.12, RIN_FZ - 0.65, 0.0, 90.0, color);
        RIn_Piece(p, cy + D / 2.0 - 0.12, RIN_FZ - 0.65, 0.0, 90.0, color);
    }
    n = floatround(D / 3.2, floatround_ceil);
    for(new i = 0; i < n; i++)
    {
        p = cy - D / 2.0 + 1.6 + i * 3.2;
        if(p > cy + D / 2.0 - 1.6) p = cy + D / 2.0 - 1.6;
        RIn_Piece(cx - W / 2.0 + 0.12, p, RIN_FZ - 0.65, 0.0, 0.0, color);
        RIn_Piece(cx + W / 2.0 - 0.12, p, RIN_FZ - 0.65, 0.0, 0.0, color);
    }
    return 1;
}

// ceiling light lines
stock RIn_Lights(Float:cx, Float:cy, Float:W, Float:D, Float:h, model)
{
    for(new Float:x = cx - W / 2.0 + 3.0; x <= cx + W / 2.0 - 2.0; x += 5.0)
    {
        for(new Float:y = cy - D / 2.0 + 2.5; y <= cy + D / 2.0 - 2.0; y += 4.8)
            RIn_O(model, x, y, RIN_FZ + h - 0.25, 0.0, 0.0, 90.0);
    }
    return 1;
}

// ---------------------------------------------------------------- furniture
// Everything here is made from the SA-MP wall set (texture pack "all_walls"), which is
// the only object set that always loads in this cache. Pieces that would be too big are
// pushed through the room wall, so only the right part is inside the room.
// dir = the way the furniture faces (into the room): 0 +Y, 1 -Y, 2 +X, 3 -X
stock RIn_Dir(dir, &Float:dx, &Float:dy)
{
    dx = 0.0; dy = 0.0;
    switch(dir) { case 0: dy = 1.0; case 1: dy = -1.0; case 2: dx = 1.0; default: dx = -1.0; }
    return 1;
}

// exit door: doorway wall (19383) on the inside of a wall + dark door leaf behind it
// (wx, wy) = point on the wall, dir = facing into the room
stock RIn_DoorAt(Float:wx, Float:wy, dir, wallcol, doorcol, const sign[])
{
    new Float:dx, Float:dy, Float:rz = (dir < 2) ? 90.0 : 0.0;
    RIn_Dir(dir, dx, dy);
    RIn_Piece(wx + dx * 0.16, wy + dy * 0.16, RIN_FZ + 1.75, 0.0, rz, doorcol);
    new o = RIn_O(19383, wx + dx * 0.30, wy + dy * 0.30, RIN_FZ + 1.75, 0.0, 0.0, rz);
    SetDynamicObjectMaterialText(o, 0, sign, OBJECT_MATERIAL_SIZE_256x256, "Arial", 34, 1, 0xFF3DDC84, wallcol, 1);
    RIn_O(18649, wx + dx * 0.45, wy + dy * 0.45, RIN_FZ + 2.75, 0.0, 0.0, (dir < 2) ? 0.0 : 90.0);
    return 1;
}

stock RIn_Door(Float:wx, Float:y, wallcol)
{
    return RIn_DoorAt(wx, y, 2, wallcol, 0xFF3B2A20, "EXIT\n\n\n\n\n\n");
}

// sofa against a wall (3.2 m long)
stock RIn_SofaWall(Float:wx, Float:wy, dir, seat, back)
{
    new Float:dx, Float:dy, Float:rz = (dir < 2) ? 90.0 : 0.0;
    RIn_Dir(dir, dx, dy);
    RIn_Piece(wx + dx * 0.15, wy + dy * 0.15, RIN_FZ - 0.80, 0.0, rz, back);      // backrest, top 0.95
    RIn_Piece(wx + dx * 0.95, wy + dy * 0.95, RIN_FZ - 1.30, 0.0, rz, seat);      // front, top 0.45
    RIn_Piece(wx - dx * 0.80, wy - dy * 0.80, RIN_FZ + 0.35, 90.0, rz, seat);     // seat
    return 1;
}

// bed against a wall (headboard on the wall, 2.2 m long, 3.2 m wide)
stock RIn_BedWall(Float:wx, Float:wy, dir, sheet, foot, head)
{
    new Float:dx, Float:dy, Float:rz = (dir < 2) ? 90.0 : 0.0;
    RIn_Dir(dir, dx, dy);
    RIn_Piece(wx + dx * 0.12, wy + dy * 0.12, RIN_FZ - 0.45, 0.0, rz, head);      // headboard, top 1.3
    RIn_Piece(wx + dx * 2.20, wy + dy * 2.20, RIN_FZ - 1.25, 0.0, rz, foot);      // foot, top 0.5
    RIn_Piece(wx + dx * 0.45, wy + dy * 0.45, RIN_FZ + 0.40, 90.0, rz, sheet);    // mattress
    new o = RIn_Piece(wx + dx * 0.55, wy + dy * 0.55, RIN_FZ + 0.42, 90.0, rz, sheet);   // pillow line
    SetDynamicObjectMaterialText(o, 0, "\n\n\n\n\n\n_______", OBJECT_MATERIAL_SIZE_256x256, "Arial", 30, 1, 0xFFD0D0D0, sheet, 1);
    return 1;
}

// wardrobe against a wall (front 0.6 m from the wall, 2.2 m high)
stock RIn_WardWall(Float:wx, Float:wy, dir, color)
{
    new Float:dx, Float:dy, Float:rz = (dir < 2) ? 90.0 : 0.0;
    RIn_Dir(dir, dx, dy);
    new o = RIn_Piece(wx + dx * 0.6, wy + dy * 0.6, RIN_FZ + 0.45, 0.0, rz, color);
    SetDynamicObjectMaterialText(o, 0, "|   |", OBJECT_MATERIAL_SIZE_256x256, "Arial", 40, 1, 0xFFB08A60, color, 1);
    RIn_Piece(wx - dx * 1.15, wy - dy * 1.15, RIN_FZ + 2.2, 90.0, rz, color);
    return 1;
}

// free standing TV wall (3.2 m wide) with a big TV on one side
stock RIn_TvWall(Float:x, Float:y, dir, color)
{
    new Float:dx, Float:dy, Float:rz = (dir < 2) ? 90.0 : 0.0;
    RIn_Dir(dir, dx, dy);
    RIn_Piece(x, y, RIN_FZ + 0.6, 0.0, rz, color);                               // top 2.35
    new Float:tz;
    switch(dir) { case 0: tz = 180.0; case 1: tz = 0.0; case 2: tz = 90.0; default: tz = 270.0; }
    RIn_O(19786, x + dx * 0.16, y + dy * 0.16, RIN_FZ + 1.5, 0.0, 0.0, tz);
    return 1;
}

// rug: flat piece just above the floor
stock RIn_Rug(Float:x, Float:y, Float:rz, color)
{
    return RIn_Piece(x, y, RIN_FZ + 0.06, 90.0, rz, color);
}

// table with 4 chairs (19922 + 19999; chair faces -Y at rz 0)
stock RIn_Table(Float:x, Float:y)
{
    RIn_O(19922, x, y, RIN_FZ + 0.05);
    RIn_O(19999, x, y + 1.0, RIN_FZ + 0.05, 0.0, 0.0, 0.0);
    RIn_O(19999, x, y - 1.0, RIN_FZ + 0.05, 0.0, 0.0, 180.0);
    RIn_O(19999, x + 1.0, y, RIN_FZ + 0.05, 0.0, 0.0, 270.0);
    RIn_O(19999, x - 1.0, y, RIN_FZ + 0.05, 0.0, 0.0, 90.0);
    return 1;
}

// counter along Y (from 19353 pieces), x = centre. pieces of 3.2 m
stock RIn_Counter(Float:x, Float:cy, pieces, front, top)
{
    for(new i = 0; i < pieces; i++)
    {
        new Float:y = cy - (pieces - 1) * 1.6 + i * 3.2;
        RIn_Piece(x - 0.6, y, RIN_FZ - 0.65, 0.0, 0.0, front);
        RIn_Piece(x + 0.6, y, RIN_FZ - 0.65, 0.0, 0.0, front);
        RIn_Piece(x, y, RIN_FZ + 1.1, 90.0, 90.0, top);
    }
    return 1;
}

// kitchen row along a north wall (y = wall), from x to the east
stock RIn_Kitchen(Float:x, Float:wy, hood)
{
    RIn_O(19916, x, wy - 0.5, RIN_FZ + 0.05, 0.0, 0.0, 0.0);
    RIn_O(19929, x + 1.6, wy - 0.6, RIN_FZ + 0.05, 0.0, 0.0, 0.0);
    RIn_O(19923, x + 3.4, wy - 0.7, RIN_FZ + 0.05, 0.0, 0.0, 0.0);
    RIn_O(19929, x + 5.2, wy - 0.6, RIN_FZ + 0.05, 0.0, 0.0, 0.0);
    RIn_O(19830, x + 5.2, wy - 0.6, RIN_FZ + 1.08);
    RIn_O(19835, x + 1.6, wy - 0.6, RIN_FZ + 1.08);
    if(hood) RIn_O(19924, x + 3.4, wy - 0.5, RIN_FZ + 2.4, 0.0, 0.0, 0.0);
    return 1;
}

// ====================================================================== HALLWAY
stock RIn_BuildHall()
{
    new Float:cx = RAZX_HALL_X, Float:cy = RAZX_HALL_Y, wall = 0xFFEDEAE4;
    RIn_Room(cx, cy, 2, 1, 3.8, 0xFF2B2D33, wall, 0xFFF6F6F6);
    RIn_Wains(cx, cy, 21.0, 9.63, 0xFF5A4636);
    for(new Float:x = cx - 5.0; x <= cx + 6.0; x += 3.5) RIn_Rug(x, cy, 90.0, 0xFF7A1F2B);
    RIn_Lights(cx, cy, 21.0, 9.63, 3.8, 18652);
    // lift on the west wall
    RIn_O(18756, cx - 10.4, cy - 0.75, RIN_FZ + 1.2, 0.0, 0.0, 90.0);
    RIn_O(18757, cx - 10.4, cy + 0.75, RIN_FZ + 1.2, 0.0, 0.0, 90.0);
    RIn_DoorAt(cx - 10.5, cy, 2, wall, 0xFF8A8F96, "LIFT\n\n\n\n\n\n");
    // 4 apartment doors (same on every floor)
    RIn_DoorAt(cx - 2.0, cy + 4.815, 1, wall, 0xFF4A3426, "1\n\n\n\n\n\n");
    RIn_DoorAt(cx + 6.0, cy + 4.815, 1, wall, 0xFF4A3426, "2\n\n\n\n\n\n");
    RIn_DoorAt(cx - 2.0, cy - 4.815, 0, wall, 0xFF4A3426, "3\n\n\n\n\n\n");
    RIn_DoorAt(cx + 6.0, cy - 4.815, 0, wall, 0xFF4A3426, "4\n\n\n\n\n\n");
    RIn_SofaWall(cx + 10.5, cy, 3, 0xFF3A3F47, 0xFF2A2E35);
    RIn_O(19825, cx + 10.4, cy, RIN_FZ + 2.6, 0.0, 0.0, 270.0);   // clock
    return 1;
}

// ===================================================================== APARTMENTS
// t: 0 Low, 1 Medium, 2 High
stock RIn_BuildApt(t)
{
    new Float:cx, Float:cy = RAZX_APT_Y, nx, ny, Float:h;
    switch(t)
    {
        case 0: { cx = RAZX_APT1_X; nx = 2; ny = 1; h = 3.6; }
        case 1: { cx = RAZX_APT2_X; nx = 2; ny = 2; h = 3.8; }
        default:{ cx = RAZX_APT3_X; nx = 3; ny = 2; h = 4.4; }
    }
    new Float:W = nx * 10.5, Float:D = ny * 9.63, Float:wx = cx - W / 2.0, Float:ex = cx + W / 2.0;
    new Float:ny2 = cy + D / 2.0, Float:sy2 = cy - D / 2.0;
    new floorc = (t == 0) ? 0xFF7A5C45 : ((t == 1) ? 0xFF8A8F96 : 0xFF17171A);
    new wallc = RIn_Wall[t], trim = RIn_Trim[t];
    new sofa = (t == 2) ? 0xFFEDE6D8 : 0xFF4B5563, sofab = (t == 2) ? 0xFFC9A44C : 0xFF374151;
    RIn_Room(cx, cy, nx, ny, h, floorc, wallc, RIn_Ceil[t]);
    RIn_Wains(cx, cy, W, D, (t == 2) ? 0xFF0E0E10 : trim);
    RIn_Lights(cx, cy, W, D, h, RIn_Neon[t]);
    RIn_Door(wx, cy, wallc);

    // kitchen on the north wall (west side)
    RIn_Kitchen(wx + 1.2, ny2, t >= 1);

    // day / night partition with a walkway in the middle
    new Float:px = (t == 2) ? cx + 3.0 : cx + 1.5;
    for(new Float:y = sy2 + 1.6; y <= ny2 - 1.6; y += 3.2)
    {
        if(y > cy - 1.6 && y < cy + 1.6) continue;
        if(t == 2) RIn_Col(RIn_O(19325, px, y, RIN_FZ + 1.9, 0.0, 0.0, 0.0), 0x66C9A44C);
        else RIn_Piece(px, y, RIN_FZ + 1.75, 0.0, 0.0, wallc);
    }

    // living: sofa on the south wall, TV in front of it
    new Float:lx = wx + 9.0;
    if(t == 0)
    {
        RIn_SofaWall(lx, sy2, 0, sofa, sofab);
        RIn_O(19787, lx, ny2 - 0.25, RIN_FZ + 1.8, 0.0, 0.0, 0.0);
        RIn_Rug(lx, cy, 90.0, 0xFF3B4A5C);
    }
    else
    {
        lx = wx + 6.0;
        RIn_SofaWall(lx, sy2, 0, sofa, sofab);
        RIn_TvWall(lx, sy2 + 5.0, 1, wallc);
        RIn_Rug(lx, sy2 + 3.2, 90.0, (t == 2) ? 0xFFC9A44C : 0xFF3B4A5C);
        RIn_Table(wx + 5.0, ny2 - 4.0);            // dining
    }
    RIn_O(19172 + t, wx + 3.0, sy2 + 0.15, RIN_FZ + 2.0, 0.0, 0.0, 180.0);

    // bedroom: bed on the east wall, wardrobe on the north wall, TV on the partition
    new Float:by = (t == 0) ? cy + 2.6 : cy + 5.0;
    RIn_BedWall(ex, by, 3, 0xFFF4F4F4, (t == 2) ? 0xFF1F2A44 : 0xFF6B7280, (t == 2) ? 0xFFC9A44C : 0xFF4A3426);
    RIn_WardWall(ex - 5.0, (t == 0) ? sy2 : ny2, (t == 0) ? 0 : 1, 0xFF5A4636);
    if(t < 2) RIn_O(19787, px + 0.25, by, RIN_FZ + 1.8, 0.0, 0.0, 90.0);
    else RIn_TvWall(ex - 7.0, by, 2, 0xFF1A1A1E);

    if(t >= 1)
    {
        // work desk on the south wall of the bedroom
        RIn_O(19929, ex - 3.0, sy2 + 0.6, RIN_FZ + 0.05, 0.0, 0.0, 180.0);
        RIn_O(19893, ex - 3.0, sy2 + 0.6, RIN_FZ + 1.08, 0.0, 0.0, 0.0);
        RIn_O(19999, ex - 3.0, sy2 + 1.7, RIN_FZ + 0.05, 0.0, 0.0, 180.0);
        RIn_O(19174, ex - 3.0, sy2 + 0.15, RIN_FZ + 2.4, 0.0, 0.0, 180.0);
        RIn_Rug(ex - 3.0, by, 0.0, 0xFF6B7280);
    }
    if(t == 2)
    {
        // lounge between living and bedroom
        RIn_SofaWall(cx - 2.0, sy2, 0, 0xFF1F2A44, 0xFF141A2B);
        RIn_O(19474, cx - 2.0, sy2 + 4.0, RIN_FZ + 0.05);
        RIn_O(19806, lx, sy2 + 3.0, RIN_FZ + h - 0.6);
        RIn_O(19806, cx - 2.0, sy2 + 4.0, RIN_FZ + h - 0.6);
        RIn_O(19806, wx + 5.0, ny2 - 4.0, RIN_FZ + h - 0.6);
        RIn_O(19940, wx + 0.35, ny2 - 7.5, RIN_FZ + 1.6, 0.0, 0.0, 90.0);
        RIn_O(19820, wx + 0.4, ny2 - 7.8, RIN_FZ + 1.7);
        RIn_O(19822, wx + 0.4, ny2 - 7.2, RIN_FZ + 1.7);
        RIn_O(19618, ex - 0.6, sy2 + 5.0, RIN_FZ + 0.05, 0.0, 0.0, 270.0);   // safe
    }
    return 1;
}

// ===================================================================== BUSINESSES
stock RIn_BizCenter(kind, t, &Float:cx, &Float:cy)
{
    // row by kind, column by class
    static const Float:colX[2][3] = {
        {-2800.0, -2740.0, -2680.0},
        {-2610.0, -2540.0, -2470.0}
    };
    switch(kind)
    {
        case RIN_SHOP:    { cx = colX[0][t]; cy = -2720.0; }
        case RIN_DINER:   { cx = colX[1][t]; cy = -2720.0; }
        case RIN_BAR:     { cx = colX[0][t]; cy = -2640.0; }
        case RIN_CLUB:    { cx = colX[1][t]; cy = -2640.0; }
        case RIN_CLOTHES: { cx = colX[0][t]; cy = -2560.0; }
        default:          { cx = colX[1][t]; cy = -2560.0; }
    }
    return 1;
}

stock RIn_BizSize(t, &nx, &ny)
{
    switch(t)
    {
        case 0: { nx = 2; ny = 1; }
        case 1: { nx = 2; ny = 2; }
        default:{ nx = 3; ny = 2; }
    }
    return 1;
}

// exit (arrival) point and the ALT menu point of a business interior
stock RIn_BizPoints(kind, t, &Float:ex, &Float:ey, &Float:ez, &Float:mx, &Float:my, &Float:mz)
{
    new Float:cx, Float:cy, nx, ny;
    RIn_BizCenter(kind, t, cx, cy);
    RIn_BizSize(t, nx, ny);
    new Float:W = nx * 10.5;
    ex = cx - W / 2.0 + 1.6; ey = cy; ez = RIN_FZ + 1.0;
    mx = cx + W / 2.0 - 5.6; my = cy; mz = RIN_FZ + 1.0;
    return 1;
}

// "exitx,exity,exitz,menux,menuy,menuz,int,icon,type" for the addbiz flow
stock RIn_BizString(kind, t, dest[], size = sizeof dest)
{
    new Float:ex, Float:ey, Float:ez, Float:mx, Float:my, Float:mz, icon, type;
    RIn_BizPoints(kind, t, ex, ey, ez, mx, my, mz);
    switch(kind)
    {
        case RIN_SHOP:    { icon = 0;  type = 1; }
        case RIN_DINER:   { icon = 29; type = 3; }
        case RIN_BAR:     { icon = 49; type = 5; }
        case RIN_CLUB:    { icon = 48; type = 4; }
        case RIN_CLOTHES: { icon = 45; type = 6; }
        default:          { icon = 6;  type = 7; }
    }
    format(dest, size, "%.4f,%.4f,%.4f,%.4f,%.4f,%.4f,%d,%d,%d", ex, ey, ez, mx, my, mz, RIN_INTID, icon, type);
    return 1;
}

stock RIn_BuildBiz(kind, t)
{
    new Float:cx, Float:cy, nx, ny;
    RIn_BizCenter(kind, t, cx, cy);
    RIn_BizSize(t, nx, ny);
    new Float:W = nx * 10.5, Float:D = ny * 9.63, Float:h = (t == 2) ? 5.0 : 4.5;
    new Float:wx = cx - W / 2.0, Float:ex = cx + W / 2.0, Float:ny2 = cy + D / 2.0, Float:sy2 = cy - D / 2.0;
    new acc = RIn_KindAccent[kind];
    new floorc = RIn_Floor[t], wallc = RIn_Wall[t];
    if(kind == RIN_SHOP && t < 2) floorc = 0xFFCFD3D8;
    if(kind == RIN_CLUB) { floorc = 0xFF0C0C10; wallc = 0xFF15121C; }
    if(kind == RIN_AMMO) { floorc = 0xFF2B2B2B; wallc = (t == 2) ? 0xFF1E2118 : 0xFF6E6A5E; }
    if(kind == RIN_BAR && t < 2) { floorc = 0xFF4A3426; wallc = 0xFF6B4A35; }

    RIn_Room(cx, cy, nx, ny, h, floorc, wallc, (kind == RIN_CLUB) ? 0xFF060608 : RIn_Ceil[t]);
    RIn_Wains(cx, cy, W, D, (t == 2) ? 0xFF0E0E10 : acc);
    RIn_Lights(cx, cy, W, D, h, (kind == RIN_CLUB) ? 18651 : RIn_Neon[t]);
    RIn_Door(wx, cy, wallc);

    // sign above the counter on the east wall
    new title[64];
    if(t == 0) format(title, sizeof(title), "%s", RIn_KindTitle[kind]);
    else format(title, sizeof(title), "%s\n{C9A44C}%s", RIn_KindTitle[kind], RIn_TierTitle[t]);
    RIn_Sign(ex - 0.15, cy, RIN_FZ + h - 0.4, 0.0, title, 54, 0xFF0B0B0E, acc);

    // counter (ALT point is 1.5 m in front of it)
    new Float:ctx = ex - 3.2;
    RIn_Counter(ctx, cy, (t == 0) ? 2 : 3, acc, (t == 2) ? 0xFF0E0E10 : 0xFFF2F2F2);
    RIn_O(19893, ctx, cy - 1.0, RIN_FZ + 1.22, 0.0, 0.0, 90.0);     // till
    RIn_O(19807, ctx, cy + 1.0, RIN_FZ + 1.22, 0.0, 0.0, 90.0);     // phone

    switch(kind)
    {
        case RIN_SHOP:
        {
            for(new Float:y = sy2 + 1.8; y <= ny2 - 1.8; y += 2.6)
            {
                if(y > cy - 1.6 && y < cy + 1.6) continue;
                RIn_O(19640, cx - 2.0, y, RIN_FZ + 0.05, 0.0, 0.0, 90.0);
                if(t >= 1) RIn_O(19640, cx - 6.0, y, RIN_FZ + 0.05, 0.0, 0.0, 90.0);
            }
            for(new Float:x = wx + 4.0; x <= ctx - 3.0; x += 1.6) RIn_O(19916, x, ny2 - 0.5, RIN_FZ + 0.05, 0.0, 0.0, 180.0);
            RIn_O(19636, wx + 2.0, cy + 3.0, RIN_FZ + 0.05);
            RIn_O(19637, wx + 3.2, cy + 3.0, RIN_FZ + 0.05);
            RIn_O(19638, wx + 2.0, cy - 3.0, RIN_FZ + 0.05);
            RIn_O(19592, wx + 1.2, cy + 1.6, RIN_FZ + 0.05);
            RIn_O(19592, wx + 1.2, cy + 1.9, RIN_FZ + 0.05);
            RIn_O(19526, wx + 0.5, sy2 + 1.5, RIN_FZ + 0.05, 0.0, 0.0, 90.0);   // ATM
            RIn_O(19561, ctx, cy - 2.0, RIN_FZ + 1.22);
            RIn_O(19569, ctx, cy + 2.0, RIN_FZ + 1.22);
        }
        case RIN_DINER:
        {
            new tables = (t == 0) ? 2 : ((t == 1) ? 4 : 6);
            for(new i = 0; i < tables; i++)
            {
                new Float:x = wx + 4.5 + (i / 2) * 4.0, Float:y = (i % 2 == 0) ? cy + 3.0 : cy - 3.0;
                if(ny == 2) y = (i % 2 == 0) ? cy + 5.0 : cy - 5.0;
                RIn_Table(x, y);
                RIn_Rug(x, y, 0.0, 0xFFE8543E);
            }
            RIn_O(19923, ex - 0.8, cy + 3.5, RIN_FZ + 0.05, 0.0, 0.0, 270.0);
            RIn_O(19924, ex - 0.8, cy + 3.5, RIN_FZ + 2.5, 0.0, 0.0, 270.0);
            RIn_O(19916, ex - 0.6, cy - 3.5, RIN_FZ + 0.05, 0.0, 0.0, 270.0);
            RIn_O(19811, ctx, cy - 2.0, RIN_FZ + 1.22);
            RIn_O(19580, ctx, cy + 2.0, RIN_FZ + 1.22);
            RIn_O(19787, wx + 0.25, ny2 - 2.5, RIN_FZ + 2.2, 0.0, 0.0, 90.0);
        }
        case RIN_BAR:
        {
            for(new Float:y = cy - 3.0; y <= cy + 3.0; y += 1.5)
            {
                RIn_O(19999, ctx - 1.6, y, RIN_FZ + 0.05, 0.0, 0.0, 90.0);
                RIn_O(19818 + floatround(floatabs(y - cy)) % 2, ctx, y, RIN_FZ + 1.22);
            }
            for(new i = 0; i < 5; i++) RIn_O(19820 + i, ex - 0.4, cy - 2.0 + i, RIN_FZ + 1.6);
            RIn_O(19940, ex - 0.35, cy, RIN_FZ + 1.5, 0.0, 0.0, 270.0);
            RIn_O(19812, ex - 0.8, cy + 3.8, RIN_FZ + 0.5);
            RIn_O(19812, ex - 0.8, cy - 3.8, RIN_FZ + 0.5);
            RIn_SofaWall(wx, ny2 - 1.7, 2, 0xFF7A1F2B, 0xFF4A1219);
            RIn_SofaWall(wx, sy2 + 1.7, 2, 0xFF7A1F2B, 0xFF4A1219);
            RIn_O(19786, wx + 0.25, cy + 3.0, RIN_FZ + 2.6, 0.0, 0.0, 90.0);
            if(t >= 1) RIn_O(19474, cx - 2.0, cy + D / 2.0 - 3.5, RIN_FZ + 0.05);
            if(t == 2) { RIn_O(19474, cx - 2.0, cy - D / 2.0 + 3.5, RIN_FZ + 0.05); RIn_O(19806, cx - 2.0, cy, RIN_FZ + h - 0.6); }
        }
        case RIN_CLUB:
        {
            // dance floor tiles
            static const tiles[3] = {0xFFB14CFF, 0xFF00D1FF, 0xFFFF2D9A};
            new rows = (t == 0) ? 2 : 3, cols = (t == 2) ? 4 : 3;
            for(new a = 0; a < cols; a++)
                for(new b = 0; b < rows; b++)
                    RIn_Rug(cx - 3.5 + a * 3.5 - (cols - 3) * 1.75, cy - (rows - 1) * 1.6 + b * 3.2, 90.0, tiles[(a + b) % 3]);
            RIn_O(19159, cx - 1.75, cy, RIN_FZ + h - 0.8);
            RIn_O(18653, cx - 6.0, cy + 3.0, RIN_FZ + h - 0.3);
            RIn_O(18654, cx + 2.5, cy - 3.0, RIN_FZ + h - 0.3);
            RIn_O(18655, cx - 6.0, cy - 3.0, RIN_FZ + h - 0.3);
            // stage + DJ on the north side
            RIn_O(19608, cx - 3.0, ny2 - 2.8, RIN_FZ - 0.1, 0.0, 0.0, 180.0);
            RIn_O(19609, cx - 4.5, ny2 - 2.2, RIN_FZ + 0.9, 0.0, 0.0, 180.0);
            RIn_O(19612, cx - 1.5, ny2 - 1.2, RIN_FZ + 0.9, 0.0, 0.0, 180.0);
            RIn_O(19613, cx - 0.5, ny2 - 1.2, RIN_FZ + 0.9, 0.0, 0.0, 180.0);
            RIn_O(19611, cx - 3.0, ny2 - 3.6, RIN_FZ + 0.9, 0.0, 0.0, 180.0);
            for(new i = 0; i < 4; i++) RIn_O(19820 + i, ex - 0.4, cy - 1.5 + i, RIN_FZ + 1.6);
            RIn_O(19940, ex - 0.35, cy, RIN_FZ + 1.5, 0.0, 0.0, 270.0);
            // VIP sofas on the south side
            RIn_SofaWall(cx - 4.0, sy2, 0, 0xFF2A1438, 0xFFB14CFF);
            if(t >= 1) RIn_SofaWall(wx, sy2 + 3.0, 2, 0xFF2A1438, 0xFFB14CFF);
            RIn_O(19786, wx + 0.25, cy + 3.5, RIN_FZ + 2.6, 0.0, 0.0, 90.0);
            for(new Float:x = wx + 2.0; x <= ex - 2.0; x += 5.0)
            {
                RIn_O(18651, x, ny2 - 0.2, RIN_FZ + 0.2);
                RIn_O(18648, x, sy2 + 0.2, RIN_FZ + 0.2);
            }
        }
        case RIN_CLOTHES:
        {
            // display tables with hats and caps, mirrors, changing booths
            new n = (t == 0) ? 2 : 4;
            for(new i = 0; i < n; i++)
            {
                new Float:x = cx - 4.0 - (i / 2) * 4.0, Float:y = (i % 2 == 0) ? cy + 2.6 : cy - 2.6;
                RIn_O(19929, x, y, RIN_FZ + 0.05, 0.0, 0.0, 90.0);
                RIn_O(18926 + i, x, y - 0.4, RIN_FZ + 1.12);
                RIn_O(18939 + i, x, y + 0.4, RIN_FZ + 1.12);
                RIn_O(18947 + i, x, y, RIN_FZ + 1.12);
            }
            for(new Float:x = wx + 3.5; x <= ctx - 3.0; x += 3.2)
            {
                RIn_Col(RIn_O(19325, x, ny2 - 0.2, RIN_FZ + 1.9, 0.0, 0.0, 90.0), 0x88DDE6EE);   // mirrors
                RIn_O(19640, x, sy2 + 0.8, RIN_FZ + 0.05, 0.0, 0.0, 0.0);
            }
            // two changing booths with curtains
            for(new i = 0; i < 2; i++)
            {
                new Float:bx = ex - 1.8 - i * 0.0, Float:by = (i == 0) ? ny2 - 1.8 : sy2 + 1.8;
                RIn_Piece(bx - 1.6, by, RIN_FZ + 1.4, 0.0, 0.0, RIn_KindAccent[RIN_CLOTHES]);
            }
            RIn_Rug(cx - 6.0, cy, 90.0, 0xFFFFD6E6);
        }
        default: // ammo
        {
            RIn_O(18885, ex - 0.6, cy + 4.0, RIN_FZ + 0.05, 0.0, 0.0, 270.0);
            RIn_O(18885, ex - 0.6, cy - 4.0, RIN_FZ + 0.05, 0.0, 0.0, 270.0);
            for(new Float:y = cy - 2.4; y <= cy + 2.4; y += 1.2) RIn_O(19832, ctx, y, RIN_FZ + 1.22);
            RIn_O(19995, ctx, cy + 0.6, RIN_FZ + 1.25);
            RIn_O(19899, wx + 0.5, ny2 - 1.5, RIN_FZ + 0.05, 0.0, 0.0, 90.0);
            RIn_O(19900, wx + 0.5, sy2 + 1.5, RIN_FZ + 0.05, 0.0, 0.0, 90.0);
            RIn_O(19815, cx, ny2 - 0.15, RIN_FZ + 1.8, 0.0, 0.0, 0.0);
            RIn_O(19805, cx, sy2 + 0.15, RIN_FZ + 1.8, 0.0, 0.0, 180.0);
            if(t >= 1) { RIn_O(19921, cx - 3.0, cy + 3.0, RIN_FZ + 0.05); RIn_O(19618, ex - 0.6, cy + 6.5, RIN_FZ + 0.05, 0.0, 0.0, 270.0); }
            if(t == 2) RIn_O(19941, ctx, cy - 0.6, RIN_FZ + 1.22);
        }
    }
    return 1;
}

// ===================================================================== PETROL PUMPS
stock RIn_Petrol(Float:x, Float:y, Float:z)
{
    new Float:g = z - 1.0;
    for(new i = -1; i <= 1; i += 2)
    {
        new Float:px = x + 2.5 * i;
        // fuel pillar (all_walls piece, 2 m above the ground, text on both sides)
        new o = RIn_O(19353, px, y + 2.0, g + 0.25, 0.0, 0.0, 0.0);
        SetDynamicObjectMaterialText(o, 0, "RAZX\nFUEL\n\n\n", OBJECT_MATERIAL_SIZE_256x256, "Arial", 42, 1, 0xFFFFFFFF, 0xFFFF2D55, 1);
    }
    new s = RIn_O(19458, x, y + 2.0, g + 5.2, 0.0, 90.0, 90.0);        // canopy
    SetDynamicObjectMaterialText(s, 0, "{FF2D55}RAZX {FFFFFF}FUEL", OBJECT_MATERIAL_SIZE_512x256, "Arial", 60, 1, 0xFFFFFFFF, 0xFF0B0B0E, 1);
    return 1;
}

// ===================================================================== remap old businesses
// old preset interiors (GTA / old map interiors missing in this cache) -> Razx interiors
static const Float:RIn_OldExit[][3] = {
    {-901.704, -2028.88, 25.8054},      // 24/7
    {249.364, 83.7743, 1201.93},        // diner
    {-204.2834, 371.8710, 1202.1244},   // beer bar
    {364.9063, -11.7721, 1001.8516},    // cluckin bell
    {493.3561, -24.8449, 1000.6797},    // alhambra
    {-2636.6792, 1402.4634, 906.4609},  // jizzy
    {1204.7395, -13.8515, 1000.9219},   // pig pen
    {501.9752, -67.5652, 998.7578},     // misty
    {207.6152, -111.2655, 1005.1328},   // binco
    {227.4678, -8.2005, 1002.2109},     // victim
    {285.6278, -41.8042, 1001.5156},    // ammo 1
    {285.8170, -86.7527, 1001.5229},    // ammo 2
    {296.9726, -112.0702, 1001.5156}    // ammo 3
};
static const RIn_OldKind[][2] = {
    {RIN_SHOP, 1}, {RIN_DINER, 1}, {RIN_BAR, 0}, {RIN_DINER, 0}, {RIN_CLUB, 2}, {RIN_CLUB, 1}, {RIN_CLUB, 0},
    {RIN_BAR, 1}, {RIN_CLOTHES, 0}, {RIN_CLOTHES, 2}, {RIN_AMMO, 0}, {RIN_AMMO, 1}, {RIN_AMMO, 2}
};

// returns 1 if the business was moved into a Razx interior
stock RIn_RemapBiz(idx)
{
    for(new i = 0; i < sizeof(RIn_OldExit); i++)
    {
        if(floatabs(BizzInfo[idx][bExitx] - RIn_OldExit[i][0]) < 3.0 && floatabs(BizzInfo[idx][bExity] - RIn_OldExit[i][1]) < 3.0 && floatabs(BizzInfo[idx][bExitz] - RIn_OldExit[i][2]) < 3.0)
        {
            new Float:ex, Float:ey, Float:ez, Float:mx, Float:my, Float:mz;
            RIn_BizPoints(RIn_OldKind[i][0], RIn_OldKind[i][1], ex, ey, ez, mx, my, mz);
            BizzInfo[idx][bExitx] = ex; BizzInfo[idx][bExity] = ey; BizzInfo[idx][bExitz] = ez;
            BizzInfo[idx][bMenux] = mx; BizzInfo[idx][bMenuy] = my; BizzInfo[idx][bMenuz] = mz;
            BizzInfo[idx][bInt] = RIN_INTID;
            new q[300];
            mysql_format(connects, q, sizeof(q), "UPDATE `"TABLE_BIZZ"` SET `bExitx`='%f',`bExity`='%f',`bExitz`='%f',`bMenux`='%f',`bMenuy`='%f',`bMenuz`='%f',`bInt`='%d' WHERE `bID`='%d'",
                ex, ey, ez, mx, my, mz, RIN_INTID, BizzInfo[idx][bID]);
            mysql_tquery(connects, q, "", "");
            return 1;
        }
    }
    // already in a Razx interior (v13 used interior 0)
    if(floatabs(BizzInfo[idx][bExitz] - (RIN_FZ + 1.0)) < 2.0 && BizzInfo[idx][bInt] != RIN_INTID)
    {
        BizzInfo[idx][bInt] = RIN_INTID;
        new q[128];
        mysql_format(connects, q, sizeof(q), "UPDATE `"TABLE_BIZZ"` SET `bInt`='%d' WHERE `bID`='%d'", RIN_INTID, BizzInfo[idx][bID]);
        mysql_tquery(connects, q, "", "");
        return 1;
    }
    return 0;
}

// old hallway door spots -> new hallway (by slot 0..3)
stock RIn_RemapAptDoor(i)
{
    static const Float:old[4][2] = {{-1466.5449, -797.0806}, {-1468.0063, -797.6807}, {-1468.0082, -800.8185}, {-1466.5521, -801.5156}};
    for(new k = 0; k < 4; k++)
    {
        if(floatabs(ap_info[i][ap_pos][0] - old[k][0]) < 0.3 && floatabs(ap_info[i][ap_pos][1] - old[k][1]) < 0.3)
        {
            ap_info[i][ap_pos][0] = apartment_beggar[k][0];
            ap_info[i][ap_pos][1] = apartment_beggar[k][1];
            ap_info[i][ap_pos][2] = apartment_beggar[k][2];
            ap_info[i][ap_pos][3] = apartment_beggar[k][3];
            new q[200];
            mysql_format(connects, q, sizeof(q), "UPDATE `apartment` SET `a_pos_x`='%f',`a_pos_y`='%f',`a_pos_z`='%f',`a_pos_c`='%f' WHERE `a_id`='%d'",
                ap_info[i][ap_pos][0], ap_info[i][ap_pos][1], ap_info[i][ap_pos][2], ap_info[i][ap_pos][3], ap_info[i][ap_id]);
            mysql_tquery(connects, q, "", "");
            return 1;
        }
    }
    return 0;
}

// load the objects around the player before the fall (called from SetPPos / SetPlayerPosEx)
stock RIn_InBand(Float:z) return (z > RIN_FZ - 5.0 && z < RIN_FZ + 10.0);

stock RIn_Hold(playerid, Float:x, Float:y, Float:z)
{
    if(!RIn_InBand(z))
    {
        // leaving a Razx interior: back to the normal world light
        if(GetPlayerInterior(playerid) == RIN_INTID && GetPVarInt(playerid, "RIn_In")) SetPlayerInteriorEx(playerid, 0);
        DeletePVar(playerid, "RIn_In");
        return 0;
    }
    SetPVarInt(playerid, "RIn_In", 1);
    Streamer_UpdateEx(playerid, x, y, z, -1, -1, STREAMER_TYPE_OBJECT, 1500, 1);
    // the gamemode sets interior 0 right after the teleport; switch to the indoor light afterwards
    SetTimerEx("RIn_FixInt", 250, false, "d", playerid);
    return 1;
}

forward RIn_FixInt(playerid);
public RIn_FixInt(playerid)
{
    if(!IsPlayerConnected(playerid)) return 0;
    new Float:x, Float:y, Float:z;
    GetPlayerPos(playerid, x, y, z);
    if(RIn_InBand(z) && GetPlayerInterior(playerid) != RIN_INTID) SetPlayerInteriorEx(playerid, RIN_INTID);
    return 1;
}

stock RIn_BuildAll()
{
    RIn_BuildHall();
    for(new t = 0; t < 3; t++) RIn_BuildApt(t);
    for(new k = 0; k < 6; k++) for(new t = 0; t < 3; t++) RIn_BuildBiz(k, t);
    printf("[Razx] interiors built: hallway, 3 apartments, 18 businesses (%d objects)", CountDynamicObjects());
    return 1;
}
