//
// Created by Bkuzn on 20.10.2025.
//
#pragma once

#include <string>

struct Bkuzn
{
    std::string szHost = "178.130.53.99";
    int iPort = 1477;
};

inline Bkuzn GetBkuzn()
{
    Bkuzn config;
    return config;
}