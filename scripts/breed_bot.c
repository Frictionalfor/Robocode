#define _POSIX_C_SOURCE 200809L
#include "gauntlet_parser.h"

#include <math.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <sys/stat.h>
#include <time.h>
#include <unistd.h>

#define NUM_GENES 10
#define MAX_POP 16

typedef struct {
    double g[NUM_GENES];
    double fitness;
} Genome;

static const double GENE_MIN[NUM_GENES] = {55.0, 140.0, 0.05, 18.0, 100.0, 1.0, 0.6, 0.2, 8.0, 0.0};
static const double GENE_MAX[NUM_GENES] = {115.0, 460.0, 0.85, 48.0, 180.0, 3.0, 2.8, 2.0, 45.0, 2.0};

static double rand_unit(void) {
    return (double)rand() / (double)RAND_MAX;
}

static double clamp_gene(int idx, double v) {
    if (v < GENE_MIN[idx]) return GENE_MIN[idx];
    if (v > GENE_MAX[idx]) return GENE_MAX[idx];
    return v;
}

static void init_random_genome(Genome *gen) {
    for (int i = 0; i < NUM_GENES; i++) {
        gen->g[i] = GENE_MIN[i] + rand_unit() * (GENE_MAX[i] - GENE_MIN[i]);
    }
    gen->fitness = 0.0;
}

static void crossover_and_mutate(const Genome *p1, const Genome *p2, Genome *child, double mut_rate) {
    for (int i = 0; i < NUM_GENES; i++) {
        double base = (rand_unit() < 0.5) ? p1->g[i] : p2->g[i];
        if (rand_unit() < mut_rate) {
            double span = (GENE_MAX[i] - GENE_MIN[i]) * 0.20;
            base += (rand_unit() * 2.0 - 1.0) * span;
        }
        child->g[i] = clamp_gene(i, base);
    }
    child->fitness = 0.0;
}

static int cmp_genome_desc(const void *a, const void *b) {
    const Genome *ga = (const Genome *)a;
    const Genome *gb = (const Genome *)b;
    if (gb->fitness > ga->fitness) return 1;
    if (gb->fitness < ga->fitness) return -1;
    return 0;
}

static void write_genome_file(const char *path, const Genome *gen) {
    FILE *fp = fopen(path, "w");
    if (!fp) {
        perror("fopen genome");
        return;
    }
    for (int i = 0; i < NUM_GENES; i++) {
        fprintf(fp, "%.2f%s", gen->g[i], (i + 1 < NUM_GENES) ? " " : "\n");
    }
    fclose(fp);
}

static double evaluate_genome(
        const char *robocode_home, const Genome *gen, int rounds, int dry_run) {
    if (dry_run) {
        /* Deterministic synthetic fitness for fast dry-run smoke checks */
        double score = 100.0 - fabs(gen->g[0] - 85.0) * 0.5 - fabs(gen->g[1] - 260.0) * 0.1;
        return score;
    }

    char data_dir[512];
    snprintf(data_dir, sizeof(data_dir), "%s/robots/army/gene/SwanandGeneBot.data", robocode_home);
    mkdir(data_dir, 0755);

    char genome_path[1024];
    snprintf(genome_path, sizeof(genome_path), "%s/genome.txt", data_dir);
    write_genome_file(genome_path, gen);

    char battle_path[] = "/tmp/robocode-ga-battle-XXXXXX";
    int bfd = mkstemp(battle_path);
    if (bfd < 0) return 0.0;
    FILE *bfp = fdopen(bfd, "w");
    fprintf(bfp,
            "robocode.battleField.width=800\n"
            "robocode.battleField.height=600\n"
            "robocode.battle.numRounds=%d\n"
            "robocode.battle.gunCoolingRate=0.1\n"
            "robocode.battle.rules.inactivityTime=450\n"
            "robocode.battle.selectedRobots=army.gene.SwanandGeneBot*,sample.Walls,sample.SpinBot\n",
            rounds);
    fclose(bfp);

    char res_path[] = "/tmp/robocode-ga-res-XXXXXX";
    int rfd = mkstemp(res_path);
    if (rfd >= 0) close(rfd);

    char cmd[2048];
    snprintf(cmd, sizeof(cmd),
             "cd \"%s\" && ./robocode.sh -nodisplay -battle \"%s\" -results \"%s\" >/dev/null 2>&1",
             robocode_home, battle_path, res_path);
    double fitness = 0.0;
    if (system(cmd) == 0) {
        FILE *rfp = fopen(res_path, "r");
        if (rfp) {
            char line[1024];
            GauntletRow row;
            while (fgets(line, sizeof(line), rfp)) {
                if (parse_gauntlet_line(line, &row) && strstr(row.robot, "SwanandGeneBot")) {
                    fitness = (double)row.score_pct + (double)row.firsts * 5.0;
                    break;
                }
            }
            fclose(rfp);
        }
    }
    unlink(battle_path);
    unlink(res_path);
    return fitness;
}

