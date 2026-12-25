/* PS4 stat layout compatibility.
 *
 * The PS4 kernel writes the FreeBSD stat layout with a 16-bit st_mode.
 * OpenOrbis' public struct stat uses a different field width, so using it
 * directly can misread fields such as st_size and timestamps.
 *
 * The OrbisKit project documented and verified this layout on PS4:
 * https://github.com/hiya1985/OrbisKit (MIT; see THIRD_PARTY_NOTICES.md).
 */
#ifndef IC_KSTAT_H
#define IC_KSTAT_H

#include <sys/stat.h>

#ifdef IC_USE_ORBIS_KSTAT
#include <stddef.h>
#include <stdint.h>

struct ic_timespec {
    int64_t tv_sec;
    int64_t tv_nsec;
};

struct ic_stat {
    uint32_t st_dev;
    uint32_t st_ino;
    uint16_t st_mode;
    uint16_t st_nlink;
    uint32_t st_uid;
    uint32_t st_gid;
    uint32_t st_rdev;
    struct ic_timespec st_atim;
    struct ic_timespec st_mtim;
    struct ic_timespec st_ctim;
    int64_t st_size;
    int64_t st_blocks;
    uint32_t st_blksize;
    uint32_t st_flags;
    uint32_t st_gen;
    int32_t st_lspare;
    struct ic_timespec st_birthtim;
    uint8_t pad[128];
};

typedef struct ic_stat ic_stat;

_Static_assert(offsetof(struct ic_stat, st_mode) == 8, "PS4 stat mode offset");
_Static_assert(offsetof(struct ic_stat, st_mtim) == 40, "PS4 stat mtime offset");
_Static_assert(offsetof(struct ic_stat, st_size) == 72, "PS4 stat size offset");
_Static_assert(sizeof(struct ic_stat) >= sizeof(struct stat), "PS4 stat buffer size");

static inline int ic_lstat(const char *path, struct ic_stat *st) {
    return lstat(path, (struct stat *)(void *)st);
}

#define IC_STAT_MTIME(st) ((st).st_mtim.tv_sec)
#else
typedef struct stat ic_stat;
static inline int ic_lstat(const char *path, ic_stat *st) {
    return lstat(path, st);
}
#define IC_STAT_MTIME(st) ((st).st_mtime)
#endif

#endif
