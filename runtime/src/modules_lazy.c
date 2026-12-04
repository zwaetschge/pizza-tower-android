/*
 * modules_lazy.c - Clean-room module layout table for Pizza Tower Lazy JIT builds.
 * Loads PizzaTower.exe plus FMOD Core, FMOD Studio, and fmod-gamemaker from the user's PC copy.
 */
#ifdef W64_LAZY_JIT
#include "w64_gen.h"

static const uint32_t k_zero_disp = 0;

const w64_modspec_t w64_modspecs[] = {
    { "PizzaTower",     "PizzaTower.exe",     0x140000000ull, NULL, &k_zero_disp, NULL, 0 },
    { "fmod",           "fmod.dll",           0x180000000ull, NULL, &k_zero_disp, NULL, 0 },
    { "fmodstudio",     "fmodstudio.dll",     0x180400000ull, NULL, &k_zero_disp, NULL, 0 },
    { "fmod-gamemaker", "fmod-gamemaker.dll", 0x180600000ull, NULL, &k_zero_disp, NULL, 0 },
};

const int w64_nmodspecs = (int)(sizeof(w64_modspecs) / sizeof(w64_modspecs[0]));
#endif /* W64_LAZY_JIT */
