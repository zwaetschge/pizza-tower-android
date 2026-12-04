/*
 * pt_compat.c - Pizza Tower + FMOD Studio / fmod-gamemaker Win32 & UCRT/VCRUNTIME140 exports.
 */
#define _GNU_SOURCE
#include "w64.h"
#include <math.h>
#include <stdint.h>
#include <stdlib.h>
#include <string.h>

extern int es3_eh_throw(CPU *c, uint64_t ret_pc, uint64_t obj, uint64_t throw_info);

static void pt_ret0_(CPU *c) { RET(0); }
static void pt_ret1_(CPU *c) { RET(1); }
static void pt_retv_(CPU *c) { RETV(); }
static void pt_enotimpl_(CPU *c) { RET(0x80004001u); }

/* ---- UCRT / VCRUNTIME140 (used by fmod-gamemaker.dll) ---- */
static void crt_malloc_(CPU *c) { RET((uintptr_t)malloc((size_t)A(0))); }
static void crt_free_(CPU *c) { free(AP(0)); RETV(); }
static void crt_callnewh_(CPU *c) { RET(0); }
static void crt_memcpy_(CPU *c)
{
    void *dst = AP(0); const void *src = AP(1); size_t n = (size_t)A(2);
    if (dst && src && n) memmove(dst, src, n);
    RET((uintptr_t)dst);
}
static void crt_memset_(CPU *c)
{
    void *dst = AP(0); int v = AI(1); size_t n = (size_t)A(2);
    if (dst && n) memset(dst, v, n);
    RET((uintptr_t)dst);
}
static void crt_memcmp_(CPU *c)
{
    const void *a = AP(0), *b = AP(1); size_t n = (size_t)A(2);
    RET((int64_t)(n ? memcmp(a, b, n) : 0));
}
static void crt_ceilf_(CPU *c) { RETF(ceilf(AF(0))); }
static void crt_round_(CPU *c) { RETD(round(AD(0))); }

static void crt_initterm_(CPU *c)
{
    uint64_t p = A(0), end = A(1);
    for (; p < end; p += 8) {
        uint64_t fn = rd64(p);
        if (fn) w64_call(c, fn, 0);
    }
    RETV();
}
static void crt_initterm_e_(CPU *c)
{
    uint64_t p = A(0), end = A(1);
    for (; p < end; p += 8) {
        uint64_t fn = rd64(p);
        if (fn) {
            int r = (int)w64_call(c, fn, 0);
            if (r != 0) RET((uint32_t)r);
        }
    }
    RET(0);
}
static void crt_init_onexit_(CPU *c)
{
    if (A(0)) memset(AP(0), 0, 24);
    RET(0);
}
static void crt_cxx_throw_(CPU *c)
{
    uint64_t ret_pc = rd64(c->rsp);
    es3_eh_throw(c, ret_pc, A(0), A(1));
    w64_fatal(c, "unhandled C++ exception from VCRUNTIME140!_CxxThrowException");
}
static void crt_std_exc_copy_(CPU *c)
{
    uint64_t src = A(0), dst = A(1);
    if (src && dst) {
        uint64_t what = rd64(src);
        uint8_t dofree = rd8(src + 8);
        if (what && dofree) {
            char *dup = strdup((const char *)(uintptr_t)what);
            wr64(dst, (uintptr_t)dup);
            wr8(dst + 8, 1);
        } else {
            wr64(dst, what);
            wr8(dst + 8, 0);
        }
    }
    RETV();
}
static void crt_std_exc_destroy_(CPU *c)
{
    uint64_t p = A(0);
    if (p) {
        if (rd8(p + 8) && rd64(p)) free((void *)(uintptr_t)rd64(p));
        wr64(p, 0); wr8(p + 8, 0);
    }
    RETV();
}
static void crt_xlength_error_(CPU *c) { w64_fatal(c, "std::length_error: %s", A(0) ? AS(0) : "?"); }

/* ---- USER32 / ADVAPI32 / ole32 / WINMM / MSACM32 / MF ---- */
static void CallWindowProcW_(CPU *c)
{
    uint64_t proc = A(0);
    if (!proc || proc < 0x10000) RET(0);
    RET(w64_call(c, proc, 4, A(1), A(2), A(3), w64_arg(c, 4)));
}
static void wvsprintfA_(CPU *c)
{
    char *out = (char *)AP(0);
    const char *fmt = AS(1);
    w64_va va = { NULL, 0, A(2) };
    if (!out || !fmt) RET(0);
    int n = w64_vformat(out, 1024, fmt, &va);
    RET(n > 1023 ? 1023 : n);
}
static void RegEnumKeyExA_(CPU *c) { RET(259); } /* ERROR_NO_MORE_ITEMS */
static void RegQueryInfoKeyA_(CPU *c)
{
    for (int i = 4; i <= 10; i++) { uint64_t p = w64_arg(c, i); if (p) wr32(p, 0); }
    RET(0);
}
static void CLSIDFromString_(CPU *c)
{
    /* Parse "{xxxxxxxx-xxxx-xxxx-xxxx-xxxxxxxxxxxx}" into 16-byte GUID */
    uint64_t out = A(1);
    if (!A(0) || !out) RET(0x800401F3u); /* CO_E_CLASSSTRING */
    char *s = w16_to_utf8(AW(0), -1);
    unsigned d1, d2, d3, b[8];
    int ok = sscanf(s, "{%8x-%4x-%4x-%2x%2x-%2x%2x%2x%2x%2x%2x}",
                    &d1, &d2, &d3, &b[0], &b[1], &b[2], &b[3], &b[4], &b[5], &b[6], &b[7]) == 11;
    free(s);
    if (!ok) RET(0x800401F3u);
    wr32(out, d1); wr16(out + 4, (uint16_t)d2); wr16(out + 6, (uint16_t)d3);
    for (int i = 0; i < 8; i++) wr8(out + 8 + i, (uint8_t)b[i]);
    RET(0);
}
static void mciGetErrorStringA_(CPU *c)
{
    if (A(1) && AU(2)) snprintf((char *)AP(1), AU(2), "OK");
    RET(1);
}
static void acm_err_(CPU *c) { RET(512); } /* ACMERR_NOTPOSSIBLE */

