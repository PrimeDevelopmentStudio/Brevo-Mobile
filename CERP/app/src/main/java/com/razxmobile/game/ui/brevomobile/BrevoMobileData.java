package com.razxmobile.game.ui.brevomobile;

import java.util.ArrayList;
import java.util.List;

/**
 * Data the gamemode sends for the main menu (dialog bridge, caption "EM").
 *   31001 organization  H|org|myRank|myRankNo|isManager|online|total
 *                       M|name|rankName|rank|level|warns|playerid(-1 offline)|lastSeen
 *   31002 family        F|name|type|creator|isLeader|online|members|rating|house|badge|created|nationality|bank|color|myName
 *                       M|name|playerid|level|1   V|vehicle|model|vehicleid   R|place|name|rating|members|isMine
 *   31003               B|bank   O|name|level|lastSeen
 *   31004               A|id|author|date|text
 *   31005               L|date|name|text
 *   31006 statistics    S|... K|skill|value L|licence|0/1 D|day|minutes I|category|item|count|command
 */
public final class BrevoMobileData {

    private BrevoMobileData() { }

    // ------------------------------------------------------------------ 31006
    public static boolean hasStats;
    public static String name = "", job = "", org = "", rank = "", family = "", orgType = "";
    public static int id = -1, level, exp, expNeed = 1, hours, cash, bank, euro, phone, sex, age;
    public static int rankNo, warns, orgWarns, kills, house = -1, apartment, vip;
    public static boolean leader;
    public static int adminLevel;
    public static boolean adminLogged;
    public static final List<String[]> skills = new ArrayList<>();
    public static final List<String[]> licences = new ArrayList<>();
    public static final List<String[]> days = new ArrayList<>();
    public static final List<String[]> items = new ArrayList<>();

    // ------------------------------------------------------------------ 31001
    public static boolean hasOrg;
    public static String[] orgHead;
    public static final List<String[]> orgMembers = new ArrayList<>();

    // ------------------------------------------------------------------ 31002..31005
    public static boolean hasFamily;
    public static String[] famHead;
    public static int famBank = -1;
    public static final List<String[]> famOnline = new ArrayList<>();
    public static final List<String[]> famOffline = new ArrayList<>();
    public static final List<String[]> famCars = new ArrayList<>();
    public static final List<String[]> famTop = new ArrayList<>();
    public static final List<String[]> famAds = new ArrayList<>();
    public static final List<String[]> famLogs = new ArrayList<>();

    // ------------------------------------------------------------------ 31007 admin team
    public static String[] adminHead;
    public static final List<String[]> admins = new ArrayList<>();

    // ------------------------------------------------------------------ 31008 leader
    public static String[] leadInfo;
    public static final List<String[]> leadRanks = new ArrayList<>();
    /** my faction rights (bits, see RIGHTS), -1 = not known yet; warehouse open */
    public static int myRights = -1, myRank = 0;
    public static boolean whOpen = true;
    public static final List<int[]> leadRights = new ArrayList<>();     // rank, mask
    public static final List<int[]> leadVeh = new ArrayList<>();        // model, min rank
    public static final String[] RIGHTS = {"Invite", "Kick", "Promote / demote", "Warn", "Warehouse", "Offline members", "Announcements", "Vehicles"};
    public static boolean can(int bit) { return myRights > 0 && (myRights & (1 << bit)) != 0; }

    // auction (on 31009)
    public static int aucBank = 0;
    public static final List<String[]> aucLots = new ArrayList<>();

    // ------------------------------------------------------------------ 31009 property (business / house / apartment)
    public static String[] propMoney, propBiz, propHouse, propApt;
    public static boolean hasProp;

    // ------------------------------------------------------------------ live (~em~ui)
    public static int online = -1, maxPlayers = 0;

