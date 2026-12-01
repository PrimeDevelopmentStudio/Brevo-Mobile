#include "jniutil.h"
#include "game/game.h"
#include "net/netgame.h"
#include <cmath>

extern CGame *pGame;
extern CNetGame* pNetGame;

// ---------------------------------------------------------------------------------
// Helpers
// ---------------------------------------------------------------------------------

// Looks a method up and clears the pending NoSuchMethodError if it does not exist.
// (Previously a single missing method left an exception pending, which aborts the
// app on the next JNI call.)
static jmethodID GetMethodSafe(JNIEnv* env, jclass clazz, const char* name, const char* sig)
{
    jmethodID id = env->GetMethodID(clazz, name, sig);
    if (env->ExceptionCheck())
    {
        env->ExceptionClear();
        FLog("JNI: method %s%s not found", name, sig);
        return nullptr;
    }
    return id;
}

JNIEnv* CJavaWrapper::GetEnv()
{
    JNIEnv* env = nullptr;
    if (!javaVM || !activity) return nullptr;
    if (javaVM->GetEnv((void**)&env, JNI_VERSION_1_6) != JNI_OK || !env)
        return nullptr; // thread is not attached -> skip instead of using a garbage env
    return env;
}

void CJavaWrapper::CallVoid(jmethodID method)
{
    if (!method) return;
    JNIEnv* env = GetEnv();
    if (!env) return;
    env->CallVoidMethod(activity, method);
    EXCEPTION_CHECK(env);
}

jstring CJavaWrapper::NewUtf8String(JNIEnv* env, const char* str)
{
    if (!str) str = "";
    if (!m_stringClass || !m_stringCtor) return env->NewStringUTF("");

    jsize len = (jsize)strlen(str);
    jbyteArray bytes = env->NewByteArray(len);
    if (!bytes) { env->ExceptionClear(); return nullptr; }
    env->SetByteArrayRegion(bytes, 0, len, reinterpret_cast<const jbyte*>(str));

    jstring encoding = env->NewStringUTF("UTF-8");
    jstring result = (jstring)env->NewObject(m_stringClass, m_stringCtor, bytes, encoding);
    if (env->ExceptionCheck()) { env->ExceptionClear(); result = nullptr; }

    env->DeleteLocalRef(bytes);
    env->DeleteLocalRef(encoding);
    return result;
}

static inline bool StateChangeAllowed(int& cachedState, uint32_t& cachedTick, int newState)
{
    // Skip identical show/hide calls, but re-send at most every 500 ms so the
    // Java side can never stay out of sync.
    uint32_t now = GetTickCount();
    if (cachedState == newState && (now - cachedTick) < 500) return false;
    cachedState = newState;
    cachedTick = now;
    return true;
}

// ---------------------------------------------------------------------------------

