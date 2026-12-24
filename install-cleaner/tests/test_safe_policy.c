#include "../src/safe_policy.h"

#include <assert.h>
#include <stdio.h>

static ic_cleanup_item item(const char *path, ic_item_kind kind,
                            unsigned evidence, bool confirmed) {
    ic_cleanup_item v;
    v.path = path;
    v.kind = kind;
    v.evidence = evidence;
    v.user_confirmed = confirmed;
    return v;
}

int main(void) {
    const unsigned all = IC_EVIDENCE_FAILED_TXN |
                         IC_EVIDENCE_NOT_REGISTERED |
                         IC_EVIDENCE_OWNED_BY_TXN;

    assert(ic_path_is_temporary_root("/user/temp/job-123"));
    assert(ic_path_is_temporary_root("/user/app_tmp/cache-x"));
    assert(ic_path_is_temporary_root("/user/download/CUSA00001"));
    assert(!ic_path_is_temporary_root("/user/home/ saves"));
    assert(!ic_path_is_temporary_root("/user/temp/../home"));

    assert(ic_path_is_protected("/user/home/00000001/savedata"));
    assert(ic_path_is_protected("/user/app/CUSA00001"));
    assert(ic_path_is_protected("/user/patch/CUSA00001"));
    assert(ic_path_is_protected("/system_data/app.db"));
    assert(ic_path_is_protected("/user/download/game.pkg"));

    assert(!ic_can_delete(NULL));
    assert(!ic_can_delete(&(ic_cleanup_item){"/user/temp/x", IC_KIND_INSTALL_TEMP, all, false}));
    assert(!ic_can_delete(&(ic_cleanup_item){"/user/download/game.pkg", IC_KIND_INSTALL_TEMP, all, true}));
    assert(!ic_can_delete(&(ic_cleanup_item){"/user/home/save", IC_KIND_INSTALL_TEMP, all, true}));
    assert(!ic_can_delete(&(ic_cleanup_item){"/user/temp/x", IC_KIND_DOWNLOADED_PKG, all, true}));
    assert(!ic_can_delete(&(ic_cleanup_item){"/user/temp/x", IC_KIND_INSTALL_TEMP, IC_EVIDENCE_FAILED_TXN, true}));

    assert(ic_can_delete(&(ic_cleanup_item){"/user/temp/txn-123/partial.bin",
        IC_KIND_INSTALL_TEMP, all, true}));

    puts("PS4 Install Cleaner safety policy: PASS");
    return 0;
}
