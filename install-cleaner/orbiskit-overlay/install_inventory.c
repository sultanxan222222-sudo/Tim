#define _POSIX_C_SOURCE 200809L
#include "install_inventory.h"

#include <dirent.h>
#include <errno.h>
#include <pthread.h>
#include <stdio.h>
#include <string.h>
#include <sys/stat.h>
#include <unistd.h>

#include "fsops.h"
#include "kstat.h"

#define II_MAX_ROWS 1024
#define II_MAX_DEPTH 8

static const char *const roots[II_ROOT_COUNT] = {
    "/user/temp",
    "/app_tmp",
    "/user/bgft/task",
    "/user/app",
    "/user/appmeta",
    "/user/patch"
};

static IIEntry rows[II_MAX_ROWS];
static size_t row_count;
static size_t total_objects;
static uint64_t total_bytes;
static size_t root_entries[II_ROOT_COUNT];
static int root_rc[II_ROOT_COUNT];
static volatile int running;
static volatile int cancel_requested;
static pthread_mutex_t inventory_lock = PTHREAD_MUTEX_INITIALIZER;

static void add_entry(const char *path, int type, uint64_t size,
                      int64_t modified, unsigned depth, int error)
{
    pthread_mutex_lock(&inventory_lock);
    total_objects++;
    if (type == II_FILE) total_bytes += size;
    if (row_count < II_MAX_ROWS) {
        IIEntry *e = &rows[row_count++];
        memset(e, 0, sizeof(*e));
        snprintf(e->path, sizeof(e->path), "%s", path);
        e->type = type;
        e->size_bytes = size;
        e->modified_time = modified;
        e->depth = depth;
        e->error = error;
    }
    pthread_mutex_unlock(&inventory_lock);
}

static int scan_dir(const char *dir, unsigned depth, int root_index)
{
    DIR *d;
    struct dirent *de;
    d = opendir(dir);
    if (!d) return errno ? errno : EIO;

    while (!cancel_requested && (de = readdir(d)) != NULL) {
        char full[II_PATH_MAX];
        size_t dl, nl;
        struct kstat st;
        int stat_rc;

        if (!strcmp(de->d_name, ".") || !strcmp(de->d_name, ".."))
            continue;

        dl = strlen(dir);
        nl = strlen(de->d_name);
        if (dl + nl + 2 > sizeof(full)) {
            snprintf(full, sizeof(full), "%s", dir);
            add_entry(full, II_ERROR, 0, 0, depth + 1, ENAMETOOLONG);
            continue;
        }
        memcpy(full, dir, dl);
        if (dl && dir[dl - 1] != '/') full[dl++] = '/';
        memcpy(full + dl, de->d_name, nl + 1);

        stat_rc = k_lstat(full, &st);
        if (stat_rc != 0) {
            int saved = errno ? errno : EIO;
            add_entry(full, II_ERROR, 0, 0, depth + 1, saved);
            pthread_mutex_lock(&inventory_lock);
            root_entries[root_index]++;
            pthread_mutex_unlock(&inventory_lock);
            continue;
        }

        pthread_mutex_lock(&inventory_lock);
        root_entries[root_index]++;
        pthread_mutex_unlock(&inventory_lock);

        if (S_ISLNK(st.st_mode)) {
            add_entry(full, II_SYMLINK, 0, (int64_t)st.st_mtim.tv_sec, depth + 1, 0);
        } else if (S_ISDIR(st.st_mode)) {
            add_entry(full, II_DIRECTORY, 0, (int64_t)st.st_mtim.tv_sec, depth + 1, 0);
            /* Game roots are shallow: list Title-ID directories, never traverse game payloads. */
            if (root_index < 3 && depth < II_MAX_DEPTH && !cancel_requested) {
                int child_rc = scan_dir(full, depth + 1, root_index);
                if (child_rc)
                    add_entry(full, II_ERROR, 0, 0, depth + 2, child_rc);
            }
        } else if (S_ISREG(st.st_mode)) {
            add_entry(full, II_FILE, st.st_size > 0 ? (uint64_t)st.st_size : 0,
                      (int64_t)st.st_mtim.tv_sec, depth + 1, 0);
        } else {
            add_entry(full, II_OTHER, 0, (int64_t)st.st_mtim.tv_sec, depth + 1, 0);
        }
    }

    closedir(d);
    return 0;
}

static void *inventory_thread(void *arg)
{
    int i;
    (void)arg;
    for (i = 0; i < II_ROOT_COUNT && !cancel_requested; ++i) {
        int rc = cancel_requested ? ECANCELED : scan_dir(roots[i], 0, i);
        pthread_mutex_lock(&inventory_lock);
        root_rc[i] = rc;
        pthread_mutex_unlock(&inventory_lock);
    }
    if (cancel_requested) {
        for (; i < II_ROOT_COUNT; ++i) {
            pthread_mutex_lock(&inventory_lock);
            root_rc[i] = ECANCELED;
            pthread_mutex_unlock(&inventory_lock);
        }
    }
    running = 0;
    return NULL;
}

int ii_start(void)
{
    int i;
    pthread_mutex_lock(&inventory_lock);
    if (running) {
        pthread_mutex_unlock(&inventory_lock);
        return -1;
    }
    row_count = 0;
    total_objects = 0;
    total_bytes = 0;
    for (i = 0; i < II_ROOT_COUNT; ++i) {
        root_entries[i] = 0;
        root_rc[i] = EINPROGRESS;
    }
    cancel_requested = 0;
    running = 1;
    pthread_mutex_unlock(&inventory_lock);

    if (thread_start(inventory_thread, NULL, STACK_JOB, 1) != 0) {
        running = 0;
        return -1;
    }
    return 0;
}

int ii_running(void) { return running; }
void ii_cancel(void) { cancel_requested = 1; }

size_t ii_count(void)
{
    size_t n;
    pthread_mutex_lock(&inventory_lock);
    n = row_count;
    pthread_mutex_unlock(&inventory_lock);
    return n;
}

int ii_get(size_t index, IIEntry *out)
{
    int ok = 0;
    if (!out) return 0;
    pthread_mutex_lock(&inventory_lock);
    if (index < row_count) {
        *out = rows[index];
        ok = 1;
    }
    pthread_mutex_unlock(&inventory_lock);
    return ok;
}

void ii_summary(size_t *objects, uint64_t *bytes)
{
    pthread_mutex_lock(&inventory_lock);
    if (objects) *objects = total_objects;
    if (bytes) *bytes = total_bytes;
    pthread_mutex_unlock(&inventory_lock);
}

void ii_root_info(int index, int *rc, size_t *entries)
{
    if (index < 0 || index >= II_ROOT_COUNT) return;
    pthread_mutex_lock(&inventory_lock);
    if (rc) *rc = root_rc[index];
    if (entries) *entries = root_entries[index];
    pthread_mutex_unlock(&inventory_lock);
}

const char *ii_root_path(int index)
{
    return (index >= 0 && index < II_ROOT_COUNT) ? roots[index] : "";
}
