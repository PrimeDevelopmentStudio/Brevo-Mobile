#include "../../main.h"
#include "../gui.h"
#include "../../game/game.h"
#include "../../net/netgame.h"
#include "../../net/localplayer.h"
#include "../../net/netgame.h"

extern UI* pUI;
extern CNetGame* pNetGame;
extern CGame *pGame;

bool bNeedEnterVehicle = false;
bool OpenButton = false;
int Tab = 0;

// Глобальные флаги для состояния кнопок
bool g_bShootPressed = false;
bool g_bAimPressed = false;

ButtonPanel::ButtonPanel()
        : Layout(Orientation::HORIZONTAL)
{
    m_bAlt = new CButton("ALT", UISettings::fontSize());
    m_bToggle = new OButton(">>", UISettings::fontSize());
    m_bClose = new CButton("<<", UISettings::fontSize());
    m_bEsc = new CButton("ESC", UISettings::fontSize());
    m_bTab = new CButton("TAB", UISettings::fontSize());
    m_bH = new CButton("H", UISettings::fontSize());
    m_bY = new CButton("Y", UISettings::fontSize());
    m_bN = new CButton("N", UISettings::fontSize());
    m_bF = new CButton("F", UISettings::fontSize());
    m_bP = new CButton("+", UISettings::fontSize());
    m_bG = new CButton("G", UISettings::fontSize());
    m_bFOOD = new CButton("FOOD", UISettings::fontSize());
    m_bGPS = new CButton("GPS", UISettings::fontSize());
    m_bD = new CButton("D", UISettings::fontSize());
    m_bUSE = new CButton("USE", UISettings::fontSize());
    m_b2 = new CButton("2", UISettings::fontSize());

    // ========== НОВЫЕ КНОПКИ ДЛЯ СТРЕЛЬБЫ И ПРИЦЕЛА ==========
    m_bShoot = new CButton("🔫", UISettings::fontSize());
    m_bAim = new CButton("🎯", UISettings::fontSize());

    // ========== КОЛБЭК ДЛЯ СТРЕЛЬБЫ ==========
    m_bShoot->setCallback([this]() {
        __android_log_print(ANDROID_LOG_DEBUG, "BUTTON", "Shoot button toggled");
        // Переключаем состояние стрельбы
        g_bShootPressed = !g_bShootPressed;
        if (g_bShootPressed) {
            LocalPlayerKeys.bKeys[ePadKeys::KEY_FIRE] = true;
        } else {
            LocalPlayerKeys.bKeys[ePadKeys::KEY_FIRE] = false;
        }
    });

    // ========== КОЛБЭК ДЛЯ ПРИЦЕЛА ==========
    m_bAim->setCallback([this]() {
        __android_log_print(ANDROID_LOG_DEBUG, "BUTTON", "Aim button toggled");
        // Переключаем состояние прицела
        g_bAimPressed = !g_bAimPressed;
        if (g_bAimPressed) {
            LocalPlayerKeys.bKeys[ePadKeys::KEY_ACTION] = true;
        } else {
            LocalPlayerKeys.bKeys[ePadKeys::KEY_ACTION] = false;
        }
    });
    // =========================================

    m_bTab->setCallback([this]()
                        {
                            if (Tab == 0) {
                                if (pUI) {
                                    pUI->playertablist()->show();
                                    Tab = 1;
                                }
                            }
                            else {
                                Tab = 0;
                            }
                        });

    m_bToggle->setCallback([this]() {
        OpenButton = !OpenButton;
        m_bToggle->setCaption(OpenButton ? "<<" : ">>");


        if(m_bH) m_bH->setVisible(OpenButton);
        if(m_bN) m_bN->setVisible(OpenButton);
        if(m_bG) m_bG->setVisible(OpenButton);
        if(m_bY) m_bY->setVisible(OpenButton);
        if(m_bF) m_bF->setVisible(OpenButton);

        // Добавляем новые кнопки в управление видимостью
        if(m_bShoot) m_bShoot->setVisible(OpenButton);
        if(m_bAim) m_bAim->setVisible(OpenButton);

        if(m_bEsc) m_bEsc->setVisible(false);
        if(m_b2) m_b2->setVisible(false);

        this->performLayout();
    });

    m_bEsc->setCallback([this]() {
        if (pNetGame && m_bEsc->visible()) {
            CTextDrawPool* pTextDrawPool = pNetGame->GetTextDrawPool();
            if (pTextDrawPool) {
                pTextDrawPool->SetSelectState(false, 0);
            }
        }
    });

    m_bAlt->setCallback([this]() {
        if(m_bAlt->visible())
            LocalPlayerKeys.bKeys[ePadKeys::KEY_WALK] = true;
        else
            LocalPlayerKeys.bKeys[ePadKeys::KEY_WALK] = false;
    });

    m_bH->setCallback([this]() {
        if(m_bH->visible())
            LocalPlayerKeys.bKeys[ePadKeys::KEY_CTRL_BACK] = true;
        else
            LocalPlayerKeys.bKeys[ePadKeys::KEY_CTRL_BACK] = false;
    });

    m_bY->setCallback([this]() {
        if(m_bY->visible())
            LocalPlayerKeys.bKeys[ePadKeys::KEY_YES] = true;
        else
            LocalPlayerKeys.bKeys[ePadKeys::KEY_YES] = false;
    });

    m_bN->setCallback([this]() {
        if(m_bN->visible())
            LocalPlayerKeys.bKeys[ePadKeys::KEY_NO] = true;
        else
            LocalPlayerKeys.bKeys[ePadKeys::KEY_NO] = false;
    });

    m_bF->setCallback([this]() {
        if(m_bF->visible())
            LocalPlayerKeys.bKeys[ePadKeys::KEY_SECONDARY_ATTACK] = true;
        else
            LocalPlayerKeys.bKeys[ePadKeys::KEY_SECONDARY_ATTACK] = false;
    });

    m_bP->setCallback([this]() {
        if(m_bP->visible())
            LocalPlayerKeys.bKeys[ePadKeys::KEY_SUBMISSION] = true;
        else
            LocalPlayerKeys.bKeys[ePadKeys::KEY_SUBMISSION] = false;
    });

    m_bG->setCallback([this]() {
        if(m_bG->visible())
            bNeedEnterVehicle = true;
    });

    m_bFOOD->setCallback([]() {
        // pGame->FindPlayerPed()->SetCuffedOrCarry(1, 0);
        // pGame->FindPlayerPed()->ProcessCuffAndCarry();
    });

    m_bGPS->setCallback([]() {
        if (pNetGame) pNetGame->SendChatCommand("/gps");
    });

    m_bD->setCallback([]() {
        LocalPlayerKeys.bKeys[ePadKeys::KEY_SUBMISSION] = true;
    });

    m_bUSE->setCallback([]() {
        LocalPlayerKeys.bKeys[ePadKeys::KEY_ANALOG_LEFT] = true;
    });

    m_b2->setCallback([this]() {
        if(m_b2->visible())
            LocalPlayerKeys.bKeys[ePadKeys::KEY_SUBMISSION] = true;
    });

    // Keep TAB and ALT visible in both states
    m_bTab->setAlwaysVisible(true);
    m_bAlt->setAlwaysVisible(true);

    m_bEsc->setVisible(false);
    m_bH->setVisible(false);
    m_bF->setVisible(false);
    m_bY->setVisible(false);
    m_bN->setVisible(false);
    m_bG->setVisible(false);
    m_b2->setVisible(false);

    // Новые кнопки видимы при открытой панели
    m_bShoot->setVisible(false);
    m_bAim->setVisible(false);

    this->addChild(m_bTab);
    this->addChild(m_bAlt);
    this->addChild(m_bToggle);

    this->addChild(m_bH);
    this->addChild(m_bN);
    this->addChild(m_bG);
    this->addChild(m_bY);
    this->addChild(m_bF);

    // Добавляем новые кнопки
    this->addChild(m_bShoot);
    this->addChild(m_bAim);

    this->addChild(m_bEsc);
    //if (Server == 10) this->addChild(m_bP);
    //if (Server == 24) this->addChild(m_bD);
    //if (Server == 24) this->addChild(m_bUSE);
    //this->addChild(m_bFOOD);
    //if (Server == 21) this->addChild(m_bGPS);
    this->addChild(m_b2);
}