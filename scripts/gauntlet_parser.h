#ifndef GAUNTLET_PARSER_H
#define GAUNTLET_PARSER_H

#include <ctype.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>

typedef struct {
    int rank;
    char robot[128];
    int total_score;
    int score_pct;
    int survival;
    int surv_bonus;
    int bullet_dmg;
    int bullet_bonus;
    int ram_dmg;
    int ram_bonus;
    int firsts;
    int seconds;
    int thirds;
} GauntletRow;

static inline int parse_gauntlet_line(const char *line, GauntletRow *out) {
    if (!line || !out) {
        return 0;
    }
    const char *p = line;
    while (*p == ' ' || *p == '\t') {
        p++;
    }
    if (!isdigit((unsigned char)*p)) {
        return 0;
    }

    char *end = NULL;
    long rank = strtol(p, &end, 10);
    if (end == p) {
        return 0;
    }
    /* Expect "st: ", "nd: ", "rd: ", or "th: " */
    const char *colon = strstr(end, ": ");
    if (!colon || (colon - end) > 3) {
        return 0;
    }
    const char *name_start = colon + 2;
    const char *tab = strchr(name_start, '\t');
    if (!tab) {
        return 0;
    }

    size_t name_len = (size_t)(tab - name_start);
    while (name_len > 0 && (name_start[name_len - 1] == ' ' || name_start[name_len - 1] == '\t')) {
        name_len--;
    }
    if (name_len == 0 || name_len >= sizeof(out->robot)) {
        return 0;
    }

    memset(out, 0, sizeof(*out));
    out->rank = (int)rank;
    memcpy(out->robot, name_start, name_len);
    out->robot[name_len] = '\0';

    int matched = sscanf(
        tab,
        " %d (%d%%) %d %d %d %d %d %d %d %d %d",
        &out->total_score,
        &out->score_pct,
        &out->survival,
        &out->surv_bonus,
        &out->bullet_dmg,
        &out->bullet_bonus,
        &out->ram_dmg,
        &out->ram_bonus,
        &out->firsts,
        &out->seconds,
        &out->thirds
    );
    return matched == 11;
}

static inline void json_print_escaped(FILE *fp, const char *s) {
    fputc('"', fp);
    for (const char *p = s; *p; p++) {
        if (*p == '"' || *p == '\\') {
            fputc('\\', fp);
        }
        fputc(*p, fp);
    }
    fputc('"', fp);
}

#endif /* GAUNTLET_PARSER_H */
