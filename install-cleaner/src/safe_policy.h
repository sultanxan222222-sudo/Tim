#ifndef INSTALL_CLEANER_SAFE_POLICY_H
#define INSTALL_CLEANER_SAFE_POLICY_H

#include <stdbool.h>

#ifdef __cplusplus
extern "C" {
#endif

typedef enum {
    IC_KIND_UNKNOWN = 0,
    IC_KIND_DOWNLOADED_PKG,
    IC_KIND_INSTALLED_CONTENT,
    IC_KIND_SAVE_OR_PROFILE,
    IC_KIND_SYSTEM_DATABASE,
    IC_KIND_INSTALL_TEMP
} ic_item_kind;

enum {
    IC_EVIDENCE_NONE             = 0u,
    IC_EVIDENCE_FAILED_TXN       = 1u << 0,
    IC_EVIDENCE_NOT_REGISTERED   = 1u << 1,
    IC_EVIDENCE_OWNED_BY_TXN     = 1u << 2
};

typedef struct {
    const char *path;
    ic_item_kind kind;
    unsigned evidence;
    bool user_confirmed;
} ic_cleanup_item;

/* Returns true only for paths inside the explicitly permitted temporary roots. */
bool ic_path_is_temporary_root(const char *path);

/* Hard deny-list for data that must never be removed by this utility. */
bool ic_path_is_protected(const char *path);

/* Fail-closed policy: unknown, downloaded PKG, saves, installed content and
 * system databases are never eligible. All transaction evidence is required. */
bool ic_can_delete(const ic_cleanup_item *item);

#ifdef __cplusplus
}
#endif

#endif
