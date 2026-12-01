package com.razxmobile.game.ui.brevomobile;

/**
 * Admin Team app data (phone). Levels and commands were taken from the gamemode (brp.pwn):
 * the level is the first admin check in each command. Level 99 = needs full access (/fulldostup).
 */
public final class BrevoMobileAdminData {

    private BrevoMobileAdminData() { }

    public static final String[] LEVELS = {
            "Junior Moderator",
            "Moderator",
            "Senior Moderator",
            "Administrator",
            "Senior Administrator",
            "Admin Curator",
            "Deputy Chief Administrator",
            "Chief Administrator",
            "Project Team",
            "Project Head",
            "Founder Assistant",
            "Deputy Founder",
            "Project Owner"
    };

    public static String levelName(int level) {
        if (level >= 1 && level <= LEVELS.length) return LEVELS[level - 1];
        return level > LEVELS.length ? "Owner" : "Player";
    }

    /** {level, commands} - level 99 = full access only. */
    public static final String[][] COMMANDS = {
            {"1", "/admin /admins /agm /ahelp /aprf /askin /asl /astats /avig /az /ccomment /complaints /creview /cview /jaillist /mutelist /pm /reports /teleport /vmute /wantedlist"},
            {"2", "/clear /freeze /getstats /gorub /knocklist /mute /ptp /rmute /spawn /unfreeze /unmute"},
            {"3", "/resetkey /slap"},
            {"4", "/iwep /jail /kickpb /mpwin /unjail /veh"},
            {"5", "/amembers /banlist /eventstart /eventstop /getban /gm /hp /sethp /warnmans"},
            {"6", "/mp /unwarn /warn"},
            {"7", "/add_acs /fuelcars /getoffstats /offban /offwarn /skin"},
            {"8", "/edit /getschet /givegun /jetpack /offjail /offmute /ooc /sban /skick /spveh"},
            {"9", "/agl /getbanip /getpick /kick /spawncars /toggotome /unban /wanted"},
            {"10", "/aad /apanel /chat /chatsms /clearchat /fixveh /setskin /sldinfo /voice"},
            {"11", "/ahelpers /aleaders /givemedcard /hcheck /resetevro /setbizmafia /setbizprod /setklass"},
            {"12", "/agiverank /amask /apass /atune /dvall /fulldostup /getip /givebilet /goto /offamask /setmats /startbs /startrace /veha"},
            {"13", "/acmds /agivevip /agun /amsg /as /asellbiz /asellhouse /asetpos /atp /aunvig /ban /banip /cmdfd /election /givedonate /giverub /iban /noooc /offleader /prefix /reklama /setadmin /setbizcena /setcena /setcmd /setleader /setposcar /templeader /testleader /unbanip /unbanrconip /uval /addbiz /addseatdown /addzone /atext /createhouse /createpodezd /int /makeyt /mpfd /offsc /setkvartposcar /setstat /tpcor /unbanby /world"}
    };

    public static final String[][] RULES = {
            {"1. Be fair", "Punish only with proof (you saw it, a video or a screenshot). The same rule for friends and for everyone else."},
            {"2. Talk first", "Before jail, kick or ban, tell the player which rule he broke. Use polite words, no insults."},
            {"3. No abuse", "Admin commands are for the server, not for you: no free cars, money, guns or teleports for yourself or friends."},
            {"4. Reports first", "When you are on duty, open reports (/reports) and answer them. Do not leave a report waiting more than 15 minutes."},
            {"5. Stay neutral", "Do not take part in roleplay fights while on duty. If you are involved, ask another admin to decide."},
            {"6. Secrets", "Never share admin passwords, player IPs or what admins talk about in the admin chat."},
            {"7. Punishments", "DM / DB: jail 30-60 min. Cheats: ban. Insults: mute 30 min. Repeat: double time. Bigger cases: ask a higher admin."},
            {"8. Responsibility", "Breaking these rules: reprimand (/avig). 3 reprimands = admin rights removed."},
    };
}
