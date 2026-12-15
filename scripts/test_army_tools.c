#include "gauntlet_parser.h"

#include <assert.h>
#include <stdio.h>
#include <string.h>

int main(void) {
    GauntletRow row;

    const char *sample1 =
        "1st: army.duel.ChronoMatcher*\t5052 (66%)\t3750\t270\t970\t59\t2\t0\t7\t2\t1\t";
    assert(parse_gauntlet_line(sample1, &row) == 1);
    assert(row.rank == 1);
    assert(strcmp(row.robot, "army.duel.ChronoMatcher*") == 0);
    assert(row.total_score == 5052);
    assert(row.score_pct == 66);
    assert(row.survival == 3750);
    assert(row.bullet_dmg == 970);
    assert(row.firsts == 7);
    assert(row.seconds == 2);
    assert(row.thirds == 1);

    const char *sample2 =
        "2nd: ag.robo.AegisPrime*\t2600 (34%)\t1250\t0\t1200\t50\t100\t0\t3\t7\t0\t";
    assert(parse_gauntlet_line(sample2, &row) == 1);
    assert(row.rank == 2);
    assert(strcmp(row.robot, "ag.robo.AegisPrime*") == 0);
    assert(row.bullet_dmg == 1200);
    assert(row.ram_dmg == 100);

    /* Non-ranking header lines must be ignored */
    assert(parse_gauntlet_line("Results for 10 rounds", &row) == 0);
    assert(parse_gauntlet_line("Robot Name\tTotal Score", &row) == 0);

    printf("ALL C ARMY TOOL TESTS PASSED\n");
    return 0;
}