int main(int argc, char **argv) {
    const char *robocode_home = getenv("ROBOCODE_HOME");
    const char *out_genome = "army/src/army/gene/champion_genome.txt";
    int pop_size = 6;
    int generations = 3;
    int rounds = 3;
    int dry_run = 0;

    for (int i = 1; i < argc; i++) {
        if (strcmp(argv[i], "--robocode-home") == 0 && i + 1 < argc) {
            robocode_home = argv[++i];
        } else if (strcmp(argv[i], "--out-genome") == 0 && i + 1 < argc) {
            out_genome = argv[++i];
        } else if (strcmp(argv[i], "--pop") == 0 && i + 1 < argc) {
            pop_size = atoi(argv[++i]);
        } else if (strcmp(argv[i], "--generations") == 0 && i + 1 < argc) {
            generations = atoi(argv[++i]);
        } else if (strcmp(argv[i], "--rounds") == 0 && i + 1 < argc) {
            rounds = atoi(argv[++i]);
        } else if (strcmp(argv[i], "--dry-run") == 0) {
            dry_run = 1;
        }
    }

    if (pop_size < 2) pop_size = 2;
    if (pop_size > MAX_POP) pop_size = MAX_POP;
    if (!dry_run && (!robocode_home || robocode_home[0] == '\0')) {
        fprintf(stderr, "Usage: %s --robocode-home <dir> [--pop N] [--generations G] [--rounds R] [--dry-run]\n", argv[0]);
        return 1;
    }

    srand((unsigned int)time(NULL));
    Genome pop[MAX_POP];
    for (int i = 0; i < pop_size; i++) {
        init_random_genome(&pop[i]);
    }

    for (int gen = 1; gen <= generations; gen++) {
        for (int i = 0; i < pop_size; i++) {
            pop[i].fitness = evaluate_genome(robocode_home, &pop[i], rounds, dry_run);
        }
        qsort(pop, (size_t)pop_size, sizeof(Genome), cmp_genome_desc);
        printf("[Gen %d/%d] Best fitness=%.2f | orbit=%.1f dist=%.1f ag=%.2f\n",
               gen, generations, pop[0].fitness, pop[0].g[0], pop[0].g[1], pop[0].g[2]);

        if (gen < generations) {
            Genome next_pop[MAX_POP];
            next_pop[0] = pop[0];
            next_pop[1] = pop[1];
            for (int i = 2; i < pop_size; i++) {
                int p1 = rand() % (pop_size / 2 + 1);
                int p2 = rand() % (pop_size / 2 + 1);
                crossover_and_mutate(&pop[p1], &pop[p2], &next_pop[i], 0.35);
            }
            memcpy(pop, next_pop, sizeof(Genome) * (size_t)pop_size);
        }
    }

    write_genome_file(out_genome, &pop[0]);
    printf("Saved champion genome to %s\n", out_genome);
    return 0;
}
