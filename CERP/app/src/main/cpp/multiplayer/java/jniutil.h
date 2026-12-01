#pragma once

#include "main.h"

#define EXCEPTION_CHECK(env) \
    if ((env)->ExceptionCheck()) \
    { \
        (env)->ExceptionDescribe(); \
        (env)->ExceptionClear(); \
        return; \
    }

class CJavaWrapper
{
public:
    CJavaWrapper(JNIEnv *env, jobject activity);
    ~CJavaWrapper() {};

    const char* GetClipboardString();
    void SetPauseState(bool pause);
    void ShowLoadingScreen();
    void HideLoadingScreen();
    void ShowTab();
    void HideTab();
    void SetTab(int id, char* names, int score, int pings);
    void ClearTab();

    void UpdateHudInfo(int health, int armour, int weaponid, int ammo, int ammoinclip, int money, int wanted, int eat, int drink, int bankMoney, int playerid);
    void ShowHud();
    void HideHud();

    // new: bottom-left player info + radar anchored HUD
    void SetPlayerIdentity(const char* name, int playerId);
    void UpdateRadarRect(float left, float top, float right, float bottom, float screenW, float screenH);

    // context action pop-up (replaces ALT / Y / N): action codes 1 ALT, 2 Y, 3 N
    void ShowActionPopup(const char* title, const char* button1, int action1, const char* button2, int action2);
    void HideActionPopup();
    // BrevoMobile RP spawn selection
    void ShowSpawnSelect(const char* data);
    void HideSpawnSelect();
    void BrevoMobileUi(const char* data);
    void SpawnSelectError(const char* msg);

    void ShowNotification(int type, char *text, int duration, char *actionforBtn, char *textBtn);

    void UpdateSpeedInfo(int speed, int fuel, int hp, int mileage, int engine, int light, int belt, int lock);
    void ShowSpeed();
    void HideSpeed();
    void ShowHudLogo();
    void HideHudLogo();

    void ShowTabWindow();
    void SetTabStat(int id, char* name, int score, int ping);

    void ShowKeyboard();
    void HideKeyboard();

    void exitGame();

    // NOTE: returns a LOCAL reference - the caller must DeleteLocalRef it.
    jbyteArray as_byte_array(unsigned char* buf, int len) {
        JNIEnv* p = nullptr;
        if (javaVM->GetEnv((void**)&p, JNI_VERSION_1_6) != JNI_OK || !p) return nullptr;
        jbyteArray array = p->NewByteArray (len);
        if (!array) return nullptr;
        p->SetByteArrayRegion (array, 0, len, reinterpret_cast<jbyte*>(buf));
        return array;
    }

    void ShowDialog(int dialogStyle, int dialogID, char* title, char* text, char* button1, char* button2);

    void ShowEditObject();
    void HideEditObject();

    jobject activity = nullptr;
    jmethodID s_setPauseState = nullptr;
    jmethodID s_showLoadingScreen = nullptr;
    jmethodID s_hideLoadingScreen = nullptr;
    jmethodID s_ShowDialog = nullptr;
    jmethodID s_showTab = nullptr;
    jmethodID s_setTab = nullptr;
    jmethodID s_clearTab = nullptr;
    jmethodID s_hideTab = nullptr;
    jmethodID s_showInputLayout = nullptr;
    jmethodID s_hideInputLayout = nullptr;
    jmethodID s_exitGame = nullptr;
    jmethodID s_showEditObject = nullptr;
    jmethodID s_hideEditObject = nullptr;

    jmethodID s_showTabWindow = nullptr;
    jmethodID s_setTabStat = nullptr;

    jmethodID s_showHud = nullptr;
    jmethodID s_hideHud = nullptr;
    jmethodID s_updateHudInfo = nullptr;
    jmethodID s_showHudLogo = nullptr;
    jmethodID s_hideHudLogo = nullptr;
    jmethodID s_setPlayerIdentity = nullptr;
    jmethodID s_updateRadarRect = nullptr;
    jmethodID s_showActionPopup = nullptr;
    jmethodID s_hideActionPopup = nullptr;
    jmethodID s_showSpawnSelect = nullptr;
    jmethodID s_hideSpawnSelect = nullptr;
    jmethodID s_brevomobileUi = nullptr;
    jmethodID s_spawnSelectError = nullptr;

    jmethodID s_showNotification = nullptr;

    jmethodID s_updateSpeedInfo = nullptr;
    jmethodID s_showSpeed = nullptr;
    jmethodID s_hideSpeed = nullptr;

private:
    JNIEnv* GetEnv();
    void CallVoid(jmethodID method);
    jstring NewUtf8String(JNIEnv* env, const char* str);

    jclass m_stringClass = nullptr;
    jmethodID m_stringCtor = nullptr;

    // de-duplication state (all JNI calls come from the game thread)
    int  m_hudShown = -1;          uint32_t m_hudShownTick = 0;
    int  m_speedShown = -1;        uint32_t m_speedShownTick = 0;
    int  m_lastHud[11] = {0};      bool m_hudSent = false;  uint32_t m_hudTick = 0;
    int  m_lastSpeed[8] = {0};     bool m_speedSent = false; uint32_t m_speedTick = 0;
    char m_lastName[32] = {0};     int  m_lastIdentityId = -1;
    float m_lastRadar[4] = {0};    bool m_radarSent = false;
};

void Endless_FlushJavaCommands();

extern "C" {
JNIEXPORT void JNICALL Java_com_nvidia_devtech_NvEventQueueActivity_sendCommand(JNIEnv* pEnv, jobject thiz, jbyteArray str);
}