CJavaWrapper::CJavaWrapper(JNIEnv *env, jobject activity)
{
    this->activity = env->NewGlobalRef(activity);

    jclass clas = env->GetObjectClass(activity);
    if(!clas)
    {
        FLog("no clas");
        return;
    }

    s_showTab = GetMethodSafe(env, clas, "showTab", "()V");
    s_hideTab = GetMethodSafe(env, clas, "hideTab", "()V");
    s_clearTab = GetMethodSafe(env, clas, "clearTab", "()V");
    s_setTab = GetMethodSafe(env, clas, "setTab", "(ILjava/lang/String;II)V");

    s_showLoadingScreen = GetMethodSafe(env, clas, "showLoadingScreen", "()V");
    s_hideLoadingScreen = GetMethodSafe(env, clas, "hideLoadingScreen", "()V");

    s_setPauseState = GetMethodSafe(env, clas, "setPauseState", "(Z)V");

    s_ShowDialog = GetMethodSafe(env, clas, "showDialog", "(II[B[B[B[B)V");

    s_showInputLayout = GetMethodSafe(env, clas, "showKeyboard", "()V");
    s_hideInputLayout = GetMethodSafe(env, clas, "hideKeyboard", "()V");

    s_exitGame = GetMethodSafe(env, clas, "exitGame", "()V");

    s_showEditObject = GetMethodSafe(env, clas, "showEditObject", "()V");
    s_hideEditObject = GetMethodSafe(env, clas, "hideEditObject", "()V");

    s_showTabWindow = GetMethodSafe(env, clas, "showTabWindow", "()V");
    s_setTabStat = GetMethodSafe(env, clas, "setTabStat", "(ILjava/lang/String;II)V");

    s_updateHudInfo = GetMethodSafe(env, clas, "updateHudInfo", "(IIIIIIIIIII)V");
    s_showHud = GetMethodSafe(env, clas, "showHud", "()V");
    s_hideHud = GetMethodSafe(env, clas, "hideHud", "()V");
    s_setPlayerIdentity = GetMethodSafe(env, clas, "setPlayerIdentity", "([BI)V");
    s_updateRadarRect = GetMethodSafe(env, clas, "updateRadarRect", "(FFFFFF)V");
    s_showActionPopup = GetMethodSafe(env, clas, "showActionPopup", "([B[BI[BI)V");
    s_hideActionPopup = GetMethodSafe(env, clas, "hideActionPopup", "()V");
    s_showSpawnSelect = GetMethodSafe(env, clas, "showSpawnSelect", "([B)V");
    s_hideSpawnSelect = GetMethodSafe(env, clas, "hideSpawnSelect", "()V");
    s_brevomobileUi = GetMethodSafe(env, clas, "brevomobileUi", "([B)V");
    s_spawnSelectError = GetMethodSafe(env, clas, "spawnSelectError", "([B)V");

    s_updateSpeedInfo = GetMethodSafe(env, clas, "updateSpeedInfo", "(IIIIIIII)V");
    s_showSpeed = GetMethodSafe(env, clas, "showSpeed", "()V");
    s_hideSpeed = GetMethodSafe(env, clas, "hideSpeed", "()V");

    env->DeleteLocalRef(clas);

    jclass strClass = env->FindClass("java/lang/String");
    if (strClass)
    {
        m_stringClass = (jclass)env->NewGlobalRef(strClass);
        m_stringCtor = env->GetMethodID(m_stringClass, "<init>", "([BLjava/lang/String;)V");
        env->DeleteLocalRef(strClass);
    }
    if (env->ExceptionCheck()) env->ExceptionClear();
}

void CJavaWrapper::ShowKeyboard()      { CallVoid(s_showInputLayout); }
void CJavaWrapper::HideKeyboard()      { CallVoid(s_hideInputLayout); }
void CJavaWrapper::ShowLoadingScreen() { CallVoid(s_showLoadingScreen); }
void CJavaWrapper::HideLoadingScreen() { CallVoid(s_hideLoadingScreen); }
void CJavaWrapper::ShowTab()           { CallVoid(s_showTab); }
void CJavaWrapper::HideTab()           { CallVoid(s_hideTab); }
void CJavaWrapper::ClearTab()          { CallVoid(s_clearTab); }
void CJavaWrapper::ShowTabWindow()     { CallVoid(s_showTabWindow); }
void CJavaWrapper::exitGame()          { CallVoid(s_exitGame); }
void CJavaWrapper::ShowEditObject()    { CallVoid(s_showEditObject); }
void CJavaWrapper::HideEditObject()    { CallVoid(s_hideEditObject); }
void CJavaWrapper::ShowHudLogo()       { CallVoid(s_showHudLogo); }
void CJavaWrapper::HideHudLogo()       { CallVoid(s_hideHudLogo); }

void CJavaWrapper::ShowHud()
{
    if (!StateChangeAllowed(m_hudShown, m_hudShownTick, 1)) return;
    m_hudSent = false; // make sure fresh values follow right after showing
    CallVoid(s_showHud);
}

void CJavaWrapper::HideHud()
{
    if (!StateChangeAllowed(m_hudShown, m_hudShownTick, 0)) return;
    CallVoid(s_hideHud);
}