    /** @return the menu tab this data belongs to, or null */
    public static String parse(int dialogId, String content) {
        String[] lines = content.replace("\r", "").split("\n");
        switch (dialogId) {
            case 31006: {
                skills.clear(); licences.clear(); days.clear(); items.clear();
                for (String l : lines) {
                    String[] p = l.split("\\|", -1);
                    switch (BrevoMobileUi.at(p, 0)) {
                        case "S": stats(p); break;
                        case "K": skills.add(p); break;
                        case "L": licences.add(p); break;
                        case "D": days.add(p); break;
                        case "I": items.add(p); break;
                    }
                }
                hasStats = true;
                return "stats";
            }
            case 31001: {
                orgMembers.clear();
                for (String l : lines) {
                    String[] p = l.split("\\|", -1);
                    if ("H".equals(BrevoMobileUi.at(p, 0))) orgHead = p;
                    else if ("M".equals(BrevoMobileUi.at(p, 0))) orgMembers.add(p);
                }
                hasOrg = orgHead != null;
                return "org";
            }
            case 31002: {
                famOnline.clear(); famOffline.clear(); famCars.clear(); famTop.clear(); famAds.clear(); famLogs.clear();
                famHead = null;
                famBank = -1;
                for (String l : lines) {
                    String[] p = l.split("\\|", -1);
                    switch (BrevoMobileUi.at(p, 0)) {
                        case "F": famHead = p; break;
                        case "M": famOnline.add(p); break;
                        case "V": famCars.add(p); break;
                        case "R": famTop.add(p); break;
                    }
                }
                hasFamily = famHead != null;
                return "family";
            }
            case 31003: {
                famOffline.clear();
                for (String l : lines) {
                    String[] p = l.split("\\|", -1);
                    if ("B".equals(BrevoMobileUi.at(p, 0))) famBank = BrevoMobileUi.parse(BrevoMobileUi.at(p, 1), 0);
                    else if ("O".equals(BrevoMobileUi.at(p, 0))) famOffline.add(p);
                }
                return "family";
            }
            case 31004: {
                famAds.clear();
                for (String l : lines) {
                    String[] p = l.split("\\|", -1);
                    if ("A".equals(BrevoMobileUi.at(p, 0))) famAds.add(p);
                }
                return "family";
            }
            case 31005: {
                famLogs.clear();
                for (String l : lines) {
                    String[] p = l.split("\\|", -1);
                    if ("L".equals(BrevoMobileUi.at(p, 0))) famLogs.add(p);
                }
                return "family";
            }
            case 31007: {
                admins.clear();
                for (String l : lines) {
                    String[] p = l.split("\\|", -1);
                    if ("H".equals(BrevoMobileUi.at(p, 0))) adminHead = p;
                    else if ("A".equals(BrevoMobileUi.at(p, 0))) admins.add(p);
                }
                return "admins";
            }
            case 31008: {
                leadRanks.clear(); leadRights.clear(); leadVeh.clear();
                for (String l : lines) {
                    String[] p = l.split("\\|", -1);
                    switch (BrevoMobileUi.at(p, 0)) {
                        case "L": leadInfo = p; break;
                        case "R": leadRanks.add(p); break;
                        case "M":
                            myRights = BrevoMobileUi.parse(BrevoMobileUi.at(p, 1), 0);
                            whOpen = "1".equals(BrevoMobileUi.at(p, 2));
                            myRank = BrevoMobileUi.parse(BrevoMobileUi.at(p, 3), 0);
                            break;
                        case "P": leadRights.add(new int[]{BrevoMobileUi.parse(BrevoMobileUi.at(p, 1), 0), BrevoMobileUi.parse(BrevoMobileUi.at(p, 2), 0)}); break;
                        case "V": leadVeh.add(new int[]{BrevoMobileUi.parse(BrevoMobileUi.at(p, 1), 0), BrevoMobileUi.parse(BrevoMobileUi.at(p, 2), 1)}); break;
                    }
                }
                return "lead";
            }
            case 31009: {
                propMoney = null; propBiz = null; propHouse = null; propApt = null;
                aucLots.clear();
                for (String l : lines) {
                    String[] p = l.split("\\|", -1);
                    switch (BrevoMobileUi.at(p, 0)) {
                        case "X": propMoney = p; break;
                        case "B": propBiz = p; break;
                        case "H": propHouse = p; break;
                        case "A": propApt = p; break;
                        case "U": aucBank = BrevoMobileUi.parse(BrevoMobileUi.at(p, 1), 0); break;
                        case "L": aucLots.add(p); break;
                    }
                }
                hasProp = true;
                return "prop";
            }
            case 31000:
                return "profile";
        }
        return null;
    }

    private static void stats(String[] p) {
        name = BrevoMobileUi.at(p, 1);
        id = BrevoMobileUi.parse(BrevoMobileUi.at(p, 2), -1);
        level = BrevoMobileUi.parse(BrevoMobileUi.at(p, 3), 0);
        exp = BrevoMobileUi.parse(BrevoMobileUi.at(p, 4), 0);
        expNeed = Math.max(1, BrevoMobileUi.parse(BrevoMobileUi.at(p, 5), 1));
        hours = BrevoMobileUi.parse(BrevoMobileUi.at(p, 6), 0);
        cash = BrevoMobileUi.parse(BrevoMobileUi.at(p, 7), 0);
        bank = BrevoMobileUi.parse(BrevoMobileUi.at(p, 8), 0);
        euro = BrevoMobileUi.parse(BrevoMobileUi.at(p, 9), 0);
        phone = BrevoMobileUi.parse(BrevoMobileUi.at(p, 10), 0);
        sex = BrevoMobileUi.parse(BrevoMobileUi.at(p, 11), 0);
        age = BrevoMobileUi.parse(BrevoMobileUi.at(p, 12), 0);
        job = BrevoMobileUi.at(p, 13).trim();
        org = BrevoMobileUi.at(p, 14).trim();
        rank = BrevoMobileUi.at(p, 15).trim();
        rankNo = BrevoMobileUi.parse(BrevoMobileUi.at(p, 16), 0);
        family = BrevoMobileUi.at(p, 17).trim();
        warns = BrevoMobileUi.parse(BrevoMobileUi.at(p, 18), 0);
        orgWarns = BrevoMobileUi.parse(BrevoMobileUi.at(p, 19), 0);
        kills = BrevoMobileUi.parse(BrevoMobileUi.at(p, 20), 0);
        house = BrevoMobileUi.parse(BrevoMobileUi.at(p, 21), -1);
        apartment = BrevoMobileUi.parse(BrevoMobileUi.at(p, 22), 0);
        vip = BrevoMobileUi.parse(BrevoMobileUi.at(p, 23), 0);
        leader = BrevoMobileUi.parse(BrevoMobileUi.at(p, 24), 0) > 0;
        adminLevel = BrevoMobileUi.parse(BrevoMobileUi.at(p, 25), 0);
        adminLogged = BrevoMobileUi.parse(BrevoMobileUi.at(p, 26), 0) > 0;
        orgType = BrevoMobileUi.at(p, 27).trim();   // State / Crime / Business
        if (org.isEmpty()) { hasOrg = false; orgHead = null; orgMembers.clear(); }
        if (family.isEmpty()) { hasFamily = false; famHead = null; }
    }
}
