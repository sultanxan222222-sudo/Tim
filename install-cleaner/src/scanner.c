#define _POSIX_C_SOURCE 200809L
#include "scanner.h"

#include <dirent.h>
#include <errno.h>
#include <stdio.h>
#include <string.h>
#include <sys/stat.h>

static int is_pkg_name(const char *name) {
    size_t n;
    if (!name) return 0;
    n = strlen(name);
    if (n < 4) return 0;
    return (strcmp(name + n - 4, ".pkg") == 0) ||
           (strcmp(name + n - 4, ".PKG") == 0);
}

static int scan_dir(const char *dir, unsigned depth, unsigned max_depth,
                    ic_scan_callback callback, void *userdata,
                    size_t *seen) {
    DIR *handle = opendir(dir);
    struct dirent *de;
    if (!handle) return errno ? errno : 1;

    while ((de = readdir(handle)) != NULL) {
        char full[IC_SCAN_PATH_MAX];
        struct stat st;
        ic_scan_entry entry;
        size_t len;

        if (strcmp(de->d_name, ".") == 0 || strcmp(de->d_name, "..") == 0)
            continue;

        len = strlen(dir);
        if (len + 1 + strlen(de->d_name) + 1 > sizeof(full)) continue;
        memcpy(full, dir, len);
        if (len && dir[len - 1] != '/') full[len++] = '/';
        strcpy(full + len, de->d_name);

        if (lstat(full, &st) != 0) continue;

        memset(&entry, 0, sizeof(entry));
        strncpy(entry.path, full, sizeof(entry.path) - 1);
        entry.size_bytes = S_ISREG(st.st_mode) ? (uint64_t)st.st_size : 0;
        entry.modified_time = (int64_t)st.st_mtime;
        entry.depth = depth + 1;

        if (S_ISLNK(st.st_mode)) entry.type = IC_SCAN_SYMLINK;
        else if (S_ISDIR(st.st_mode)) entry.type = IC_SCAN_DIRECTORY;
        else if (S_ISREG(st.st_mode))
            entry.type = is_pkg_name(de->d_name) ? IC_SCAN_PKG_FILE : IC_SCAN_FILE;
        else entry.type = IC_SCAN_OTHER;

        ++(*seen);
        if (callback && !callback(&entry, userdata)) {
            closedir(handle);
            return 0;
        }

        /* Do not follow symlinks. Stop at caller-supplied depth limit. */
        if (entry.type == IC_SCAN_DIRECTORY && depth < max_depth) {
            int rc = scan_dir(full, depth + 1, max_depth,
                              callback, userdata, seen);
            if (rc != 0) {
                closedir(handle);
                return rc;
            }
        }
    }

    closedir(handle);
    return 0;
}

int ic_scan_tree(const char *root, unsigned max_depth,
                 ic_scan_callback callback, void *userdata,
                 size_t *entries_seen) {
    struct stat st;
    size_t seen = 0;
    int rc;

    if (entries_seen) *entries_seen = 0;
    if (!root || root[0] != '/' || !callback) return EINVAL;
    if (max_depth > 16) return EINVAL;
    if (lstat(root, &st) != 0) return errno;
    if (!S_ISDIR(st.st_mode) || S_ISLNK(st.st_mode)) return ENOTDIR;

    rc = scan_dir(root, 0, max_depth, callback, userdata, &seen);
    if (entries_seen) *entries_seen = seen;
    return rc;
}