void CJavaWrapper::ShowSpeed()
{
    if (!StateChangeAllowed(m_speedShown, m_speedShownTick, 1)) return;
    CallVoid(s_showSpeed);
}

void CJavaWrapper::HideSpeed()
{
    if (!StateChangeAllowed(m_speedShown, m_speedShownTick, 0)) return;
    m_speedSent = false;
    CallVoid(s_hideSpeed);
}

void CJavaWrapper::SetPauseState(bool pause)
{
    if (!s_setPauseState) return;
    JNIEnv* env = GetEnv();
    if (!env) return;
    env->CallVoidMethod(activity, s_setPauseState, (jboolean)pause);
    EXCEPTION_CHECK(env);
}

// Was called every frame and posted a Runnable to the UI thread each time (main lag source).
// Now it is only sent when a value actually changed, at most 10 times per second.
void CJavaWrapper::UpdateHudInfo(int health, int armour, int weaponid, int ammo, int ammoinclip,
                                 int money, int wanted, int eat, int drink, int bankMoney, int playerid)
{
    if (!s_updateHudInfo) return;

    int values[11] = { health, armour, weaponid, ammo, ammoinclip, money, wanted, eat, drink, bankMoney, playerid };
    uint32_t now = GetTickCount();

    bool changed = !m_hudSent || memcmp(values, m_lastHud, sizeof(values)) != 0;
    if (!changed && (now - m_hudTick) < 3000) return;   // periodic refresh every 3 s
    if (changed && m_hudSent && (now - m_hudTick) < 100) return; // max 10 updates/s

    JNIEnv* env = GetEnv();
    if (!env) return;

    memcpy(m_lastHud, values, sizeof(values));
    m_hudSent = true;
    m_hudTick = now;

    env->CallVoidMethod(this->activity, this->s_updateHudInfo,
                        health, armour, weaponid, ammo, ammoinclip,
                        money, wanted, eat, drink, bankMoney, playerid);
    EXCEPTION_CHECK(env);
}

void CJavaWrapper::UpdateSpeedInfo(int speed, int fuel, int hp, int mileage, int engine, int light, int belt, int lock)
{
    if (!s_updateSpeedInfo) return;

    int values[8] = { speed, fuel, hp, mileage, engine, light, belt, lock };
    uint32_t now = GetTickCount();

    bool changed = !m_speedSent || memcmp(values, m_lastSpeed, sizeof(values)) != 0;
    if (!changed) return;
    if (m_speedSent && (now - m_speedTick) < 66) return; // ~15 updates/s is plenty for a needle

    JNIEnv* env = GetEnv();
    if (!env) return;

    memcpy(m_lastSpeed, values, sizeof(values));
    m_speedSent = true;
    m_speedTick = now;

    env->CallVoidMethod(this->activity, this->s_updateSpeedInfo, speed, fuel, hp, mileage, engine, light, belt, lock);
    EXCEPTION_CHECK(env);
}

void CJavaWrapper::SetPlayerIdentity(const char* name, int playerId)
{
    if (!s_setPlayerIdentity || !name) return;
    if (playerId == m_lastIdentityId && strncmp(name, m_lastName, sizeof(m_lastName) - 1) == 0) return;

    JNIEnv* env = GetEnv();
    if (!env) return;

    int len = (int)strnlen(name, 64);
    jbyteArray jname = env->NewByteArray(len);
    if (!jname) { env->ExceptionClear(); return; }
    env->SetByteArrayRegion(jname, 0, len, reinterpret_cast<const jbyte*>(name));

    env->CallVoidMethod(activity, s_setPlayerIdentity, jname, playerId);
    env->DeleteLocalRef(jname);
    EXCEPTION_CHECK(env);

    strncpy(m_lastName, name, sizeof(m_lastName) - 1);
    m_lastName[sizeof(m_lastName) - 1] = '\0';
    m_lastIdentityId = playerId;
}

