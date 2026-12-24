#define _XOPEN_SOURCE 700
#include "../src/scanner.h"

#include <assert.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <unistd.h>
#include <sys/stat.h>

typedef struct {
    size_t count;
    size_t pkg_count;
    size_t symlink_count;
    size_t file_count;
} scan_stats;

static int collect(const ic_scan_entry *entry, void *userdata) {
    scan_stats *stats = (scan_stats *)userdata;
    ++stats->count;
    if (entry->type == IC_SCAN_PKG_FILE) ++stats->pkg_count;
    if (entry->type == IC_SCAN_SYMLINK) ++stats->symlink_count;
    if (entry->type == IC_SCAN_FILE) ++stats->file_count;
    return 1;
}

int main(void) {
    char root[] = "/tmp/ic-scan-XXXXXX";
    char path[IC_SCAN_PATH_MAX];
    char nested[IC_SCAN_PATH_MAX];
    char pkg[IC_SCAN_PATH_MAX];
    char linkpath[IC_SCAN_PATH_MAX];
    FILE *f;
    scan_stats stats = {0, 0, 0, 0};
    size_t seen = 0;

    assert(mkdtemp(root) != NULL);
    snprintf(nested, sizeof(nested), "%s/sub", root);
    assert(mkdir(nested, 0700) == 0);
    snprintf(path, sizeof(path), "%s/sub/partial.bin", root);
    f = fopen(path, "wb"); assert(f != NULL); fputs("partial", f); fclose(f);
    snprintf(pkg, sizeof(pkg), "%s/game.pkg", root);
    f = fopen(pkg, "wb"); assert(f != NULL); fputs("download", f); fclose(f);
    snprintf(linkpath, sizeof(linkpath), "%s/link", root);
    assert(symlink(nested, linkpath) == 0);

    assert(ic_scan_tree(root, 4, collect, &stats, &seen) == 0);
    assert(seen == stats.count);
    assert(stats.pkg_count == 1);
    assert(stats.file_count == 1);
    assert(stats.symlink_count == 1);

    unlink(linkpath); unlink(pkg); unlink(path); rmdir(nested); rmdir(root);
    puts("PS4 Install Cleaner scanner tests: PASS");
    return 0;
}
