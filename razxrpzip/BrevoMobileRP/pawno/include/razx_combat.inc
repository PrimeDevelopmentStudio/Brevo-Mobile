// ======================================================================================
//  Brevo Mobile RP - combat feedback
//  Every hit is sent to the shooter's client: hit marker, damage number, headshot / kill
//  sound (client settings: Menu > Settings > Combat). Called from anticheat.inc
//  OnPlayerTakeDamage before its own checks.
// ======================================================================================
#if defined _razx_combat_included
    #endinput
#endif
#define _razx_combat_included

stock RC_OnHit(victim, issuer, Float:amount, bodypart)
{
    if(issuer == INVALID_PLAYER_ID || issuer == victim || !IsPlayerConnected(issuer) || amount <= 0.0) return 0;
    new Float:hp, Float:ar, killed = 0, out[48];
    GetPlayerHealth(victim, hp);
    GetPlayerArmour(victim, ar);
    if(ar <= 0.0 && hp - amount <= 0.0) killed = 1;
    format(out, sizeof(out), "~em~ui|hit|%d|%d|%d", floatround(amount), bodypart, killed);
    SendClientMessage(issuer, -1, out);
    SetTimerEx("RT_Tick", 120, false, "");   // live HP on the tag above the head
    return 1;
}
