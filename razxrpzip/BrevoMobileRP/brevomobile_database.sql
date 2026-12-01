-- Brevo Mobile RP - database for brp.pwn (rebuilt from the queries in the gamemode)
-- Import in phpMyAdmin: database -> Import -> this file -> Go.
SET NAMES utf8;
SET SESSION sql_mode = 'NO_ENGINE_SUBSTITUTION';

CREATE TABLE IF NOT EXISTS `accounts` (
  `family` INT NOT NULL DEFAULT '0',
  `pID` INT NOT NULL AUTO_INCREMENT,
  `pRubNAX` INT NOT NULL DEFAULT '0',
  `pMember` INT NOT NULL DEFAULT '0',
  `pRank` INT NOT NULL DEFAULT '0',
  `pJob` INT NOT NULL DEFAULT '0',
  `pModel` INT NOT NULL DEFAULT '0',
  `odet` INT NOT NULL DEFAULT '0',
  `vigs` INT NOT NULL DEFAULT '0',
  `pLeader` INT NOT NULL DEFAULT '0',
  `apartment` INT NOT NULL DEFAULT '0',
  `settings` VARCHAR(255) NOT NULL DEFAULT '',
  `prize_every` INT NOT NULL DEFAULT '0',
  `pAdmin` INT NOT NULL DEFAULT '0',
  `pCash` INT NOT NULL DEFAULT '0',
  `pHelper` INT NOT NULL DEFAULT '0',
  `acessories` VARCHAR(255) NOT NULL DEFAULT '',
  `CMDaccess` VARCHAR(255) NOT NULL DEFAULT '',
  `pPrefix` VARCHAR(255) NOT NULL DEFAULT '',
  `Name` VARCHAR(255) NOT NULL DEFAULT '',
  `pRemCar` INT NOT NULL DEFAULT '0',
  `pGTX750` INT NOT NULL DEFAULT '0',
  `pGTX1050` INT NOT NULL DEFAULT '0',
  `pGTX1080` INT NOT NULL DEFAULT '0',
  `pInv` INT NOT NULL DEFAULT '0',
  `pBlNick` INT NOT NULL DEFAULT '0',
  `pDostup` INT NOT NULL DEFAULT '0',
  `pPhousekey` INT NOT NULL DEFAULT '0',
  `pGetonDate` VARCHAR(255) NOT NULL DEFAULT '',
  `pOnline` INT NOT NULL DEFAULT '0',
  `pGetonIP` VARCHAR(255) NOT NULL DEFAULT '',
  `pHospital` INT NOT NULL DEFAULT '0',
  `Evro` INT NOT NULL DEFAULT '0',
  `pHomez` INT NOT NULL DEFAULT '0',
  `medcard` INT NOT NULL DEFAULT '0',
  `pOffBH` INT NOT NULL DEFAULT '0',
  `pPnumber` INT NOT NULL DEFAULT '0',
  `pAccent` VARCHAR(255) NOT NULL DEFAULT '',
  `pJailTime` INT NOT NULL DEFAULT '0',
  `pMobile` INT NOT NULL DEFAULT '0',
  `voenbill` INT NOT NULL DEFAULT '0',
  `dalbaeb` INT NOT NULL DEFAULT '0',
  `car_slot` INT NOT NULL DEFAULT '0',
  `boombox` INT NOT NULL DEFAULT '0',
  `sabuf_packet` INT NOT NULL DEFAULT '0',
  `nismo_packet` INT NOT NULL DEFAULT '0',
  `pClist` INT NOT NULL DEFAULT '0',
  `pChar` INT NOT NULL DEFAULT '0',
  `checkip` INT NOT NULL DEFAULT '0',
  `keyip` VARCHAR(255) NOT NULL DEFAULT '',
  `online` INT NOT NULL DEFAULT '0',
  `year_point` INT NOT NULL DEFAULT '0',
  `year_quest` INT NOT NULL DEFAULT '0',
  `pPremiumHours` INT NOT NULL DEFAULT '0',
  `pPremiumCar` INT NOT NULL DEFAULT '0',
  `prize_day` INT NOT NULL DEFAULT '0',
  `pOnlineYes` INT NOT NULL DEFAULT '0',
  `day_online` INT NOT NULL DEFAULT '0',
  `pAfkYes` INT NOT NULL DEFAULT '0',
  `pDayAfk` INT NOT NULL DEFAULT '0',
  `pBank` INT NOT NULL DEFAULT '0',
  `get_adm_hour` INT NOT NULL DEFAULT '0',
  `total_hour` INT NOT NULL DEFAULT '0',
  `quest_1` INT NOT NULL DEFAULT '0',
  `pUsePromo` INT NOT NULL DEFAULT '0',
  `pIzol` INT NOT NULL DEFAULT '0',
  `pLevel` INT NOT NULL DEFAULT '0',
  `pFuelcar` FLOAT NOT NULL DEFAULT '0',
  `pHeadValue` INT NOT NULL DEFAULT '0',
  `pContract` INT NOT NULL DEFAULT '0',
  `pDonatemoney2` INT NOT NULL DEFAULT '0',
  `pDonateRank` INT NOT NULL DEFAULT '0',
  `pExp` INT NOT NULL DEFAULT '0',
  `pKills` INT NOT NULL DEFAULT '0',
  `pJailed` INT NOT NULL DEFAULT '0',
  `pMats` INT NOT NULL DEFAULT '0',
  `pHeal` INT NOT NULL DEFAULT '0',
  `pVodPrava` INT NOT NULL DEFAULT '0',
  `pFlyLic` INT NOT NULL DEFAULT '0',
  `pBoatLic` INT NOT NULL DEFAULT '0',
  `pFishLic` INT NOT NULL DEFAULT '0',
  `pGunLic` INT NOT NULL DEFAULT '0',
  `pSDPistol` INT NOT NULL DEFAULT '0',
  `pDesertEagle` INT NOT NULL DEFAULT '0',
  `pShotGun` INT NOT NULL DEFAULT '0',
  `pMP5` INT NOT NULL DEFAULT '0',
  `pAK47` INT NOT NULL DEFAULT '0',
  `pM4` INT NOT NULL DEFAULT '0',
  `pPayDayHad` INT NOT NULL DEFAULT '0',
  `pWarns` INT NOT NULL DEFAULT '0',
  `punWarns` INT NOT NULL DEFAULT '0',
  `punWarnstime` INT NOT NULL DEFAULT '0',
  `pFuel` INT NOT NULL DEFAULT '0',
  `pRobTime` INT NOT NULL DEFAULT '0',
  `pReportTime` INT NOT NULL DEFAULT '0',
  `pVerevka` INT NOT NULL DEFAULT '0',
  `pOtmbI4ka` INT NOT NULL DEFAULT '0',
  `pAutoTime` INT NOT NULL DEFAULT '0',
  `pAutoSkill` INT NOT NULL DEFAULT '0',
  `pMarried` INT NOT NULL DEFAULT '0',
  `pMuteTime` INT NOT NULL DEFAULT '0',
  `pBoxSkill` INT NOT NULL DEFAULT '0',
  `pKongfuSkill` INT NOT NULL DEFAULT '0',
  `pKickboxSkill` INT NOT NULL DEFAULT '0',
  `pFightSkill` INT NOT NULL DEFAULT '0',
  `pFightSkil` INT NOT NULL DEFAULT '0',
  `pFightTime` INT NOT NULL DEFAULT '0',
  `pZakonp` INT NOT NULL DEFAULT '0',
  `pNarcoLomka` INT NOT NULL DEFAULT '0',
  `pProz` INT NOT NULL DEFAULT '0',
  `pMestoJail` INT NOT NULL DEFAULT '0',
  `pWanted` INT NOT NULL DEFAULT '0',
  `pHousecash` INT NOT NULL DEFAULT '0',
  `Texts` VARCHAR(255) NOT NULL DEFAULT '',
  `SkinHome1` INT NOT NULL DEFAULT '0',
  `SkinHome2` INT NOT NULL DEFAULT '0',
  `SkinHome3` INT NOT NULL DEFAULT '0',
  `satiety` INT NOT NULL DEFAULT '0',
  `pHotvet` INT NOT NULL DEFAULT '0',
  `pcWarn` INT NOT NULL DEFAULT '0',
  `pcBan` INT NOT NULL DEFAULT '0',
  `pRepAdm` INT NOT NULL DEFAULT '0',
  `pKickAdm` INT NOT NULL DEFAULT '0',
  `pWarnAdm` INT NOT NULL DEFAULT '0',
  `pBanAdm` INT NOT NULL DEFAULT '0',
  `pMuteAdm` INT NOT NULL DEFAULT '0',
  `pJailAdm` INT NOT NULL DEFAULT '0',
  `pUsedJail` INT NOT NULL DEFAULT '0',
  `pZakazov` INT NOT NULL DEFAULT '0',
  `drugs` VARCHAR(255) NOT NULL DEFAULT '',
  `Weapons` VARCHAR(255) NOT NULL DEFAULT '',
  `Ammos` VARCHAR(255) NOT NULL DEFAULT '',
  `every_enter` INT NOT NULL DEFAULT '0',
  `quest_5` INT NOT NULL DEFAULT '0',
  `last_ip` VARCHAR(255) NOT NULL DEFAULT '',
  `pMuted` INT NOT NULL DEFAULT '0',
  `get_adm_status` INT NOT NULL DEFAULT '0',
  `accounts` INT NOT NULL DEFAULT '0',
  `pYTADM` INT NOT NULL DEFAULT '0',
  `AccessCMD` VARCHAR(255) NOT NULL DEFAULT '',
  `youtube` INT NOT NULL DEFAULT '0',
  `pOffCountry` INT NOT NULL DEFAULT '0',
  `pNewDonateNAX` INT NOT NULL DEFAULT '0',
  `password` VARCHAR(255) NOT NULL DEFAULT '',
  `salt` VARCHAR(255) NOT NULL DEFAULT '',
  `pSex` INT NOT NULL DEFAULT '0',
  `pDataReg` VARCHAR(255) NOT NULL DEFAULT '',
  `pIpReg` VARCHAR(255) NOT NULL DEFAULT '',
  `pEmail` VARCHAR(255) NOT NULL DEFAULT '',
  `age` INT NOT NULL DEFAULT '0',
  `national` INT NOT NULL DEFAULT '0',
  `open_cont` INT NOT NULL DEFAULT '0',
  `quest_3` INT NOT NULL DEFAULT '0',
  `number` INT NOT NULL DEFAULT '0',
  `act` INT NOT NULL DEFAULT '0',
  `summa` INT NOT NULL DEFAULT '0',
  `trasfer_number` INT NOT NULL DEFAULT '0',
  `nick` VARCHAR(255) NOT NULL DEFAULT '',
  `date` VARCHAR(255) NOT NULL DEFAULT '',
  `ip` VARCHAR(255) NOT NULL DEFAULT '',
  `status` INT NOT NULL DEFAULT '0',
  `old_nick` VARCHAR(255) NOT NULL DEFAULT '',
  `new_nick` VARCHAR(255) NOT NULL DEFAULT '',
  PRIMARY KEY (`pID`),
  UNIQUE KEY `Name` (`Name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8;

CREATE TABLE IF NOT EXISTS `admin` (
  `name` VARCHAR(255) NOT NULL DEFAULT ''
) ENGINE=InnoDB DEFAULT CHARSET=utf8;

CREATE TABLE IF NOT EXISTS `apartment` (
  `a_improve` VARCHAR(255) NOT NULL DEFAULT '',
  `a_id` INT NOT NULL,
  `a_safe_code` INT NOT NULL DEFAULT '0',
  `a_owner` INT NOT NULL DEFAULT '0',
  `a_ownername` VARCHAR(255) NOT NULL DEFAULT '',
  `apartment` INT NOT NULL DEFAULT '0',
  `a_closed` INT NOT NULL DEFAULT '0',
  `a_pos_x` FLOAT NOT NULL DEFAULT '0',
  `a_pos_y` FLOAT NOT NULL DEFAULT '0',
  `a_pos_z` FLOAT NOT NULL DEFAULT '0',
  `a_pos_c` FLOAT NOT NULL DEFAULT '0',
  `a_floor` INT NOT NULL DEFAULT '0',
  `a_type` INT NOT NULL DEFAULT '0',
  `a_vw` INT NOT NULL DEFAULT '0',
  `a_price` INT NOT NULL DEFAULT '0',
  `a_podezd` INT NOT NULL DEFAULT '0',
  `a_radio_status` INT NOT NULL DEFAULT '0',
  `a_radio_url` VARCHAR(255) NOT NULL DEFAULT '',
  `a_prods` INT NOT NULL DEFAULT '0',
  `a_safe_data` VARCHAR(255) NOT NULL DEFAULT '',
  `a_seed` INT NOT NULL DEFAULT '0',
  `a_seed_result` INT NOT NULL DEFAULT '0',
  `a_heal` INT NOT NULL DEFAULT '0',
  `a_sell_status` INT NOT NULL DEFAULT '0',
  PRIMARY KEY (`a_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8;

CREATE TABLE IF NOT EXISTS `baniplog` (
  `ip` VARCHAR(255) NOT NULL DEFAULT '',
  `admin` VARCHAR(255) NOT NULL DEFAULT '',
  `date` INT NOT NULL DEFAULT '0',
  `unbandate` INT NOT NULL DEFAULT '0',
  `reason` VARCHAR(255) NOT NULL DEFAULT ''
) ENGINE=InnoDB DEFAULT CHARSET=utf8;

CREATE TABLE IF NOT EXISTS `bank` (
  `account` INT NOT NULL DEFAULT '0',
  `name` VARCHAR(255) NOT NULL DEFAULT '',
  `number` INT NOT NULL DEFAULT '0',
  `owner` VARCHAR(255) NOT NULL DEFAULT '',
  `balance` INT NOT NULL DEFAULT '0',
  `password` INT NOT NULL DEFAULT '0',
  `id` INT NOT NULL AUTO_INCREMENT,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8;

CREATE TABLE IF NOT EXISTS `banlog` (
  `name` VARCHAR(255) NOT NULL DEFAULT '',
  `admin` VARCHAR(255) NOT NULL DEFAULT '',
  `banlog` INT NOT NULL DEFAULT '0',
  `date` INT NOT NULL DEFAULT '0',
  `unbandate` INT NOT NULL DEFAULT '0',
  `reason` VARCHAR(255) NOT NULL DEFAULT ''
) ENGINE=InnoDB DEFAULT CHARSET=utf8;

CREATE TABLE IF NOT EXISTS `bizz` (
  `bID` INT NOT NULL AUTO_INCREMENT,
  `bOwner` VARCHAR(255) NOT NULL DEFAULT '',
  `bType` INT NOT NULL DEFAULT '0',
  `bPrice` INT NOT NULL DEFAULT '0',
  `bBuyPrice` INT NOT NULL DEFAULT '0',
  `bMoney` INT NOT NULL DEFAULT '0',
  `bLevel` INT NOT NULL DEFAULT '0',
  `bEntrx` FLOAT NOT NULL DEFAULT '0',
  `bEntry` FLOAT NOT NULL DEFAULT '0',
  `bEntrz` FLOAT NOT NULL DEFAULT '0',
  `bExitx` FLOAT NOT NULL DEFAULT '0',
  `bExity` FLOAT NOT NULL DEFAULT '0',
  `bExitz` FLOAT NOT NULL DEFAULT '0',
  `bMenux` FLOAT NOT NULL DEFAULT '0',
  `bMenuy` FLOAT NOT NULL DEFAULT '0',
  `bMenuz` FLOAT NOT NULL DEFAULT '0',
  `bInt` INT NOT NULL DEFAULT '0',
  `bVirtual` INT NOT NULL DEFAULT '0',
  `bMIcon` INT NOT NULL DEFAULT '0',
  `bName` VARCHAR(255) NOT NULL DEFAULT '',
  `bEnter` INT NOT NULL DEFAULT '0',
  `bLock` INT NOT NULL DEFAULT '0',
  `bProduct` INT NOT NULL DEFAULT '0',
  `bTill` INT NOT NULL DEFAULT '0',
  `bLockTime` INT NOT NULL DEFAULT '0',
  `bMafia` INT NOT NULL DEFAULT '0',
  PRIMARY KEY (`bID`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8;

CREATE TABLE IF NOT EXISTS `bugs` (
  `Name` VARCHAR(255) NOT NULL DEFAULT '',
  `Description` VARCHAR(255) NOT NULL DEFAULT ''
) ENGINE=InnoDB DEFAULT CHARSET=utf8;

CREATE TABLE IF NOT EXISTS `captchalog` (
  `account` INT NOT NULL DEFAULT '0',
  `captchalog` INT NOT NULL DEFAULT '0',
  `ip` VARCHAR(255) NOT NULL DEFAULT '',
  `date` VARCHAR(255) NOT NULL DEFAULT '',
  `status` INT NOT NULL DEFAULT '0',
  `number` INT NOT NULL DEFAULT '0',
  `act` INT NOT NULL DEFAULT '0',
  `summa` INT NOT NULL DEFAULT '0',
  `trasfer_number` INT NOT NULL DEFAULT '0',
  `nick` VARCHAR(255) NOT NULL DEFAULT '',
  `Name` VARCHAR(255) NOT NULL DEFAULT '',
  `pGetonDate` VARCHAR(255) NOT NULL DEFAULT '',
  `pOnline` INT NOT NULL DEFAULT '0',
  `pHelper` INT NOT NULL DEFAULT '0',
  `pHotvet` INT NOT NULL DEFAULT '0',
  `old_nick` VARCHAR(255) NOT NULL DEFAULT '',
  `new_nick` VARCHAR(255) NOT NULL DEFAULT ''
) ENGINE=InnoDB DEFAULT CHARSET=utf8;

CREATE TABLE IF NOT EXISTS `config` (
  `distrub` INT NOT NULL DEFAULT '0',
  `donpower` INT NOT NULL DEFAULT '0',
  `distribution` INT NOT NULL DEFAULT '0'
) ENGINE=InnoDB DEFAULT CHARSET=utf8;

CREATE TABLE IF NOT EXISTS `dropped_items` (
  `storage_type` INT NOT NULL DEFAULT '0',
  `id` INT NOT NULL AUTO_INCREMENT,
  `item_id` INT NOT NULL DEFAULT '0',
  `item_quantity` INT NOT NULL DEFAULT '0',
  `drop_time` INT NOT NULL DEFAULT '0',
  `dropped_by` INT NOT NULL DEFAULT '0',
  `obj` INT NOT NULL DEFAULT '0',
  `pos_x` FLOAT NOT NULL DEFAULT '0',
  `pos_y` FLOAT NOT NULL DEFAULT '0',
  `pos_z` FLOAT NOT NULL DEFAULT '0',
  `pos_rx` FLOAT NOT NULL DEFAULT '0',
  `pos_ry` FLOAT NOT NULL DEFAULT '0',
  `pos_rz` FLOAT NOT NULL DEFAULT '0',
  `pos_a` FLOAT NOT NULL DEFAULT '0',
  `vw` INT NOT NULL DEFAULT '0',
  `int` INT NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8;

CREATE TABLE IF NOT EXISTS `family_system` (
  `fam_name` VARCHAR(255) NOT NULL DEFAULT '',
  `fam_creator` VARCHAR(255) NOT NULL DEFAULT '',
  `fam_members_amount` INT NOT NULL DEFAULT '0',
  `fam_data` VARCHAR(255) NOT NULL DEFAULT '',
  `fam_house` INT NOT NULL DEFAULT '0',
  `fam_id` INT NOT NULL AUTO_INCREMENT,
  `fam_galka` INT NOT NULL DEFAULT '0',
  `fam_type` INT NOT NULL DEFAULT '0',
  `fam_chat_color` INT NOT NULL DEFAULT '0',
  `fam_nationality` INT NOT NULL DEFAULT '0',
  `fam_rating` INT NOT NULL DEFAULT '0',
  `family_system` INT NOT NULL DEFAULT '0',
  PRIMARY KEY (`fam_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8;

CREATE TABLE IF NOT EXISTS `familys_vehicles` (
  `sv_pos_x` FLOAT NOT NULL DEFAULT '0',
  `sv_pos_y` FLOAT NOT NULL DEFAULT '0',
  `sv_pos_z` FLOAT NOT NULL DEFAULT '0',
  `sv_pos_a` FLOAT NOT NULL DEFAULT '0',
  `v_vw` INT NOT NULL DEFAULT '0',
  `v_int` INT NOT NULL DEFAULT '0',
  `sv_id` INT NOT NULL DEFAULT '0',
  `sv_model` INT NOT NULL DEFAULT '0',
  `sv_owner` INT NOT NULL DEFAULT '0',
  `familys_vehicles` INT NOT NULL DEFAULT '0'
) ENGINE=InnoDB DEFAULT CHARSET=utf8;

CREATE TABLE IF NOT EXISTS `fraction_ranks` (
  `fracid` INT NOT NULL,
  `rang_0` VARCHAR(255) NOT NULL DEFAULT '',
  `rang_1` VARCHAR(255) NOT NULL DEFAULT '',
  `rang_2` VARCHAR(255) NOT NULL DEFAULT '',
  `rang_3` VARCHAR(255) NOT NULL DEFAULT '',
  `rang_4` VARCHAR(255) NOT NULL DEFAULT '',
  `rang_5` VARCHAR(255) NOT NULL DEFAULT '',
  `rang_6` VARCHAR(255) NOT NULL DEFAULT '',
  `rang_7` VARCHAR(255) NOT NULL DEFAULT '',
  `rang_8` VARCHAR(255) NOT NULL DEFAULT '',
  `rang_9` VARCHAR(255) NOT NULL DEFAULT '',
  `rang_10` VARCHAR(255) NOT NULL DEFAULT '',
  `rang_11` VARCHAR(255) NOT NULL DEFAULT '',
  `rang_12` VARCHAR(255) NOT NULL DEFAULT '',
  `rang_13` VARCHAR(255) NOT NULL DEFAULT '',
  `rang_14` VARCHAR(255) NOT NULL DEFAULT '',
  `settings` VARCHAR(255) NOT NULL DEFAULT '',
  PRIMARY KEY (`fracid`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8;

CREATE TABLE IF NOT EXISTS `full_dostup` (
  `name` VARCHAR(255) NOT NULL DEFAULT ''
) ENGINE=InnoDB DEFAULT CHARSET=utf8;

CREATE TABLE IF NOT EXISTS `gangzone` (
  `ginfo1` FLOAT NOT NULL DEFAULT '0',
  `ginfo2` FLOAT NOT NULL DEFAULT '0',
  `ginfo3` FLOAT NOT NULL DEFAULT '0',
  `ginfo4` FLOAT NOT NULL DEFAULT '0',
  `fraction` INT NOT NULL DEFAULT '0',
  `id` INT NOT NULL AUTO_INCREMENT,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8;

CREATE TABLE IF NOT EXISTS `greenzone` (
  `id` INT NOT NULL AUTO_INCREMENT,
  `grx` FLOAT NOT NULL DEFAULT '0',
  `gry` FLOAT NOT NULL DEFAULT '0',
  `grz` FLOAT NOT NULL DEFAULT '0',
  `grd` FLOAT NOT NULL DEFAULT '0',
  `grname` VARCHAR(255) NOT NULL DEFAULT '',
  `grvirt` INT NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8;

CREATE TABLE IF NOT EXISTS `grp_log` (
  `admin_name` VARCHAR(255) NOT NULL DEFAULT '',
  `type` VARCHAR(255) NOT NULL DEFAULT '',
  `name` VARCHAR(255) NOT NULL DEFAULT '',
  `date` INT NOT NULL DEFAULT '0'
) ENGINE=InnoDB DEFAULT CHARSET=utf8;

CREATE TABLE IF NOT EXISTS `gzlogo` (
  `owner_1` INT NOT NULL DEFAULT '0',
  `owner_2` INT NOT NULL DEFAULT '0',
  `id` INT NOT NULL AUTO_INCREMENT,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8;

CREATE TABLE IF NOT EXISTS `hostnames` (
  `one_name` VARCHAR(255) NOT NULL DEFAULT '',
  `two_name` VARCHAR(255) NOT NULL DEFAULT '',
  `three_name` VARCHAR(255) NOT NULL DEFAULT '',
  `one_enbl` INT NOT NULL DEFAULT '0',
  `two_enbl` INT NOT NULL DEFAULT '0',
  `three_enbl` INT NOT NULL DEFAULT '0'
) ENGINE=InnoDB DEFAULT CHARSET=utf8;

CREATE TABLE IF NOT EXISTS `house` (
  `hID` INT NOT NULL AUTO_INCREMENT,
  `hOwner` VARCHAR(255) NOT NULL DEFAULT '',
  `hValue` INT NOT NULL DEFAULT '0',
  `hHel` INT NOT NULL DEFAULT '0',
  `hInt` INT NOT NULL DEFAULT '0',
  `hLock` INT NOT NULL DEFAULT '0',
  `hOwned` INT NOT NULL DEFAULT '0',
  `hTakings` INT NOT NULL DEFAULT '0',
  `hKlass` INT NOT NULL DEFAULT '0',
  `hNark` INT NOT NULL DEFAULT '0',
  `hMoney` INT NOT NULL DEFAULT '0',
  `hMatel` INT NOT NULL DEFAULT '0',
  `hduggl` INT NOT NULL DEFAULT '0',
  `hak47` INT NOT NULL DEFAULT '0',
  `hshotgun` INT NOT NULL DEFAULT '0',
  `hm4` INT NOT NULL DEFAULT '0',
  `hsdpist` INT NOT NULL DEFAULT '0',
  `hrifle` INT NOT NULL DEFAULT '0',
  `hsmg` INT NOT NULL DEFAULT '0',
  `hEntrancex` FLOAT NOT NULL DEFAULT '0',
  `hEntrancey` FLOAT NOT NULL DEFAULT '0',
  `hEntrancez` FLOAT NOT NULL DEFAULT '0',
  `hExitx` FLOAT NOT NULL DEFAULT '0',
  `hExity` FLOAT NOT NULL DEFAULT '0',
  `hExitz` FLOAT NOT NULL DEFAULT '0',
  `hCarx` FLOAT NOT NULL DEFAULT '0',
  `hCary` FLOAT NOT NULL DEFAULT '0',
  `hCarz` FLOAT NOT NULL DEFAULT '0',
  `hCarc` FLOAT NOT NULL DEFAULT '0',
  `hSpare29` INT NOT NULL DEFAULT '0',
  `hSpare30` INT NOT NULL DEFAULT '0',
  `hdrugs` VARCHAR(255) NOT NULL DEFAULT '',
  PRIMARY KEY (`hID`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8;

CREATE TABLE IF NOT EXISTS `launcher_characters` (
  `name` VARCHAR(255) NOT NULL DEFAULT '',
  `game_pid` INT NOT NULL DEFAULT '0',
  `id` INT NOT NULL AUTO_INCREMENT,
  `last_played` DATETIME NULL DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8;

CREATE TABLE IF NOT EXISTS `launcher_complaint_files` (
  `id` INT NOT NULL AUTO_INCREMENT,
  `from_name` VARCHAR(255) NOT NULL DEFAULT '',
  `against_name` VARCHAR(255) NOT NULL DEFAULT '',
  `description` VARCHAR(255) NOT NULL DEFAULT '',
  `rules` VARCHAR(255) NOT NULL DEFAULT '',
  `admin_comment` VARCHAR(255) NOT NULL DEFAULT '',
  `status` INT NOT NULL DEFAULT '0',
  `files` INT NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8;

CREATE TABLE IF NOT EXISTS `launcher_complaints` (
  `id` INT NOT NULL AUTO_INCREMENT,
  `from_name` VARCHAR(255) NOT NULL DEFAULT '',
  `against_name` VARCHAR(255) NOT NULL DEFAULT '',
  `rules` INT NOT NULL DEFAULT '0',
  `status` INT NOT NULL DEFAULT '0',
  `admin_name` VARCHAR(255) NOT NULL DEFAULT '',
  `admin_comment` VARCHAR(255) NOT NULL DEFAULT '',
  `updated_at` DATETIME NULL DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8;

CREATE TABLE IF NOT EXISTS `launcher_tickets` (
  `status` INT NOT NULL DEFAULT '0',
  `used_at` INT NOT NULL DEFAULT '0',
  `used_ip` VARCHAR(255) NOT NULL DEFAULT '',
  `name` VARCHAR(255) NOT NULL DEFAULT '',
  `uip` VARCHAR(255) NOT NULL DEFAULT '',
  `email` VARCHAR(255) NOT NULL DEFAULT '',
  `id` INT NOT NULL AUTO_INCREMENT,
  `gp` INT NOT NULL DEFAULT '0',
  `sex` INT NOT NULL DEFAULT '0',
  `skin` INT NOT NULL DEFAULT '0',
  `age` INT NOT NULL DEFAULT '0',
  `nat` INT NOT NULL DEFAULT '0',
  `sp` INT NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8;

CREATE TABLE IF NOT EXISTS `logscase` (
  `Text` VARCHAR(255) NOT NULL DEFAULT '',
  `Date` VARCHAR(255) NOT NULL DEFAULT ''
) ENGINE=InnoDB DEFAULT CHARSET=utf8;

CREATE TABLE IF NOT EXISTS `mayor` (
  `Name` VARCHAR(255) NOT NULL DEFAULT '',
  `pick` INT NOT NULL DEFAULT '0',
  `times` VARCHAR(255) NOT NULL DEFAULT ''
) ENGINE=InnoDB DEFAULT CHARSET=utf8;

CREATE TABLE IF NOT EXISTS `meria` (
  `Kazna` INT NOT NULL DEFAULT '0',
  `Nalog` INT NOT NULL DEFAULT '0'
) ENGINE=InnoDB DEFAULT CHARSET=utf8;

CREATE TABLE IF NOT EXISTS `objects` (
  `ID` INT NOT NULL,
  `Model` INT NOT NULL DEFAULT '0',
  `fX` FLOAT NOT NULL DEFAULT '0',
  `fY` FLOAT NOT NULL DEFAULT '0',
  `fZ` FLOAT NOT NULL DEFAULT '0',
  `fRX` FLOAT NOT NULL DEFAULT '0',
  `fRY` FLOAT NOT NULL DEFAULT '0',
  `fRZ` FLOAT NOT NULL DEFAULT '0',
  `World` INT NOT NULL DEFAULT '0',
  `Interior` INT NOT NULL DEFAULT '0',
  PRIMARY KEY (`ID`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8;

CREATE TABLE IF NOT EXISTS `other` (
  `yakuzamats` INT NOT NULL DEFAULT '0',
  `lcnmats` INT NOT NULL DEFAULT '0',
  `rmmats` INT NOT NULL DEFAULT '0',
  `MafiaBank[0][nYakuza]` INT NOT NULL DEFAULT '0',
  `MafiaBank[0][nRm]` INT NOT NULL DEFAULT '0',
  `MafiaBank[0][nLcn]` INT NOT NULL DEFAULT '0',
  `FracBank[0][fGrove]` INT NOT NULL DEFAULT '0',
  `armmatbi` INT NOT NULL DEFAULT '0',
  `sfpdmats` INT NOT NULL DEFAULT '0',
  `lvpdmats` INT NOT NULL DEFAULT '0',
  `lspdmatbi` INT NOT NULL DEFAULT '0',
  `fbimats` INT NOT NULL DEFAULT '0',
  `armmatsf` INT NOT NULL DEFAULT '0',
  `FracBank[0][fLsnews]` INT NOT NULL DEFAULT '0',
  `FracBank[0][fBallas]` INT NOT NULL DEFAULT '0',
  `FracBank[0][fVagos]` INT NOT NULL DEFAULT '0',
  `FracBank[0][fAztek]` INT NOT NULL DEFAULT '0',
  `FracBank[0][fRifa]` INT NOT NULL DEFAULT '0',
  `FracBank[0][fAmmo]` INT NOT NULL DEFAULT '0',
  `FracBank[0][fBallasn]` INT NOT NULL DEFAULT '0',
  `FracBank[0][fVagosn]` INT NOT NULL DEFAULT '0',
  `FracBank[0][fGroven]` INT NOT NULL DEFAULT '0',
  `FracBank[0][fAztekn]` INT NOT NULL DEFAULT '0',
  `FracBank[0][fRifan]` INT NOT NULL DEFAULT '0'
) ENGINE=InnoDB DEFAULT CHARSET=utf8;

CREATE TABLE IF NOT EXISTS `ownable_cars` (
  `number` VARCHAR(255) NOT NULL DEFAULT '',
  `id` INT NOT NULL AUTO_INCREMENT,
  `color_1` INT NOT NULL DEFAULT '0',
  `color_2` INT NOT NULL DEFAULT '0',
  `pt_engine` INT NOT NULL DEFAULT '0',
  `pt_brake` INT NOT NULL DEFAULT '0',
  `pt_stability` INT NOT NULL DEFAULT '0',
  `pos_x` FLOAT NOT NULL DEFAULT '0',
  `pos_y` FLOAT NOT NULL DEFAULT '0',
  `pos_z` FLOAT NOT NULL DEFAULT '0',
  `owner_id` INT NOT NULL DEFAULT '0',
  `model_id` INT NOT NULL DEFAULT '0',
  `angle` FLOAT NOT NULL DEFAULT '0',
  `create_time` INT NOT NULL DEFAULT '0',
  `oc_skin` INT NOT NULL DEFAULT '0',
  `razmer` FLOAT NOT NULL DEFAULT '0',
  `fuel` FLOAT NOT NULL DEFAULT '0',
  `tuning` VARCHAR(255) NOT NULL DEFAULT '',
  `key_in` INT NOT NULL DEFAULT '0',
  `status` INT NOT NULL DEFAULT '0',
  `mileage` FLOAT NOT NULL DEFAULT '0',
  `health` FLOAT NOT NULL DEFAULT '0',
  `vinil` INT NOT NULL DEFAULT '0',
  `neon` INT NOT NULL DEFAULT '0',
  `strab` INT NOT NULL DEFAULT '0',
  `world` INT NOT NULL DEFAULT '0',
  `inter` INT NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8;

CREATE TABLE IF NOT EXISTS `parkings` (
  `park_id` INT NOT NULL DEFAULT '0',
  `park_x` FLOAT NOT NULL DEFAULT '0',
  `park_y` FLOAT NOT NULL DEFAULT '0',
  `park_z` FLOAT NOT NULL DEFAULT '0',
  `park_r` FLOAT NOT NULL DEFAULT '0',
  `park_org` INT NOT NULL DEFAULT '0'
) ENGINE=InnoDB DEFAULT CHARSET=utf8;

CREATE TABLE IF NOT EXISTS `podezd` (
  `podezd` INT NOT NULL DEFAULT '0',
  `pod_id` INT NOT NULL,
  `pod_pos_x` FLOAT NOT NULL DEFAULT '0',
  `pod_pos_y` FLOAT NOT NULL DEFAULT '0',
  `pod_pos_z` FLOAT NOT NULL DEFAULT '0',
  `pod_pos_c` FLOAT NOT NULL DEFAULT '0',
  `pod_floor` INT NOT NULL DEFAULT '0',
  `pod_world` INT NOT NULL DEFAULT '0',
  `pod_park_x` FLOAT NOT NULL DEFAULT '0',
  `pod_park_y` FLOAT NOT NULL DEFAULT '0',
  `pod_park_z` FLOAT NOT NULL DEFAULT '0',
  `pod_park_a` FLOAT NOT NULL DEFAULT '0',
  PRIMARY KEY (`pod_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8;

CREATE TABLE IF NOT EXISTS `prize_day` (
  `status` INT NOT NULL DEFAULT '0',
  `id` INT NOT NULL AUTO_INCREMENT,
  `user_id` INT NOT NULL DEFAULT '0',
  `type` INT NOT NULL DEFAULT '0',
  `value` INT NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8;

CREATE TABLE IF NOT EXISTS `promocodes` (
  `Name` VARCHAR(255) NOT NULL DEFAULT '',
  `ID` INT NOT NULL AUTO_INCREMENT,
  `Use` INT NOT NULL DEFAULT '0',
  `Value` INT NOT NULL DEFAULT '0',
  `aAdmin` INT NOT NULL DEFAULT '0',
  `pHad` INT NOT NULL DEFAULT '0',
  PRIMARY KEY (`ID`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8;

CREATE TABLE IF NOT EXISTS `realtors` (
  `ID` INT NOT NULL AUTO_INCREMENT,
  `Price` INT NOT NULL DEFAULT '0',
  `RentDays` INT NOT NULL DEFAULT '0',
  `Owner` VARCHAR(255) NOT NULL DEFAULT '',
  `X` FLOAT NOT NULL DEFAULT '0',
  `Y` FLOAT NOT NULL DEFAULT '0',
  `Z` FLOAT NOT NULL DEFAULT '0',
  `Angle` FLOAT NOT NULL DEFAULT '0',
  `Balance` INT NOT NULL DEFAULT '0',
  PRIMARY KEY (`ID`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8;

CREATE TABLE IF NOT EXISTS `reports_list` (
  `id` INT NOT NULL AUTO_INCREMENT,
  `status` INT NOT NULL DEFAULT '0',
  `player_name` VARCHAR(255) NOT NULL DEFAULT '',
  `player_id` INT NOT NULL DEFAULT '0',
  `text` VARCHAR(255) NOT NULL DEFAULT '',
  `admin` INT NOT NULL DEFAULT '0',
  `date` VARCHAR(255) NOT NULL DEFAULT '',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8;

CREATE TABLE IF NOT EXISTS `seatdowns` (
  `PosX` FLOAT NOT NULL DEFAULT '0',
  `PosY` FLOAT NOT NULL DEFAULT '0',
  `PosZ` FLOAT NOT NULL DEFAULT '0',
  `PosA` FLOAT NOT NULL DEFAULT '0'
) ENGINE=InnoDB DEFAULT CHARSET=utf8;

CREATE TABLE IF NOT EXISTS `server_settings` (
  `allow_pc` INT NOT NULL DEFAULT '0',
  `adminprice` INT NOT NULL DEFAULT '0',
  `helpprice` INT NOT NULL DEFAULT '0'
) ENGINE=InnoDB DEFAULT CHARSET=utf8;

CREATE TABLE IF NOT EXISTS `setname` (
  `account` INT NOT NULL DEFAULT '0',
  `old_nick` VARCHAR(255) NOT NULL DEFAULT '',
  `new_nick` VARCHAR(255) NOT NULL DEFAULT '',
  `date` VARCHAR(255) NOT NULL DEFAULT '',
  `number` INT NOT NULL DEFAULT '0',
  `act` INT NOT NULL DEFAULT '0',
  `summa` INT NOT NULL DEFAULT '0',
  `trasfer_number` INT NOT NULL DEFAULT '0',
  `nick` VARCHAR(255) NOT NULL DEFAULT '',
  `ip` VARCHAR(255) NOT NULL DEFAULT '',
  `status` INT NOT NULL DEFAULT '0',
  `Name` VARCHAR(255) NOT NULL DEFAULT '',
  `pGetonDate` VARCHAR(255) NOT NULL DEFAULT '',
  `pOnline` INT NOT NULL DEFAULT '0',
  `pHelper` INT NOT NULL DEFAULT '0',
  `pHotvet` INT NOT NULL DEFAULT '0'
) ENGINE=InnoDB DEFAULT CHARSET=utf8;

CREATE TABLE IF NOT EXISTS `transfers_log` (
  `number` INT NOT NULL DEFAULT '0',
  `transfers_log` INT NOT NULL DEFAULT '0',
  `account` INT NOT NULL DEFAULT '0',
  `act` INT NOT NULL DEFAULT '0',
  `summa` INT NOT NULL DEFAULT '0',
  `trasfer_number` INT NOT NULL DEFAULT '0',
  `nick` VARCHAR(255) NOT NULL DEFAULT '',
  `date` VARCHAR(255) NOT NULL DEFAULT '',
  `ip` VARCHAR(255) NOT NULL DEFAULT '',
  `status` INT NOT NULL DEFAULT '0',
  `Name` VARCHAR(255) NOT NULL DEFAULT '',
  `pGetonDate` VARCHAR(255) NOT NULL DEFAULT '',
  `pOnline` INT NOT NULL DEFAULT '0',
  `pHelper` INT NOT NULL DEFAULT '0',
  `pHotvet` INT NOT NULL DEFAULT '0',
  `old_nick` VARCHAR(255) NOT NULL DEFAULT '',
  `new_nick` VARCHAR(255) NOT NULL DEFAULT ''
) ENGINE=InnoDB DEFAULT CHARSET=utf8;

CREATE TABLE IF NOT EXISTS `ucp_category_roulette` (
  `id` INT NOT NULL AUTO_INCREMENT,
  `sell_price` INT NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8;

CREATE TABLE IF NOT EXISTS `ucp_drop_roulette` (
  `p_status` INT NOT NULL DEFAULT '0',
  `p_number` INT NOT NULL DEFAULT '0',
  `p_user` VARCHAR(255) NOT NULL DEFAULT '',
  `p_id` INT NOT NULL DEFAULT '0',
  `p_value` INT NOT NULL DEFAULT '0'
) ENGINE=InnoDB DEFAULT CHARSET=utf8;

CREATE TABLE IF NOT EXISTS `used_promocodes` (
  `Name` VARCHAR(255) NOT NULL DEFAULT '',
  `Promocode` VARCHAR(255) NOT NULL DEFAULT ''
) ENGINE=InnoDB DEFAULT CHARSET=utf8;

CREATE TABLE IF NOT EXISTS `white_list` (
  `name` VARCHAR(255) NOT NULL DEFAULT ''
) ENGINE=InnoDB DEFAULT CHARSET=utf8;

CREATE TABLE IF NOT EXISTS `yt_promocodes` (
  `Name` VARCHAR(255) NOT NULL DEFAULT '',
  `Use` INT NOT NULL DEFAULT '0',
  `ID` INT NOT NULL AUTO_INCREMENT,
  `Value` INT NOT NULL DEFAULT '0',
  `aAdmin` INT NOT NULL DEFAULT '0',
  `pHad` INT NOT NULL DEFAULT '0',
  PRIMARY KEY (`ID`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8;

-- one-row settings tables
INSERT INTO `other` () VALUES ();
INSERT INTO `meria` (`Kazna`, `Nalog`) VALUES (1000000, 5);
INSERT INTO `mayor` (`Name`, `pick`, `times`) VALUES ('None, None, None, None, None, None, None', 0, '0,0,0,0,0,0,0');
INSERT INTO `config` (`distribution`, `distrub`, `donpower`) VALUES (0, 0, 1);
INSERT INTO `hostnames` (`one_name`, `two_name`, `three_name`, `one_enbl`, `two_enbl`, `three_enbl`) VALUES ('Brevo Mobile RP', 'Brevo Mobile RP | Roleplay', 'Brevo Mobile RP | Mobile', 1, 0, 0);
INSERT INTO `server_settings` (`allow_pc`, `adminprice`, `helpprice`) VALUES (1, 1000, 500);
-- rank names of every faction (fracid 0..27)
INSERT INTO `fraction_ranks` (`fracid`, `rang_0`, `rang_1`, `rang_2`, `rang_3`, `rang_4`, `rang_5`, `rang_6`, `rang_7`, `rang_8`, `rang_9`, `rang_10`, `rang_11`, `rang_12`, `rang_13`, `rang_14`, `settings`) VALUES (0, 'Rank 1', 'Rank 2', 'Rank 3', 'Rank 4', 'Rank 5', 'Rank 6', 'Rank 7', 'Rank 8', 'Rank 9', 'Rank 10', 'Rank 11', 'Rank 12', 'Rank 13', 'Rank 14', 'Rank 15', '1,1,1,1');
INSERT INTO `fraction_ranks` (`fracid`, `rang_0`, `rang_1`, `rang_2`, `rang_3`, `rang_4`, `rang_5`, `rang_6`, `rang_7`, `rang_8`, `rang_9`, `rang_10`, `rang_11`, `rang_12`, `rang_13`, `rang_14`, `settings`) VALUES (1, 'Rank 1', 'Rank 2', 'Rank 3', 'Rank 4', 'Rank 5', 'Rank 6', 'Rank 7', 'Rank 8', 'Rank 9', 'Rank 10', 'Rank 11', 'Rank 12', 'Rank 13', 'Rank 14', 'Rank 15', '1,1,1,1');
INSERT INTO `fraction_ranks` (`fracid`, `rang_0`, `rang_1`, `rang_2`, `rang_3`, `rang_4`, `rang_5`, `rang_6`, `rang_7`, `rang_8`, `rang_9`, `rang_10`, `rang_11`, `rang_12`, `rang_13`, `rang_14`, `settings`) VALUES (2, 'Rank 1', 'Rank 2', 'Rank 3', 'Rank 4', 'Rank 5', 'Rank 6', 'Rank 7', 'Rank 8', 'Rank 9', 'Rank 10', 'Rank 11', 'Rank 12', 'Rank 13', 'Rank 14', 'Rank 15', '1,1,1,1');
INSERT INTO `fraction_ranks` (`fracid`, `rang_0`, `rang_1`, `rang_2`, `rang_3`, `rang_4`, `rang_5`, `rang_6`, `rang_7`, `rang_8`, `rang_9`, `rang_10`, `rang_11`, `rang_12`, `rang_13`, `rang_14`, `settings`) VALUES (3, 'Rank 1', 'Rank 2', 'Rank 3', 'Rank 4', 'Rank 5', 'Rank 6', 'Rank 7', 'Rank 8', 'Rank 9', 'Rank 10', 'Rank 11', 'Rank 12', 'Rank 13', 'Rank 14', 'Rank 15', '1,1,1,1');
INSERT INTO `fraction_ranks` (`fracid`, `rang_0`, `rang_1`, `rang_2`, `rang_3`, `rang_4`, `rang_5`, `rang_6`, `rang_7`, `rang_8`, `rang_9`, `rang_10`, `rang_11`, `rang_12`, `rang_13`, `rang_14`, `settings`) VALUES (4, 'Rank 1', 'Rank 2', 'Rank 3', 'Rank 4', 'Rank 5', 'Rank 6', 'Rank 7', 'Rank 8', 'Rank 9', 'Rank 10', 'Rank 11', 'Rank 12', 'Rank 13', 'Rank 14', 'Rank 15', '1,1,1,1');
INSERT INTO `fraction_ranks` (`fracid`, `rang_0`, `rang_1`, `rang_2`, `rang_3`, `rang_4`, `rang_5`, `rang_6`, `rang_7`, `rang_8`, `rang_9`, `rang_10`, `rang_11`, `rang_12`, `rang_13`, `rang_14`, `settings`) VALUES (5, 'Rank 1', 'Rank 2', 'Rank 3', 'Rank 4', 'Rank 5', 'Rank 6', 'Rank 7', 'Rank 8', 'Rank 9', 'Rank 10', 'Rank 11', 'Rank 12', 'Rank 13', 'Rank 14', 'Rank 15', '1,1,1,1');
INSERT INTO `fraction_ranks` (`fracid`, `rang_0`, `rang_1`, `rang_2`, `rang_3`, `rang_4`, `rang_5`, `rang_6`, `rang_7`, `rang_8`, `rang_9`, `rang_10`, `rang_11`, `rang_12`, `rang_13`, `rang_14`, `settings`) VALUES (6, 'Rank 1', 'Rank 2', 'Rank 3', 'Rank 4', 'Rank 5', 'Rank 6', 'Rank 7', 'Rank 8', 'Rank 9', 'Rank 10', 'Rank 11', 'Rank 12', 'Rank 13', 'Rank 14', 'Rank 15', '1,1,1,1');
INSERT INTO `fraction_ranks` (`fracid`, `rang_0`, `rang_1`, `rang_2`, `rang_3`, `rang_4`, `rang_5`, `rang_6`, `rang_7`, `rang_8`, `rang_9`, `rang_10`, `rang_11`, `rang_12`, `rang_13`, `rang_14`, `settings`) VALUES (7, 'Rank 1', 'Rank 2', 'Rank 3', 'Rank 4', 'Rank 5', 'Rank 6', 'Rank 7', 'Rank 8', 'Rank 9', 'Rank 10', 'Rank 11', 'Rank 12', 'Rank 13', 'Rank 14', 'Rank 15', '1,1,1,1');
INSERT INTO `fraction_ranks` (`fracid`, `rang_0`, `rang_1`, `rang_2`, `rang_3`, `rang_4`, `rang_5`, `rang_6`, `rang_7`, `rang_8`, `rang_9`, `rang_10`, `rang_11`, `rang_12`, `rang_13`, `rang_14`, `settings`) VALUES (8, 'Rank 1', 'Rank 2', 'Rank 3', 'Rank 4', 'Rank 5', 'Rank 6', 'Rank 7', 'Rank 8', 'Rank 9', 'Rank 10', 'Rank 11', 'Rank 12', 'Rank 13', 'Rank 14', 'Rank 15', '1,1,1,1');
INSERT INTO `fraction_ranks` (`fracid`, `rang_0`, `rang_1`, `rang_2`, `rang_3`, `rang_4`, `rang_5`, `rang_6`, `rang_7`, `rang_8`, `rang_9`, `rang_10`, `rang_11`, `rang_12`, `rang_13`, `rang_14`, `settings`) VALUES (9, 'Rank 1', 'Rank 2', 'Rank 3', 'Rank 4', 'Rank 5', 'Rank 6', 'Rank 7', 'Rank 8', 'Rank 9', 'Rank 10', 'Rank 11', 'Rank 12', 'Rank 13', 'Rank 14', 'Rank 15', '1,1,1,1');
INSERT INTO `fraction_ranks` (`fracid`, `rang_0`, `rang_1`, `rang_2`, `rang_3`, `rang_4`, `rang_5`, `rang_6`, `rang_7`, `rang_8`, `rang_9`, `rang_10`, `rang_11`, `rang_12`, `rang_13`, `rang_14`, `settings`) VALUES (10, 'Rank 1', 'Rank 2', 'Rank 3', 'Rank 4', 'Rank 5', 'Rank 6', 'Rank 7', 'Rank 8', 'Rank 9', 'Rank 10', 'Rank 11', 'Rank 12', 'Rank 13', 'Rank 14', 'Rank 15', '1,1,1,1');
INSERT INTO `fraction_ranks` (`fracid`, `rang_0`, `rang_1`, `rang_2`, `rang_3`, `rang_4`, `rang_5`, `rang_6`, `rang_7`, `rang_8`, `rang_9`, `rang_10`, `rang_11`, `rang_12`, `rang_13`, `rang_14`, `settings`) VALUES (11, 'Rank 1', 'Rank 2', 'Rank 3', 'Rank 4', 'Rank 5', 'Rank 6', 'Rank 7', 'Rank 8', 'Rank 9', 'Rank 10', 'Rank 11', 'Rank 12', 'Rank 13', 'Rank 14', 'Rank 15', '1,1,1,1');
INSERT INTO `fraction_ranks` (`fracid`, `rang_0`, `rang_1`, `rang_2`, `rang_3`, `rang_4`, `rang_5`, `rang_6`, `rang_7`, `rang_8`, `rang_9`, `rang_10`, `rang_11`, `rang_12`, `rang_13`, `rang_14`, `settings`) VALUES (12, 'Rank 1', 'Rank 2', 'Rank 3', 'Rank 4', 'Rank 5', 'Rank 6', 'Rank 7', 'Rank 8', 'Rank 9', 'Rank 10', 'Rank 11', 'Rank 12', 'Rank 13', 'Rank 14', 'Rank 15', '1,1,1,1');
INSERT INTO `fraction_ranks` (`fracid`, `rang_0`, `rang_1`, `rang_2`, `rang_3`, `rang_4`, `rang_5`, `rang_6`, `rang_7`, `rang_8`, `rang_9`, `rang_10`, `rang_11`, `rang_12`, `rang_13`, `rang_14`, `settings`) VALUES (13, 'Rank 1', 'Rank 2', 'Rank 3', 'Rank 4', 'Rank 5', 'Rank 6', 'Rank 7', 'Rank 8', 'Rank 9', 'Rank 10', 'Rank 11', 'Rank 12', 'Rank 13', 'Rank 14', 'Rank 15', '1,1,1,1');
INSERT INTO `fraction_ranks` (`fracid`, `rang_0`, `rang_1`, `rang_2`, `rang_3`, `rang_4`, `rang_5`, `rang_6`, `rang_7`, `rang_8`, `rang_9`, `rang_10`, `rang_11`, `rang_12`, `rang_13`, `rang_14`, `settings`) VALUES (14, 'Rank 1', 'Rank 2', 'Rank 3', 'Rank 4', 'Rank 5', 'Rank 6', 'Rank 7', 'Rank 8', 'Rank 9', 'Rank 10', 'Rank 11', 'Rank 12', 'Rank 13', 'Rank 14', 'Rank 15', '1,1,1,1');
INSERT INTO `fraction_ranks` (`fracid`, `rang_0`, `rang_1`, `rang_2`, `rang_3`, `rang_4`, `rang_5`, `rang_6`, `rang_7`, `rang_8`, `rang_9`, `rang_10`, `rang_11`, `rang_12`, `rang_13`, `rang_14`, `settings`) VALUES (15, 'Rank 1', 'Rank 2', 'Rank 3', 'Rank 4', 'Rank 5', 'Rank 6', 'Rank 7', 'Rank 8', 'Rank 9', 'Rank 10', 'Rank 11', 'Rank 12', 'Rank 13', 'Rank 14', 'Rank 15', '1,1,1,1');
INSERT INTO `fraction_ranks` (`fracid`, `rang_0`, `rang_1`, `rang_2`, `rang_3`, `rang_4`, `rang_5`, `rang_6`, `rang_7`, `rang_8`, `rang_9`, `rang_10`, `rang_11`, `rang_12`, `rang_13`, `rang_14`, `settings`) VALUES (16, 'Rank 1', 'Rank 2', 'Rank 3', 'Rank 4', 'Rank 5', 'Rank 6', 'Rank 7', 'Rank 8', 'Rank 9', 'Rank 10', 'Rank 11', 'Rank 12', 'Rank 13', 'Rank 14', 'Rank 15', '1,1,1,1');
INSERT INTO `fraction_ranks` (`fracid`, `rang_0`, `rang_1`, `rang_2`, `rang_3`, `rang_4`, `rang_5`, `rang_6`, `rang_7`, `rang_8`, `rang_9`, `rang_10`, `rang_11`, `rang_12`, `rang_13`, `rang_14`, `settings`) VALUES (17, 'Rank 1', 'Rank 2', 'Rank 3', 'Rank 4', 'Rank 5', 'Rank 6', 'Rank 7', 'Rank 8', 'Rank 9', 'Rank 10', 'Rank 11', 'Rank 12', 'Rank 13', 'Rank 14', 'Rank 15', '1,1,1,1');
INSERT INTO `fraction_ranks` (`fracid`, `rang_0`, `rang_1`, `rang_2`, `rang_3`, `rang_4`, `rang_5`, `rang_6`, `rang_7`, `rang_8`, `rang_9`, `rang_10`, `rang_11`, `rang_12`, `rang_13`, `rang_14`, `settings`) VALUES (18, 'Rank 1', 'Rank 2', 'Rank 3', 'Rank 4', 'Rank 5', 'Rank 6', 'Rank 7', 'Rank 8', 'Rank 9', 'Rank 10', 'Rank 11', 'Rank 12', 'Rank 13', 'Rank 14', 'Rank 15', '1,1,1,1');
INSERT INTO `fraction_ranks` (`fracid`, `rang_0`, `rang_1`, `rang_2`, `rang_3`, `rang_4`, `rang_5`, `rang_6`, `rang_7`, `rang_8`, `rang_9`, `rang_10`, `rang_11`, `rang_12`, `rang_13`, `rang_14`, `settings`) VALUES (19, 'Rank 1', 'Rank 2', 'Rank 3', 'Rank 4', 'Rank 5', 'Rank 6', 'Rank 7', 'Rank 8', 'Rank 9', 'Rank 10', 'Rank 11', 'Rank 12', 'Rank 13', 'Rank 14', 'Rank 15', '1,1,1,1');
INSERT INTO `fraction_ranks` (`fracid`, `rang_0`, `rang_1`, `rang_2`, `rang_3`, `rang_4`, `rang_5`, `rang_6`, `rang_7`, `rang_8`, `rang_9`, `rang_10`, `rang_11`, `rang_12`, `rang_13`, `rang_14`, `settings`) VALUES (20, 'Rank 1', 'Rank 2', 'Rank 3', 'Rank 4', 'Rank 5', 'Rank 6', 'Rank 7', 'Rank 8', 'Rank 9', 'Rank 10', 'Rank 11', 'Rank 12', 'Rank 13', 'Rank 14', 'Rank 15', '1,1,1,1');
INSERT INTO `fraction_ranks` (`fracid`, `rang_0`, `rang_1`, `rang_2`, `rang_3`, `rang_4`, `rang_5`, `rang_6`, `rang_7`, `rang_8`, `rang_9`, `rang_10`, `rang_11`, `rang_12`, `rang_13`, `rang_14`, `settings`) VALUES (21, 'Rank 1', 'Rank 2', 'Rank 3', 'Rank 4', 'Rank 5', 'Rank 6', 'Rank 7', 'Rank 8', 'Rank 9', 'Rank 10', 'Rank 11', 'Rank 12', 'Rank 13', 'Rank 14', 'Rank 15', '1,1,1,1');
INSERT INTO `fraction_ranks` (`fracid`, `rang_0`, `rang_1`, `rang_2`, `rang_3`, `rang_4`, `rang_5`, `rang_6`, `rang_7`, `rang_8`, `rang_9`, `rang_10`, `rang_11`, `rang_12`, `rang_13`, `rang_14`, `settings`) VALUES (22, 'Rank 1', 'Rank 2', 'Rank 3', 'Rank 4', 'Rank 5', 'Rank 6', 'Rank 7', 'Rank 8', 'Rank 9', 'Rank 10', 'Rank 11', 'Rank 12', 'Rank 13', 'Rank 14', 'Rank 15', '1,1,1,1');
INSERT INTO `fraction_ranks` (`fracid`, `rang_0`, `rang_1`, `rang_2`, `rang_3`, `rang_4`, `rang_5`, `rang_6`, `rang_7`, `rang_8`, `rang_9`, `rang_10`, `rang_11`, `rang_12`, `rang_13`, `rang_14`, `settings`) VALUES (23, 'Rank 1', 'Rank 2', 'Rank 3', 'Rank 4', 'Rank 5', 'Rank 6', 'Rank 7', 'Rank 8', 'Rank 9', 'Rank 10', 'Rank 11', 'Rank 12', 'Rank 13', 'Rank 14', 'Rank 15', '1,1,1,1');
INSERT INTO `fraction_ranks` (`fracid`, `rang_0`, `rang_1`, `rang_2`, `rang_3`, `rang_4`, `rang_5`, `rang_6`, `rang_7`, `rang_8`, `rang_9`, `rang_10`, `rang_11`, `rang_12`, `rang_13`, `rang_14`, `settings`) VALUES (24, 'Rank 1', 'Rank 2', 'Rank 3', 'Rank 4', 'Rank 5', 'Rank 6', 'Rank 7', 'Rank 8', 'Rank 9', 'Rank 10', 'Rank 11', 'Rank 12', 'Rank 13', 'Rank 14', 'Rank 15', '1,1,1,1');
INSERT INTO `fraction_ranks` (`fracid`, `rang_0`, `rang_1`, `rang_2`, `rang_3`, `rang_4`, `rang_5`, `rang_6`, `rang_7`, `rang_8`, `rang_9`, `rang_10`, `rang_11`, `rang_12`, `rang_13`, `rang_14`, `settings`) VALUES (25, 'Rank 1', 'Rank 2', 'Rank 3', 'Rank 4', 'Rank 5', 'Rank 6', 'Rank 7', 'Rank 8', 'Rank 9', 'Rank 10', 'Rank 11', 'Rank 12', 'Rank 13', 'Rank 14', 'Rank 15', '1,1,1,1');
INSERT INTO `fraction_ranks` (`fracid`, `rang_0`, `rang_1`, `rang_2`, `rang_3`, `rang_4`, `rang_5`, `rang_6`, `rang_7`, `rang_8`, `rang_9`, `rang_10`, `rang_11`, `rang_12`, `rang_13`, `rang_14`, `settings`) VALUES (26, 'Rank 1', 'Rank 2', 'Rank 3', 'Rank 4', 'Rank 5', 'Rank 6', 'Rank 7', 'Rank 8', 'Rank 9', 'Rank 10', 'Rank 11', 'Rank 12', 'Rank 13', 'Rank 14', 'Rank 15', '1,1,1,1');
INSERT INTO `fraction_ranks` (`fracid`, `rang_0`, `rang_1`, `rang_2`, `rang_3`, `rang_4`, `rang_5`, `rang_6`, `rang_7`, `rang_8`, `rang_9`, `rang_10`, `rang_11`, `rang_12`, `rang_13`, `rang_14`, `settings`) VALUES (27, 'Rank 1', 'Rank 2', 'Rank 3', 'Rank 4', 'Rank 5', 'Rank 6', 'Rank 7', 'Rank 8', 'Rank 9', 'Rank 10', 'Rank 11', 'Rank 12', 'Rank 13', 'Rank 14', 'Rank 15', '1,1,1,1');
