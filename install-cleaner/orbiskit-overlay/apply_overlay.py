#!/usr/bin/env python3
"""Apply the PS4 Install Cleaner overlay to the pinned OrbisKit submodule."""
from pathlib import Path
import shutil

ROOT = Path(__file__).resolve().parents[1]
UPSTREAM = ROOT / "vendor" / "OrbisKit"
SRC = UPSTREAM / "src"
OVERLAY = ROOT / "orbiskit-overlay"

for name in ("install_inventory.c", "install_inventory.h"):
    shutil.copy2(OVERLAY / name, SRC / name)

# OpenOrbis exposes a larger userspace struct stat than the PS4 kernel layout.
# Keep OrbisKit's verified offsets but reserve enough tail space for libc writes.
kstat = SRC / "kstat.h"
kstat_text = kstat.read_text(encoding="utf-8")
if kstat_text.count("uint8_t    pad[16];") != 1:
    raise SystemExit("Unexpected OrbisKit kstat.h layout; refusing an unsafe blind patch")
kstat.write_text(kstat_text.replace("uint8_t    pad[16];", "uint8_t    pad[128];", 1), encoding="utf-8")

main = SRC / "main.c"
text = main.read_text(encoding="utf-8")

def replace_once(old: str, new: str, label: str) -> None:
    global text
    count = text.count(old)
    if count != 1:
        raise SystemExit(f"Overlay mismatch for {label}: expected 1 occurrence, found {count}")
    text = text.replace(old, new, 1)

replace_once('#include "leftovers.h"\n', '#include "leftovers.h"\n#include "install_inventory.h"\n', "inventory include")
replace_once('TOOL_START_HOME, TOOL_WEB_AUTO, TOOL_THEME, TOOL_DUAL,\n    TOOL_COUNT',
             'TOOL_START_HOME, TOOL_WEB_AUTO, TOOL_THEME, TOOL_DUAL,\n    TOOL_INSTALL_INVENTORY, /* appended: preserve existing saved tool IDs */\n    TOOL_COUNT',
             "tool enum")
replace_once('TOOL_LEFTOVERS, TOOL_MUSIC, TOOL_SYNC_CAPTURES',
             'TOOL_INSTALL_INVENTORY, TOOL_MUSIC, TOOL_SYNC_CAPTURES',
             "tools list")
replace_once('static int lo_view;           /* leftover-package list open (Tools) */',
             'static int lo_view;           /* leftover-package list open (Tools) */\nstatic int inventory_view;\nstatic int inventory_sel, inventory_scroll;',
             "inventory view state")
replace_once('case TOOL_LEFTOVERS:     return "Find leftovers (installed .pkg files)";',
             'case TOOL_LEFTOVERS:     return "Legacy PKG cleanup (disabled)";\n    case TOOL_INSTALL_INVENTORY: return "Installation inventory (read-only)";',
             "tool name")
replace_once('case TOOL_LEFTOVERS:     return "Finds .pkg files in /data and on USB whose game, update or DLC is already installed.";',
             'case TOOL_LEFTOVERS:     return "Disabled: PKG files are protected by Install Cleaner.";\n    case TOOL_INSTALL_INVENTORY: return "Read-only inventory of /user/temp, /app_tmp and BGFT task records plus shallow Title-ID listings in /user/app, /user/appmeta and /user/patch. Game payloads are never traversed. No files are deleted.";',
             "tool description")
