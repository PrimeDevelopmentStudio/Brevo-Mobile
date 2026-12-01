//
// Created by kuzia15 on 14.07.2025.
//

#include "MobileSettings.h"
#include "patch.h"

void CMobileSettings::InjectHooks() {
    CHook::Write(g_libGTASA + (VER_x32 ? 0x00679A3C : 0x851498), &ms_MobileSettings);
}

// ------------------------------------------------------------------ BrevoMobile graphics presets
// The game keeps its settings in CMobileSettings::ms_MobileSettings (see InjectHooks), so
// writing a value here is the same as moving the slider in the GTA settings menu.
#include <jni.h>

static void BrevoMobileSetPart(eMobileSettings id, float part)
{
    MobileSettings& m = CMobileSettings::ms_MobileSettings[id];
    if (m.max <= m.min) return;               // not loaded yet
    if (part < 0.f) part = 0.f;
    if (part > 1.f) part = 1.f;
    m.value = m.min + (int32)((float)(m.max - m.min) * part + 0.5f);
}

// level: 0 low, 1 medium, 2 high, 3 ultra
extern "C" JNIEXPORT void JNICALL
Java_com_razxmobile_game_ui_Hud_nativeGraphics(JNIEnv* env, jobject thiz, jint level)
{
    static const float visuals[4]     = { 0.0f, 0.5f, 1.0f, 1.0f };
    static const float drawDist[4]    = { 0.3f, 0.6f, 0.85f, 1.0f };
    static const float shadows[4]     = { 0.0f, 0.5f, 1.0f, 1.0f };
    static const float reflections[4] = { 0.0f, 0.0f, 1.0f, 1.0f };
    static const float resolution[4]  = { 0.5f, 0.75f, 1.0f, 1.0f };
    if (level < 0) level = 0;
    if (level > 3) level = 3;
    // Only settings the game reads every frame are changed while playing.
    // Visual quality and resolution rebuild render targets: changing them during the game
    // could close it, so they stay as set in the GTA settings menu.
    (void)visuals; (void)resolution;
    BrevoMobileSetPart(MS_DrawDistance, drawDist[level]);
    BrevoMobileSetPart(MS_Shadows, shadows[level]);
    BrevoMobileSetPart(MS_CarReflections, reflections[level]);
}
