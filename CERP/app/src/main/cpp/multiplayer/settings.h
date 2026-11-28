#pragma once

#define MAX_SETTINGS_STRING	0x7F

struct stSettings
{
    // client
    char szNickName[24+1];
    char szHost[MAX_SETTINGS_STRING+1];
    int iPort;
    char szPassword[MAX_SETTINGS_STRING+1];
    char szTicket[MAX_SETTINGS_STRING+1];   // one-time launcher ticket ([client] ticket)
    char szCharKey[MAX_SETTINGS_STRING+1];  // character key ([client] charkey) - automatic login
    char szEmail[MAX_SETTINGS_STRING+1];    // launcher e-mail ([client] email)
    int iSex;                               // [client] sex    1 male / 2 female
    int iAge;                               // [client] age    15..90
    int iRegion;                            // [client] region 1..10
    char szVersion[MAX_SETTINGS_STRING+1];

    // debug
    bool bDebug;
    bool bOnline;
    bool bAutoAim;

    // gui
    char szFont[40];
    float fFontSize;
    int iFontOutline;
    float fChatPosX;
    float fChatPosY;
    float fChatSizeX;
    float fChatSizeY;
    int iChatMaxMessages;
    float fSpawnScreenPosX;
    float fSpawnScreenPosY;
    float fSpawnScreenSizeX;
    float fSpawnScreenSizeY;
    float fHealthBarWidth;
    float fHealthBarHeight;
    float fScoreBoardSizeX;
    float fScoreBoardSizeY;
    bool bPassengerUseTexture;
    float fPassengerTextureSize;
    float fPassengerTextureX;
    float fPassengerTextureY;
    bool bVoiceChatEnable;
    int iVoiceChatKey;
    float fVoiceChatSize;
    float fVoiceChatPosX;
    float fVoiceChatPosY;

    bool iAndroidKeyboard;
    bool iCutout;
    bool iFPSCounter;
    bool iHPArmourText;
    bool iOutfitGuns;
    bool iPCMoney;
    bool iRadarRect;
    bool iSkyBox;
    bool iSnow;
    bool iFirstPerson;

    int iFPSCount;

    bool iDialog;

    // FPS info setting (добавляем)
    bool bFPSInfo;
};

class CSettings
{
public:
    CSettings();
    ~CSettings();

    stSettings& Get() { return m_Settings; }

    void SetFPSInfo(bool enabled);
    bool GetFPSInfo() const;

private:
    void SaveSettings();
    struct stSettings m_Settings;
};