replace_once('''    case TOOL_LEFTOVERS:
        tab = TAB_TOOLS;
        lo_view = 1;
        if (!lo_running()) { lo_sel = lo_scroll = 0; lo_start(); }
        break;
    case TOOL_MUSIC:''',
'''    case TOOL_LEFTOVERS:
        toast(C_RED, "Legacy PKG cleanup is disabled; PKG files are protected.");
        break;
    case TOOL_INSTALL_INVENTORY:
        tab = TAB_TOOLS;
        inventory_view = 1;
        if (!ii_running()) { inventory_sel = inventory_scroll = 0; ii_start(); }
        break;
    case TOOL_MUSIC:''',
"open inventory tool")
insert = r'''
/* ---------- installation inventory (read-only) ---------- */
static const char *inventory_type_name(int type)
{
    switch (type) {
    case II_DIRECTORY: return "DIR";
    case II_FILE: return "FILE";
    case II_SYMLINK: return "LINK";
    case II_OTHER: return "OTHER";
    case II_ERROR: return "ERROR";
    }
    return "?";
}

static void input_install_inventory(void)
{
    size_t n = ii_count();
    if (ii_running()) {
        if (pad_pressed(BTN_CIRCLE)) ii_cancel();
        return;
    }
    if (n) list_nav(&inventory_sel, (int)n);
    fix_scroll(&inventory_sel, &inventory_scroll, (int)n, LIST_ROWS - 2);
    if (pad_pressed(BTN_CIRCLE)) { inventory_view = 0; return; }
    if (pad_pressed(BTN_TRIANGLE)) {
        inventory_sel = inventory_scroll = 0;
        if (ii_start() != 0) toast(C_RED, "Inventory scan is already running");
    }
}

static void draw_install_inventory(void)
{
    char buf[512], sizebuf[48], datebuf[40];
    size_t objects = 0;
    size_t visible = ii_count();
    uint64_t bytes = 0;
    int i;
    ii_summary(&objects, &bytes);
    gfx_text(MX, PATH_Y - 4, "Installation inventory - read-only; no deletion", C_ACCENT, 0);
    int top = PATH_Y + 42;
    gfx_rect(MX, top - 10, SCREEN_W - 2 * MX, 2, C_LINE);

    for (i = 0; i < II_ROOT_COUNT; ++i) {
        int rc = 0;
        size_t entries = 0;
        ii_root_info(i, &rc, &entries);
        snprintf(buf, sizeof buf, "%s  %s  ERR %d  ENTRIES %d",
                 ii_root_path(i), rc == EINPROGRESS ? "WAIT" : (rc == 0 ? "OK" : "ERR"), rc, (int)entries);
        gfx_text(MX + 12 + (i % 3) * 600, top + 2 + (i / 3) * 30,
                 buf, rc == 0 ? C_GREEN : C_DIM, 820);
    }

    snprintf(buf, sizeof buf, "OBJECTS %d  SHOWN %d  TOTAL FILE SIZE %llu BYTES  CLEAN LOCKED - OWNERSHIP NOT VERIFIED",
             (int)objects, (int)visible, (unsigned long long)bytes);
    gfx_text(MX + 12, top + 68, buf, C_TEXT, SCREEN_W - 2 * MX - 24);

    if (ii_running()) {
        gfx_text(MX + 20, top + 112, "Scanning temporary areas, BGFT tasks and game ID folders...", C_ACCENT, 0);
        draw_footer("[O] Cancel scan");
        return;
    }
    if (!visible) gfx_text(MX + 20, top + 112, "No entries found in the available roots.", C_DIM, 0);

    for (int r = 0; r < LIST_ROWS - 5; ++r) {
        int index = inventory_scroll + r;
        IIEntry e;
        int y = top + 112 + r * 48;
        if (index >= (int)visible) break;
        if (!ii_get((size_t)index, &e)) continue;
        fmt_size(sizebuf, sizeof sizebuf, e.size_bytes);
        datebuf[0] = 0;
        if (e.modified_time > 0) {
            time_t when = (time_t)e.modified_time;
            struct tm *tmv = localtime(&when);
            if (tmv) strftime(datebuf, sizeof datebuf, "%Y-%m-%d %H:%M", tmv);
        }
        if (index == inventory_sel) gfx_rect(MX + 4, y - 5, SCREEN_W - 2 * MX - 8, 44, C_SEL);
        if (e.type == II_ERROR)
            snprintf(buf, sizeof buf, "%-5s  ERR %d  %s", inventory_type_name(e.type), e.error, e.path);
        else
            snprintf(buf, sizeof buf, "%-5s  %12llu B (%s)  %s  %s",
                     inventory_type_name(e.type), (unsigned long long)e.size_bytes,
                     sizebuf, datebuf, e.path);
        gfx_text(MX + 18, y + 4, buf, e.type == II_ERROR ? C_RED : C_TEXT,
                 SCREEN_W - 2 * MX - 36);
    }
    draw_footer("[UP/DOWN] Select  [TRIANGLE] Rescan  [O] Back  |  CLEAN remains locked until ownership is proven");
}

'''
marker='static void handle_input(void)\n{'
replace_once(marker, insert + marker, "inventory view functions")
replace_once('''    if (tab == TAB_TOOLS && lo_view) {
        /* tabs can't change while the scan list is open: the list owns L1/R1-free controls */
        input_leftovers();
        return;
    }
''',
'''    if (tab == TAB_TOOLS && lo_view) {
        /* tabs can't change while the scan list is open: the list owns L1/R1-free controls */
        input_leftovers();
        return;
    }
    if (tab == TAB_TOOLS && inventory_view) {
        input_install_inventory();
        return;
    }
''',
"inventory input routing")
replace_once('''    case TAB_TOOLS:
        if (lo_view) draw_leftovers();
        else draw_list(tools_items, NITEMS(tools_items), PAGE_TOOLS, "Tools");
        break;''',
'''    case TAB_TOOLS:
        if (lo_view) draw_leftovers();
        else if (inventory_view) draw_install_inventory();
        else draw_list(tools_items, NITEMS(tools_items), PAGE_TOOLS, "Tools");
        break;''',
"inventory drawing")
replace_once('dlog("OrbisKit " APP_VERSION " starting");',
             'dlog("PS4 Install Cleaner " APP_VERSION " starting");',
             "startup branding")
text = text.replace('OrbisKit: video init failed', 'PS4 Install Cleaner: video init failed')
text = text.replace('notify("OrbisKit " APP_VERSION " loaded', 'notify("PS4 Install Cleaner " APP_VERSION " loaded')

main.write_text(text, encoding="utf-8")
print("OrbisKit overlay applied and source invariants checked.")
