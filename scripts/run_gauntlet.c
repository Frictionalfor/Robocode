#define _POSIX_C_SOURCE 200809L
#include "gauntlet_parser.h"

#include <errno.h>
#include <sys/stat.h>
#include <time.h>
#include <unistd.h>

#define MAX_ROWS 64

static int run_cmd(const char *cmd) {
    int rc = system(cmd);
    return (rc == 0) ? 0 : 1;
}

static int patch_battle_rounds(const char *src_path, const char *dst_path, int rounds) {
    FILE *in = fopen(src_path, "r");
    if (!in) {
        perror("fopen src battle");
        return 1;
    }
    FILE *out = fopen(dst_path, "w");
    if (!out) {
        perror("fopen dst battle");
        fclose(in);
        return 1;
    }

    char line[2048];
    while (fgets(line, sizeof(line), in)) {
        if (strncmp(line, "robocode.battle.numRounds=", 26) == 0) {
            fprintf(out, "robocode.battle.numRounds=%d\n", rounds);
        } else {
            fputs(line, out);
        }
    }
    fclose(in);
    fclose(out);
    return 0;
}

static int parse_results_file(const char *path, GauntletRow *rows, int max_rows) {
    FILE *fp = fopen(path, "r");
    if (!fp) {
        perror("fopen results");
        return -1;
    }
    char line[2048];
    int count = 0;
    while (count < max_rows && fgets(line, sizeof(line), fp)) {
        if (parse_gauntlet_line(line, &rows[count])) {
            count++;
        }
    }
    fclose(fp);
    return count;
}

static int write_standings_json(
        const char *out_path, const char *battle_name, int rounds,
        const GauntletRow *rows, int count) {
    FILE *fp = fopen(out_path, "w");
    if (!fp) {
        perror("fopen out_json");
        return 1;
    }

    time_t now = time(NULL);
    struct tm utc_tm;
    gmtime_r(&now, &utc_tm);
    char ts[32];
    strftime(ts, sizeof(ts), "%Y-%m-%dT%H:%M:%SZ", &utc_tm);

    fprintf(fp, "{\n");
    fprintf(fp, "  \"battle\": ");
    json_print_escaped(fp, battle_name);
    fprintf(fp, ",\n");
    fprintf(fp, "  \"rounds\": %d,\n", rounds);
    fprintf(fp, "  \"generated_at_utc\": \"%s\",\n", ts);
    fprintf(fp, "  \"standings\": [\n");
    for (int i = 0; i < count; i++) {
        const GauntletRow *r = &rows[i];
        fprintf(fp, "    {\n");
        fprintf(fp, "      \"rank\": %d,\n", r->rank);
        fprintf(fp, "      \"robot\": ");
        json_print_escaped(fp, r->robot);
        fprintf(fp, ",\n");
        fprintf(fp, "      \"total_score\": %d,\n", r->total_score);
        fprintf(fp, "      \"score_pct\": %d,\n", r->score_pct);
        fprintf(fp, "      \"survival\": %d,\n", r->survival);
        fprintf(fp, "      \"surv_bonus\": %d,\n", r->surv_bonus);
        fprintf(fp, "      \"bullet_dmg\": %d,\n", r->bullet_dmg);
        fprintf(fp, "      \"bullet_bonus\": %d,\n", r->bullet_bonus);
        fprintf(fp, "      \"ram_dmg\": %d,\n", r->ram_dmg);
        fprintf(fp, "      \"ram_bonus\": %d,\n", r->ram_bonus);
        fprintf(fp, "      \"firsts\": %d,\n", r->firsts);
        fprintf(fp, "      \"seconds\": %d,\n", r->seconds);
        fprintf(fp, "      \"thirds\": %d\n", r->thirds);
        fprintf(fp, "    }%s\n", (i + 1 < count) ? "," : "");
    }
    fprintf(fp, "  ]\n}\n");
    fclose(fp);
    return 0;
}

