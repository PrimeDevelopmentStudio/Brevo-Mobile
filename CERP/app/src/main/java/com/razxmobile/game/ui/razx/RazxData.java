package com.razxmobile.game.ui.razx;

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
 *   31006 statistics    S|... K|skill|value L|licence|0/1 D|day|minutes I|item|count|command
 */
public final class RazxData {

    private RazxData() { }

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
    public static int famBank;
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
                    switch (RazxUi.at(p, 0)) {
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
                    if ("H".equals(RazxUi.at(p, 0))) orgHead = p;
                    else if ("M".equals(RazxUi.at(p, 0))) orgMembers.add(p);
                }
                hasOrg = orgHead != null;
                return "org";
            }
            case 31002: {
                famOnline.clear(); famCars.clear(); famTop.clear();
                for (String l : lines) {
                    String[] p = l.split("\\|", -1);
                    switch (RazxUi.at(p, 0)) {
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
                    if ("B".equals(RazxUi.at(p, 0))) famBank = RazxUi.parse(RazxUi.at(p, 1), 0);
                    else if ("O".equals(RazxUi.at(p, 0))) famOffline.add(p);
                }
                return "family";
            }
            case 31004: {
                famAds.clear();
                for (String l : lines) {
                    String[] p = l.split("\\|", -1);
                    if ("A".equals(RazxUi.at(p, 0))) famAds.add(p);
                }
                return "family";
            }
            case 31005: {
                famLogs.clear();
                for (String l : lines) {
                    String[] p = l.split("\\|", -1);
                    if ("L".equals(RazxUi.at(p, 0))) famLogs.add(p);
                }
                return "family";
            }
            case 31007: {
                admins.clear();
                for (String l : lines) {
                    String[] p = l.split("\\|", -1);
                    if ("H".equals(RazxUi.at(p, 0))) adminHead = p;
                    else if ("A".equals(RazxUi.at(p, 0))) admins.add(p);
                }
                return "admins";
            }
            case 31008: {
                leadRanks.clear(); leadRights.clear(); leadVeh.clear();
                for (String l : lines) {
                    String[] p = l.split("\\|", -1);
                    switch (RazxUi.at(p, 0)) {
                        case "L": leadInfo = p; break;
                        case "R": leadRanks.add(p); break;
                        case "M":
                            myRights = RazxUi.parse(RazxUi.at(p, 1), 0);
                            whOpen = "1".equals(RazxUi.at(p, 2));
                            myRank = RazxUi.parse(RazxUi.at(p, 3), 0);
                            break;
                        case "P": leadRights.add(new int[]{RazxUi.parse(RazxUi.at(p, 1), 0), RazxUi.parse(RazxUi.at(p, 2), 0)}); break;
                        case "V": leadVeh.add(new int[]{RazxUi.parse(RazxUi.at(p, 1), 0), RazxUi.parse(RazxUi.at(p, 2), 1)}); break;
                    }
                }
                return "lead";
            }
            case 31009: {
                propMoney = null; propBiz = null; propHouse = null; propApt = null;
                aucLots.clear();
                for (String l : lines) {
                    String[] p = l.split("\\|", -1);
                    switch (RazxUi.at(p, 0)) {
                        case "X": propMoney = p; break;
                        case "B": propBiz = p; break;
                        case "H": propHouse = p; break;
                        case "A": propApt = p; break;
                        case "U": aucBank = RazxUi.parse(RazxUi.at(p, 1), 0); break;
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
        name = RazxUi.at(p, 1);
        id = RazxUi.parse(RazxUi.at(p, 2), -1);
        level = RazxUi.parse(RazxUi.at(p, 3), 0);
        exp = RazxUi.parse(RazxUi.at(p, 4), 0);
        expNeed = Math.max(1, RazxUi.parse(RazxUi.at(p, 5), 1));
        hours = RazxUi.parse(RazxUi.at(p, 6), 0);
        cash = RazxUi.parse(RazxUi.at(p, 7), 0);
        bank = RazxUi.parse(RazxUi.at(p, 8), 0);
        euro = RazxUi.parse(RazxUi.at(p, 9), 0);
        phone = RazxUi.parse(RazxUi.at(p, 10), 0);
        sex = RazxUi.parse(RazxUi.at(p, 11), 0);
        age = RazxUi.parse(RazxUi.at(p, 12), 0);
        job = RazxUi.at(p, 13).trim();
        org = RazxUi.at(p, 14).trim();
        rank = RazxUi.at(p, 15).trim();
        rankNo = RazxUi.parse(RazxUi.at(p, 16), 0);
        family = RazxUi.at(p, 17).trim();
        warns = RazxUi.parse(RazxUi.at(p, 18), 0);
        orgWarns = RazxUi.parse(RazxUi.at(p, 19), 0);
        kills = RazxUi.parse(RazxUi.at(p, 20), 0);
        house = RazxUi.parse(RazxUi.at(p, 21), -1);
        apartment = RazxUi.parse(RazxUi.at(p, 22), 0);
        vip = RazxUi.parse(RazxUi.at(p, 23), 0);
        leader = RazxUi.parse(RazxUi.at(p, 24), 0) > 0;
        adminLevel = RazxUi.parse(RazxUi.at(p, 25), 0);
        adminLogged = RazxUi.parse(RazxUi.at(p, 26), 0) > 0;
        orgType = RazxUi.at(p, 27).trim();   // State / Crime / Business
        if (org.isEmpty()) { hasOrg = false; orgHead = null; orgMembers.clear(); }
        if (family.isEmpty()) { hasFamily = false; famHead = null; }
    }
}