void CJavaWrapper::UpdateRadarRect(float left, float top, float right, float bottom, float screenW, float screenH)
{
    if (!s_updateRadarRect) return;

    float v[4] = { left, top, right, bottom };
    if (m_radarSent)
    {
        bool changed = false;
        for (int i = 0; i < 4; i++)
            if (fabsf(v[i] - m_lastRadar[i]) > 1.0f) { changed = true; break; }
        if (!changed) return;
    }

    JNIEnv* env = GetEnv();
    if (!env) return;

    memcpy(m_lastRadar, v, sizeof(v));
    m_radarSent = true;

    env->CallVoidMethod(activity, s_updateRadarRect, left, top, right, bottom, screenW, screenH);
    EXCEPTION_CHECK(env);
}

void CJavaWrapper::ShowActionPopup(const char* title, const char* button1, int action1, const char* button2, int action2)
{
    if (!s_showActionPopup) return;
    JNIEnv* env = GetEnv();
    if (!env) return;

    const char* src[3] = { title ? title : "", button1 ? button1 : "", button2 ? button2 : "" };
    jbyteArray arr[3] = { nullptr, nullptr, nullptr };
    for (int i = 0; i < 3; i++)
    {
        jsize len = (jsize)strnlen(src[i], 96);
        arr[i] = env->NewByteArray(len);
        if (!arr[i]) { env->ExceptionClear(); break; }
        env->SetByteArrayRegion(arr[i], 0, len, reinterpret_cast<const jbyte*>(src[i]));
    }
    if (arr[0] && arr[1] && arr[2])
        env->CallVoidMethod(activity, s_showActionPopup, arr[0], arr[1], action1, arr[2], action2);
    for (int i = 0; i < 3; i++) if (arr[i]) env->DeleteLocalRef(arr[i]);
    EXCEPTION_CHECK(env);
}

void CJavaWrapper::HideActionPopup() { CallVoid(s_hideActionPopup); }

// BrevoMobile RP: spawn selection screen ("~em~spawn|...", "~em~spawnok", "~em~spawnerr|...")
void CJavaWrapper::ShowSpawnSelect(const char* data)
{
    if (!s_showSpawnSelect) return;
    JNIEnv* env = GetEnv();
    if (!env) return;
    const char* src = data ? data : "";
    jsize len = (jsize)strnlen(src, 255);
    jbyteArray arr = env->NewByteArray(len);
    if (!arr) { env->ExceptionClear(); return; }
    env->SetByteArrayRegion(arr, 0, len, reinterpret_cast<const jbyte*>(src));
    env->CallVoidMethod(activity, s_showSpawnSelect, arr);
    env->DeleteLocalRef(arr);
    EXCEPTION_CHECK(env);
}

void CJavaWrapper::HideSpawnSelect() { CallVoid(s_hideSpawnSelect); }

// BrevoMobile HUD: "~em~ui|..." lines from the gamemode (online, notification cards, job card)
void CJavaWrapper::BrevoMobileUi(const char* data)
{
    if (!s_brevomobileUi) return;
    JNIEnv* env = GetEnv();
    if (!env) return;
    const char* src = data ? data : "";
    jsize len = (jsize)strnlen(src, 255);
    jbyteArray arr = env->NewByteArray(len);
    if (!arr) { env->ExceptionClear(); return; }
    env->SetByteArrayRegion(arr, 0, len, reinterpret_cast<const jbyte*>(src));
    env->CallVoidMethod(activity, s_brevomobileUi, arr);
    env->DeleteLocalRef(arr);
    EXCEPTION_CHECK(env);
}


void CJavaWrapper::SpawnSelectError(const char* msg)
{
    if (!s_spawnSelectError) return;
    JNIEnv* env = GetEnv();
    if (!env) return;
    const char* src = msg ? msg : "";
    jsize len = (jsize)strnlen(src, 255);
    jbyteArray arr = env->NewByteArray(len);
    if (!arr) { env->ExceptionClear(); return; }
    env->SetByteArrayRegion(arr, 0, len, reinterpret_cast<const jbyte*>(src));
    env->CallVoidMethod(activity, s_spawnSelectError, arr);
    env->DeleteLocalRef(arr);
    EXCEPTION_CHECK(env);
}