int main(int argc, char **argv) {
    const char *robocode_home = getenv("ROBOCODE_HOME");
    const char *battle_path = "army/battles/champions_gauntlet.battle";
    const char *out_path = "dashboard/army-standings.json";
    int rounds = 10;

    for (int i = 1; i < argc; i++) {
        if (strcmp(argv[i], "--robocode-home") == 0 && i + 1 < argc) {
            robocode_home = argv[++i];
        } else if (strcmp(argv[i], "--battle") == 0 && i + 1 < argc) {
            battle_path = argv[++i];
        } else if (strcmp(argv[i], "--rounds") == 0 && i + 1 < argc) {
            rounds = atoi(argv[++i]);
        } else if (strcmp(argv[i], "--out") == 0 && i + 1 < argc) {
            out_path = argv[++i];
        }
    }

    if (!robocode_home || robocode_home[0] == '\0') {
        fprintf(stderr, "Usage: %s --robocode-home <dir> [--battle <file>] [--rounds N] [--out <json>]\n", argv[0]);
        return 1;
    }

    char cmd[4096];
    /* 1. Compile Season 1 competitor submissions into robocode_home/robots */
    snprintf(
        cmd, sizeof(cmd),
        "javac --release 8 -cp \"%s/libs/robocode.jar\" -d \"%s/robots\" $(find competitors/*/submission/src -name '*.java' | sort) && "
        "find competitors -path '*/submission/*.properties' -exec cp {} \"%s/robots/\" \\;",
        robocode_home, robocode_home, robocode_home
    );
    if (run_cmd(cmd) != 0) {
        fprintf(stderr, "Failed to compile competitor submissions\n");
        return 1;
    }

    /* 2. Deploy compiled army packages into robocode_home/robots/army */
    snprintf(
        cmd, sizeof(cmd),
        "rm -rf \"%s/robots/army\" \"%s/robots/robot.database\" && "
        "mkdir -p \"%s/robots/army\" && "
        "for pkg in army/bin/army/*; do "
        "  if [ -d \"$pkg\" ] && [ \"$(basename \"$pkg\")\" != \"test\" ]; then "
        "    cp -r \"$pkg\" \"%s/robots/army/\"; "
        "  fi; "
        "done",
        robocode_home, robocode_home, robocode_home, robocode_home
    );
    if (run_cmd(cmd) != 0) {
        fprintf(stderr, "Failed to deploy army bots\n");
        return 1;
    }

    /* 3. Prepare temporary battle & results files */
    char tmp_dir[] = "/tmp/robocode-gauntlet-XXXXXX";
    if (!mkdtemp(tmp_dir)) {
        perror("mkdtemp");
        return 1;
    }
    char tmp_battle[512];
    char tmp_results[512];
    snprintf(tmp_battle, sizeof(tmp_battle), "%s/gauntlet.battle", tmp_dir);
    snprintf(tmp_results, sizeof(tmp_results), "%s/results.txt", tmp_dir);

    if (patch_battle_rounds(battle_path, tmp_battle, rounds) != 0) {
        return 1;
    }

    /* 4. Execute headless Robocode battle */
    snprintf(
        cmd, sizeof(cmd),
        "cd \"%s\" && ./robocode.sh -nodisplay -battle \"%s\" -results \"%s\"",
        robocode_home, tmp_battle, tmp_results
    );
    if (run_cmd(cmd) != 0) {
        fprintf(stderr, "Headless Robocode battle failed\n");
        return 1;
    }

    GauntletRow rows[MAX_ROWS];
    int count = parse_results_file(tmp_results, rows, MAX_ROWS);
    if (count <= 0) {
        fprintf(stderr, "No results parsed from %s\n", tmp_results);
        return 1;
    }

    const char *base_battle = strrchr(battle_path, '/');
    base_battle = base_battle ? base_battle + 1 : battle_path;

    if (write_standings_json(out_path, base_battle, rounds, rows, count) != 0) {
        return 1;
    }

    printf("Wrote %d standings rows to %s\n", count, out_path);
    for (int i = 0; i < count; i++) {
        printf("  %d. %s — %d pts (%d wins)\n",
               rows[i].rank, rows[i].robot, rows[i].total_score, rows[i].firsts);
    }

    snprintf(cmd, sizeof(cmd), "rm -rf \"%s\"", tmp_dir);
    (void)run_cmd(cmd);
    return 0;
}
