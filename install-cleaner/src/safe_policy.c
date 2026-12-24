#include "safe_policy.h"

#include <stddef.h>
#include <string.h>

static bool has_prefix_component(const char *path, const char *root) {
    size_t n;
    if (!path || !root || path[0] != '/' || root[0] != '/') return false;
    n = strlen(root);
    if (strncmp(path, root, n) != 0) return false;
    return path[n] == '\0' || path[n] == '/';
}

static bool contains_parent_component(const char *path) {
    const char *p;
    if (!path) return true;
    p = path;
    while ((p = strstr(p, "..")) != NULL) {
        bool left = (p == path) || p[-1] == '/';
        bool right = p[2] == '\0' || p[2] == '/';
        if (left && right) return true;
        p += 2;
    }
    return false;
}

bool ic_path_is_temporary_root(const char *path) {
    if (!path || contains_parent_component(path)) return false;

    /* Download storage is scan-only: downloaded-but-uninstalled PKGs and
       NULL_store payloads must not be mistaken for failed-install residue. */
    return has_prefix_component(path, "/user/temp") ||
           has_prefix_component(path, "/user/app_tmp");
}

bool ic_path_is_protected(const char *path) {
    static const char *const protected_roots[] = {
        "/user/home",       /* saves, profiles and user data */
        "/user/app",        /* installed applications */
        "/user/patch",      /* installed updates */
        "/user/download",   /* downloads and not-yet-installed packages */
        "/system",
        "/system_ex",
        "/system_data",
        "/system_data/priv",
        "/data/app",
        "/data/user",
        "/data/system",
        "/mnt"
    };
    size_t i;

    if (!path || contains_parent_component(path)) return true;

    {
        size_t n = strlen(path);
        if (n >= 4 && strcmp(path + n - 4, ".pkg") == 0) return true;
        if (n >= 4 && strcmp(path + n - 4, ".PKG") == 0) return true;
    }

    for (i = 0; i < sizeof(protected_roots) / sizeof(protected_roots[0]); ++i) {
        if (has_prefix_component(path, protected_roots[i])) return true;
    }
    return false;
}

bool ic_can_delete(const ic_cleanup_item *item) {
    const unsigned required = IC_EVIDENCE_FAILED_TXN |
                              IC_EVIDENCE_NOT_REGISTERED |
                              IC_EVIDENCE_OWNED_BY_TXN;

    if (!item || !item->path) return false;
    if (!item->user_confirmed) return false;
    if (item->kind != IC_KIND_INSTALL_TEMP) return false;
    if (!ic_path_is_temporary_root(item->path)) return false;
    if (ic_path_is_protected(item->path)) return false;
    if ((item->evidence & required) != required) return false;
    return true;
}
