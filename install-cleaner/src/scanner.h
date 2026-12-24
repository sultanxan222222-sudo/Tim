#ifndef INSTALL_CLEANER_SCANNER_H
#define INSTALL_CLEANER_SCANNER_H

#include <stddef.h>
#include <stdint.h>
#include <time.h>

#ifdef __cplusplus
extern "C" {
#endif

#define IC_SCAN_PATH_MAX 1024

typedef enum {
    IC_SCAN_DIRECTORY = 0,
    IC_SCAN_FILE,
    IC_SCAN_PKG_FILE,
    IC_SCAN_SYMLINK,
    IC_SCAN_OTHER
} ic_scan_entry_type;

typedef struct {
    char path[IC_SCAN_PATH_MAX];
    ic_scan_entry_type type;
    uint64_t size_bytes;
    int64_t modified_time;
    unsigned depth;
} ic_scan_entry;

/* Callback returns non-zero to continue, zero to stop the scan. */
typedef int (*ic_scan_callback)(const ic_scan_entry *entry, void *userdata);

/* Read-only recursive inventory. Never follows symlinks and never deletes.
 * max_depth=0 scans only direct children; practical app limit should be <= 8. */
int ic_scan_tree(const char *root, unsigned max_depth,
                 ic_scan_callback callback, void *userdata,
                 size_t *entries_seen);

#ifdef __cplusplus
}
#endif

#endif