// FIX: local references are now released. Previously every call leaked 4 refs, so opening
// TAB with many players overflowed the JNI local reference table and aborted the game.
void CJavaWrapper::SetTabStat(int id, char* name, int score, int ping)
{
    if (!s_setTabStat) return;
    JNIEnv* env = GetEnv();
    if (!env) return;

    jstring jname = NewUtf8String(env, name);
    env->CallVoidMethod(activity, s_setTabStat, id, jname, score, ping);
    if (jname) env->DeleteLocalRef(jname);
    EXCEPTION_CHECK(env);
}

void CJavaWrapper::SetTab(int id, char* names, int score, int pings)
{
    if (!s_setTab) return;
    JNIEnv* env = GetEnv();
    if (!env) return;

    jstring jname = NewUtf8String(env, names);
    env->CallVoidMethod(activity, s_setTab, id, jname, score, pings);
    if (jname) env->DeleteLocalRef(jname);
    EXCEPTION_CHECK(env);
}

void CJavaWrapper::ShowDialog(int dialogStyle, int dialogID, char* title, char* text, char* button1, char* button2)
{
    if (!s_ShowDialog) return;
    JNIEnv* env = GetEnv();
    if (!env)
    {
        FLog("No env");
        return;
    }

    std::string sTitle(title ? title : "");
    std::string sText(text ? text : "");
    std::string sButton1(button1 ? button1 : "");
    std::string sButton2(button2 ? button2 : "");

    jbyteArray jstrTitle = as_byte_array((unsigned char*)sTitle.c_str(), sTitle.length());
    jbyteArray jstrText = as_byte_array((unsigned char*)sText.c_str(), sText.length());
    jbyteArray jstrButton1 = as_byte_array((unsigned char*)sButton1.c_str(), sButton1.length());
    jbyteArray jstrButton2 = as_byte_array((unsigned char*)sButton2.c_str(), sButton2.length());

    if (jstrTitle && jstrText && jstrButton1 && jstrButton2)
        env->CallVoidMethod(activity, s_ShowDialog, dialogID, dialogStyle, jstrTitle, jstrText, jstrButton1, jstrButton2);

    // FIX: these were never released
    if (jstrTitle) env->DeleteLocalRef(jstrTitle);
    if (jstrText) env->DeleteLocalRef(jstrText);
    if (jstrButton1) env->DeleteLocalRef(jstrButton1);
    if (jstrButton2) env->DeleteLocalRef(jstrButton2);

    EXCEPTION_CHECK(env);
}

#include <mutex>
#include <deque>

// Commands from Java (MENU button, Tab...) arrive on the Android UI thread. RakNet is used by the
// game thread, so they are queued here and sent by Endless_FlushJavaCommands() from MainLoop.
static std::mutex g_javaCmdMutex;
static std::deque<std::string> g_javaCmdQueue;

void Endless_FlushJavaCommands()
{
    if (!pNetGame) return;
    std::deque<std::string> pending;
    {
        std::lock_guard<std::mutex> lock(g_javaCmdMutex);
        pending.swap(g_javaCmdQueue);
    }
    for (auto& cmd : pending) pNetGame->SendChatCommand((char*)cmd.c_str());
}

extern "C" JNIEXPORT void JNICALL Java_com_nvidia_devtech_NvEventQueueActivity_sendCommand(JNIEnv* pEnv, jobject thiz, jbyteArray str)
{
    if (!str) return;

    jboolean isCopy = true;
    jbyte* pMsg = pEnv->GetByteArrayElements(str, &isCopy);
    if (!pMsg) return;
    jsize length = pEnv->GetArrayLength(str);
    if (length > 255) length = 255;

    std::string szStr((char*)pMsg, length);
    pEnv->ReleaseByteArrayElements(str, pMsg, JNI_ABORT);

    std::lock_guard<std::mutex> lock(g_javaCmdMutex);
    if (g_javaCmdQueue.size() < 16) g_javaCmdQueue.push_back(szStr);
}