static const w64_export_t pt_exports[] = {
    /* KERNEL32 */
    { "KERNEL32.dll", "SetPriorityClass", pt_ret1_ },
    /* ADVAPI32 */
    { "ADVAPI32.dll", "RegEnumKeyExA", RegEnumKeyExA_ },
    { "ADVAPI32.dll", "RegQueryInfoKeyA", RegQueryInfoKeyA_ },
    /* USER32 */
    { "USER32.dll", "CallWindowProcW", CallWindowProcW_ },
    { "USER32.dll", "wvsprintfA", wvsprintfA_ },
    /* WINMM */
    { "WINMM.dll", "mciGetErrorStringA", mciGetErrorStringA_ },
    /* ole32 / dwmapi */
    { "ole32.dll", "CLSIDFromString", CLSIDFromString_ },
    { "dwmapi.dll", "DwmExtendFrameIntoClientArea", pt_ret0_ },
    /* MSACM32 */
    { "MSACM32.dll", "acmFormatSuggest", acm_err_ },
    { "MSACM32.dll", "acmStreamOpen", acm_err_ },
    { "MSACM32.dll", "acmStreamClose", pt_ret0_ },
    { "MSACM32.dll", "acmStreamSize", acm_err_ },
    { "MSACM32.dll", "acmStreamPrepareHeader", acm_err_ },
    { "MSACM32.dll", "acmStreamUnprepareHeader", pt_ret0_ },
    { "MSACM32.dll", "acmStreamConvert", acm_err_ },
    /* MF.dll */
    { "MF.dll", "MFCreateAudioRendererActivate", pt_enotimpl_ },
    { "MF.dll", "MFCreateMediaSession", pt_enotimpl_ },
    { "MF.dll", "MFCreateSampleGrabberSinkActivate", pt_enotimpl_ },
    { "MF.dll", "MFCreateTopology", pt_enotimpl_ },
    { "MF.dll", "MFCreateTopologyNode", pt_enotimpl_ },
    { "MF.dll", "MFGetService", pt_enotimpl_ },
    /* VCRUNTIME140 / MSVCP140 */
    { "VCRUNTIME140.dll", "memcpy", crt_memcpy_ },
    { "VCRUNTIME140.dll", "memmove", crt_memcpy_ },
    { "VCRUNTIME140.dll", "memset", crt_memset_ },
    { "VCRUNTIME140.dll", "memcmp", crt_memcmp_ },
    { "VCRUNTIME140.dll", "_CxxThrowException", crt_cxx_throw_ },
    { "VCRUNTIME140.dll", "__C_specific_handler", pt_ret1_ },
    { "VCRUNTIME140.dll", "__std_exception_copy", crt_std_exc_copy_ },
    { "VCRUNTIME140.dll", "__std_exception_destroy", crt_std_exc_destroy_ },
    { "VCRUNTIME140.dll", "__std_type_info_destroy_list", pt_retv_ },
    { "VCRUNTIME140_1.dll", "__CxxFrameHandler4", pt_ret1_ },
    { "MSVCP140.dll", "?_Xlength_error@std@@YAXPEBD@Z", crt_xlength_error_ },
    /* UCRT api-ms-win-crt-* */
    { "api-ms-win-crt-heap-l1-1-0.dll", "malloc", crt_malloc_ },
    { "api-ms-win-crt-heap-l1-1-0.dll", "free", crt_free_ },
    { "api-ms-win-crt-heap-l1-1-0.dll", "_callnewh", crt_callnewh_ },
    { "api-ms-win-crt-math-l1-1-0.dll", "ceilf", crt_ceilf_ },
    { "api-ms-win-crt-math-l1-1-0.dll", "round", crt_round_ },
    { "api-ms-win-crt-runtime-l1-1-0.dll", "_initterm", crt_initterm_ },
    { "api-ms-win-crt-runtime-l1-1-0.dll", "_initterm_e", crt_initterm_e_ },
    { "api-ms-win-crt-runtime-l1-1-0.dll", "_initialize_onexit_table", crt_init_onexit_ },
    { "api-ms-win-crt-runtime-l1-1-0.dll", "_register_onexit_function", pt_ret0_ },
    { "api-ms-win-crt-runtime-l1-1-0.dll", "_execute_onexit_table", pt_ret0_ },
    { "api-ms-win-crt-runtime-l1-1-0.dll", "_crt_atexit", pt_ret0_ },
    { "api-ms-win-crt-runtime-l1-1-0.dll", "_cexit", pt_retv_ },
    { "api-ms-win-crt-runtime-l1-1-0.dll", "_configure_narrow_argv", pt_ret0_ },
    { "api-ms-win-crt-runtime-l1-1-0.dll", "_initialize_narrow_environment", pt_ret0_ },
    { "api-ms-win-crt-runtime-l1-1-0.dll", "_seh_filter_dll", pt_ret0_ },
    { "api-ms-win-crt-runtime-l1-1-0.dll", "_invalid_parameter_noinfo_noreturn", crt_xlength_error_ },
    { 0 }
};

__attribute__((constructor(102))) static void pt_compat_init(void) { w64_register(pt_exports); }
