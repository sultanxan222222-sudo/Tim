#pragma once
#include <stddef.h>
#include <stdint.h>

#define II_ROOT_COUNT 3
#define II_PATH_MAX 1024

typedef enum {
    II_DIRECTORY = 0,
    II_FILE,
    II_SYMLINK,
    II_OTHER,
    II_ERROR
} IIType;

typedef struct {
    char path[II_PATH_MAX];
    uint64_t size_bytes;
    int64_t modified_time;
    unsigned depth;
    int type;
    int error;
} IIEntry;

int ii_start(void);
int ii_running(void);
void ii_cancel(void);
size_t ii_count(void);
int ii_get(size_t index, IIEntry *out);
void ii_summary(size_t *objects, uint64_t *bytes);
void ii_root_info(int index, int *rc, size_t *entries);
const char *ii_root_path(int index);
