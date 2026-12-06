import robocode.BattleResults;
import robocode.control.BattlefieldSpecification;
import robocode.control.BattleSpecification;
import robocode.control.RobocodeEngine;
import robocode.control.RobotSpecification;
import robocode.control.events.BattleAdaptor;
import robocode.control.events.BattleCompletedEvent;
import robocode.control.events.BattleErrorEvent;
import robocode.control.events.RoundEndedEvent;
import robocode.control.events.TurnEndedEvent;
import robocode.control.snapshot.IRobotSnapshot;
import robocode.control.snapshot.RobotState;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Runs a single 1-round Robocode battle and prints one JSON object to stdout.
 *
 * Usage:
 *   java -Djava.awt.headless=true -cp "$RUNNER_HOME/libs/*:." BattleRunner \
 *        <robocodeHome> <robot1spec> <robot2spec> <width> <height>
 *
 * robot1spec / robot2spec: fully-qualified class name with * suffix,
 *   e.g. "kilo.KiloRobot*" or "CopilotPulse*"
 *
 * Output JSON fields:
 *   status            "completed" | "error" | "robot_failed_to_load"
 *   classification    null | "infrastructure" | "robot" | "test"
 *   winner            "robot_1" | "robot_2" | "draw" | null
 *   name_r1, name_r2      engine-reported robot names (from RobotSpecification.getName())
 *   version_r1, version_r2 engine-reported versions (from RobotSpecification.getVersion())
 *   class_r1, class_r2    full class names (from RobotSpecification.getClassName())
 *   score_r1, score_r2    official total score (BattleResults.getScore())
 *   bullet_damage_r1/_2   bullet damage score (BattleResults.getBulletDamage())
 *   bullet_damage_bonus_r1/_2  bullet damage bonus (BattleResults.getBulletDamageBonus())
 *   ram_damage_r1/_2     ram damage score (BattleResults.getRamDamage())
 *   ram_damage_bonus_r1/_2 ram damage bonus (BattleResults.getRamDamageBonus())
 *   survival_r1, survival_r2  last turn each robot was seen not DEAD (TurnEnded snapshots)
 *   turns               total turns in the round (RoundEndedEvent.getTurns())
 *   failure_detail     null or error message
 *
 * Exit codes: 0 = completed or robot error (record written); 1 = infrastructure failure.
 */
public class BattleRunner {

    public static void main(String[] args) {
        if (args.length < 5) {
            System.err.println("Usage: BattleRunner <home> <robot1> <robot2> <width> <height> [logfile]");
            System.exit(1);
        }

        File home = new File(args[0]);
        String robot1Spec = args[1];
        String robot2Spec = args[2];
        int width  = Integer.parseInt(args[3]);
        int height = Integer.parseInt(args[4]);
        String logPath = (args.length > 5) ? args[5] : null;

        // Per-battle turn log: every turn's robot states, energies, console
        // output deltas, battle messages and errors.
        PrintWriter turnLog = null;
        if (logPath != null) {
            try {
                new File(logPath).getAbsoluteFile().getParentFile().mkdirs();
                turnLog = new PrintWriter(new BufferedWriter(new FileWriter(logPath)));
            } catch (IOException ioe) {
                System.err.println("could not open log file " + logPath + ": " + ioe);
            }
        }
        final PrintWriter log = turnLog;
        final java.util.Map<String, String> lastOut = new java.util.HashMap<>();
        final java.util.Map<String, Integer> exceptionCounts = new java.util.HashMap<>();
        final int[] excR1 = {0}, excR2 = {0};

        RobocodeEngine.setLogMessagesEnabled(false);
        RobocodeEngine.setLogErrorsEnabled(false);

        RobocodeEngine engine;
        try {
            engine = new RobocodeEngine(home);
        } catch (Exception e) {
            printError("error", "infrastructure",
                    "engine init failed: " + e.getMessage());
            System.exit(1);
            return;
        }
        engine.setVisible(false);

        // Load robots
        RobotSpecification[] robots;
        try {
            robots = engine.getLocalRepository(robot1Spec + "," + robot2Spec);
        } catch (Exception e) {
            engine.close();
            printError("error", "infrastructure",
                    "getLocalRepository failed: " + e.getMessage());
            System.exit(1);
            return;
        }

        if (robots == null || robots.length < 2) {
            engine.close();
            int found = (robots == null) ? 0 : robots.length;
            printError("robot_failed_to_load", "robot",
                    "could not load robots; found " + found + " of 2: "
                            + robot1Spec + ", " + robot2Spec);
            System.exit(0);
            return;
        }

        // Identify which loaded spec is which robot by class-name prefix
        RobotSpecification r1spec = null, r2spec = null;
        String r1prefix = robot1Spec.replace("*", "");
        String r2prefix = robot2Spec.replace("*", "");
        for (RobotSpecification r : robots) {
            String cls = r.getClassName();
            if (cls.startsWith(r1prefix) && r1spec == null) r1spec = r;
            else if (cls.startsWith(r2prefix) && r2spec == null) r2spec = r;
        }
        if (r1spec == null || r2spec == null) {
            r1spec = robots[0];
            r2spec = robots[1];
        }

        final int[] errorCount = {0};
        final AtomicReference<String> errorDetail = new AtomicReference<>(null);
        final int[] roundTurns = {0};
        final int[] score1 = {0}, score2 = {0};
        final int[] bulletDmg1 = {0}, bulletDmg2 = {0};
        final int[] bulletBonus1 = {0}, bulletBonus2 = {0};
        final int[] ramDmg1 = {0}, ramDmg2 = {0};
        final int[] ramBonus1 = {0}, ramBonus2 = {0};
        // Survival: last turn each robot was observed in a non-DEAD state
        final int[] lastAlive1 = {0}, lastAlive2 = {0};
        final String[] winner = {null};
        final boolean[] completed = {false};

        final String r1name = r1spec.getClassName();
        final String r2name = r2spec.getClassName();
        // Engine-reported names and versions
        final String engName1 = r1spec.getName();
        final String engName2 = r2spec.getName();
        final String engVer1  = r1spec.getVersion();
        final String engVer2  = r2spec.getVersion();

        engine.addBattleListener(new BattleAdaptor() {
            @Override
            public void onTurnEnded(TurnEndedEvent e) {
                IRobotSnapshot[] snaps = e.getTurnSnapshot().getRobots();
                int turn = e.getTurnSnapshot().getTurn();
                for (IRobotSnapshot s : snaps) {
                    String n = s.getName().replace("*", "");
                    RobotState st = s.getState();
                    boolean dead = (st == RobotState.DEAD);
                    // Robust identity: the robot index is assigned by position in
                    // the battle's RobotSpecification array (robot 1 = 0, robot 2 = 1).
                    int idx = s.getRobotIndex();
                    boolean isR1 = (idx == 0);
                    boolean isR2 = (idx == 1);

                    // --- turn log line ---
                    if (log != null) {
                        log.println("T" + turn + " idx" + idx + " " + n
                                + " state=" + st
                                + " energy=" + s.getEnergy());
                    }

                    // --- survival tracking ---
                    if (isR1 && !dead) lastAlive1[0] = turn;
                    else if (isR2 && !dead) lastAlive2[0] = turn;

                    // --- console output delta + exception counting ---
                    String key = "idx" + idx + ":" + n;
                    String out = s.getOutputStreamSnapshot();
                    if (out != null) {
                        String prev = lastOut.get(key);
                        String delta;
                        if (prev == null || out.length() < prev.length()) {
                            delta = out;
                        } else {
                            delta = out.substring(prev.length());
                        }
                        lastOut.put(key, out);
                        if (!delta.isEmpty() && log != null) {
                            for (String line : delta.split("\n")) {
                                if (!line.trim().isEmpty()) {
                                    log.println("OUT T" + turn + " idx" + idx + " " + n + " | " + line);
                                }
                            }
                        }
                        // count exceptions: stack-trace headers in console output
                        int newExc = countExceptions(delta);
                        if (newExc > 0) {
                            Integer cur = exceptionCounts.get(key);
                            exceptionCounts.put(key, (cur == null ? 0 : cur) + newExc);
                        }
                    }
                }
                if (log != null) log.flush();
            }

            private int countExceptions(String text) {
                int count = 0;
                for (String line : text.split("\n")) {
                    String t = line.trim();
                    if (t.startsWith("java.lang.") || t.startsWith("java.util.")
                            || t.contains("Exception:")
                            || t.startsWith("Caused by:")) {
                        count++;
                    }
                }
                return count;
            }

            @Override
            public void onRoundEnded(RoundEndedEvent e) {
                roundTurns[0] = e.getTurns();
                if (log != null) {
                    log.println("ROUND_ENDED turns=" + e.getTurns()
                            + " totalTurns=" + e.getTotalTurns());
                    log.flush();
                }
            }

            @Override
            public void onBattleCompleted(BattleCompletedEvent e) {
                completed[0] = true;
                // Indexed results: index 0 = first robot in the battle spec
                // (our robot 1), index 1 = robot 2. This is the documented,
                // name-independent mapping (BattleCompletedEvent Javadoc:
                // "results that can be used to determine the score for the
                // individual robot based on the robot index").
                BattleResults[] indexed = e.getIndexedResults();
                if (indexed == null || indexed.length < 2) {
                    if (log != null) log.println("BATTLE_ERROR indexed results missing");
                    return;
                }
                BattleResults res1 = indexed[0];
                BattleResults res2 = indexed[1];

                score1[0] = res1.getScore();
                score2[0] = res2.getScore();
                bulletDmg1[0] = res1.getBulletDamage();
                bulletDmg2[0] = res2.getBulletDamage();
                bulletBonus1[0] = res1.getBulletDamageBonus();
                bulletBonus2[0] = res2.getBulletDamageBonus();
                ramDmg1[0] = res1.getRamDamage();
                ramDmg2[0] = res2.getRamDamage();
                ramBonus1[0] = res1.getRamDamageBonus();
                ramBonus2[0] = res2.getRamDamageBonus();

                if (log != null) {
                    log.println("RESULT idx0 " + res1.getTeamLeaderName()
                            + " score=" + res1.getScore() + " firsts=" + res1.getFirsts());
                    log.println("RESULT idx1 " + res2.getTeamLeaderName()
                            + " score=" + res2.getScore() + " firsts=" + res2.getFirsts());
                }

                int f1 = res1.getFirsts();
                int f2 = res2.getFirsts();
                if (f1 > f2) {
                    winner[0] = "robot_1";
                } else if (f2 > f1) {
                    winner[0] = "robot_2";
                } else {
                    if (score1[0] > score2[0]) winner[0] = "robot_1";
                    else if (score2[0] > score1[0]) winner[0] = "robot_2";
                    else winner[0] = "draw";
                }
            }

            @Override
            public void onBattleError(BattleErrorEvent e) {
                errorCount[0]++;
                if (log != null) {
                    log.println("BATTLE_ERROR " + e.getError());
                }
                if (errorDetail.get() == null) {
                    errorDetail.set(e.getError());
                }
            }
        });

        // Engine battle messages (system announcements: deaths, disables, etc.)
        engine.addBattleListener(new BattleAdaptor() {
            @Override
            public void onBattleMessage(robocode.control.events.BattleMessageEvent e) {
                if (log != null) {
                    log.println("MSG " + e.getMessage());
                }
            }
        });

        BattlefieldSpecification battlefield = new BattlefieldSpecification(width, height);
        RobotSpecification[] pair = {r1spec, r2spec};
        BattleSpecification spec = new BattleSpecification(1, battlefield, pair);

        try {
            engine.runBattle(spec, true);
        } catch (Exception e) {
            engine.close();
            printError("error", "infrastructure",
                    "runBattle exception: " + e.getMessage());
            System.exit(1);
            return;
        }

        engine.close();

        if (!completed[0] && errorCount[0] > 0) {
            printError("error", "infrastructure",
                    errorDetail.get() != null ? errorDetail.get() : "battle did not complete");
            System.exit(1);
            return;
        }

        // Survival semantics: lastAlive = last turn the robot was observed not DEAD.
        // A robot that survives the whole round is ACTIVE at the final turn, so its
        // lastAlive equals roundTurns. A robot that dies is DEAD from its death turn
        // onward, so lastAlive is the turn before death. Fallback: if no turn
        // snapshots were delivered at all, use roundTurns for both.
        if (lastAlive1[0] == 0 && lastAlive2[0] == 0 && roundTurns[0] > 0) {
            lastAlive1[0] = roundTurns[0];
            lastAlive2[0] = roundTurns[0];
        }

        // Map exception counts to robot 1 / robot 2 by index key
        for (java.util.Map.Entry<String, Integer> en : exceptionCounts.entrySet()) {
            if (en.getKey().startsWith("idx0")) excR1[0] += en.getValue();
            else if (en.getKey().startsWith("idx1")) excR2[0] += en.getValue();
        }

        String classification = (errorCount[0] > 0) ? "robot" : null;
        printJson("completed", classification, winner[0],
                engName1, engVer1, r1name,
                engName2, engVer2, r2name,
                score1[0], score2[0],
                bulletDmg1[0], bulletDmg2[0],
                bulletBonus1[0], bulletBonus2[0],
                ramDmg1[0], ramDmg2[0],
                ramBonus1[0], ramBonus2[0],
                lastAlive1[0], lastAlive2[0],
                roundTurns[0],
                excR1[0], excR2[0],
                errorDetail.get());
        if (log != null) {
            log.println("SUMMARY survival_r1=" + lastAlive1[0]
                    + " survival_r2=" + lastAlive2[0]
                    + " turns=" + roundTurns[0]
                    + " stack_traces_r1=" + excR1[0]
                    + " stack_traces_r2=" + excR2[0]);
            log.close();
        }
        System.exit(0);
    }

    /** Error-path output: all numeric fields zero, names/versions omitted. */
    private static void printError(String status, String classification,
                                   String failureDetail) {
        printJson(status, classification, null,
                null, null, null, null, null, null,
                0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
                failureDetail);
    }

    private static String esc(String s) {
        if (s == null) return "null";
        return "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n") + "\"";
    }

    private static void printJson(String status, String classification, String winner,
                                  String name1, String ver1, String cls1,
                                  String name2, String ver2, String cls2,
                                  int score1, int score2,
                                  int bulletDmg1, int bulletDmg2,
                                  int bulletBonus1, int bulletBonus2,
                                  int ramDmg1, int ramDmg2,
                                  int ramBonus1, int ramBonus2,
                                  int survival1, int survival2,
                                  int turns,
                                  int stackTraces1, int stackTraces2,
                                  String failureDetail) {
        System.out.println("{");
        System.out.println("  \"status\": " + esc(status) + ",");
        System.out.println("  \"classification\": " + esc(classification) + ",");
        System.out.println("  \"winner\": " + esc(winner) + ",");
        System.out.println("  \"name_r1\": " + esc(name1) + ",");
        System.out.println("  \"version_r1\": " + esc(ver1) + ",");
        System.out.println("  \"class_r1\": " + esc(cls1) + ",");
        System.out.println("  \"name_r2\": " + esc(name2) + ",");
        System.out.println("  \"version_r2\": " + esc(ver2) + ",");
        System.out.println("  \"class_r2\": " + esc(cls2) + ",");
        System.out.println("  \"score_r1\": " + score1 + ",");
        System.out.println("  \"score_r2\": " + score2 + ",");
        System.out.println("  \"bullet_damage_r1\": " + bulletDmg1 + ",");
        System.out.println("  \"bullet_damage_r2\": " + bulletDmg2 + ",");
        System.out.println("  \"bullet_damage_bonus_r1\": " + bulletBonus1 + ",");
        System.out.println("  \"bullet_damage_bonus_r2\": " + bulletBonus2 + ",");
        System.out.println("  \"ram_damage_r1\": " + ramDmg1 + ",");
        System.out.println("  \"ram_damage_r2\": " + ramDmg2 + ",");
        System.out.println("  \"ram_damage_bonus_r1\": " + ramBonus1 + ",");
        System.out.println("  \"ram_damage_bonus_r2\": " + ramBonus2 + ",");
        System.out.println("  \"survival_r1\": " + survival1 + ",");
        System.out.println("  \"survival_r2\": " + survival2 + ",");
        System.out.println("  \"stack_traces_r1\": " + stackTraces1 + ",");
        System.out.println("  \"stack_traces_r2\": " + stackTraces2 + ",");
        System.out.println("  \"turns\": " + turns + ",");
        System.out.println("  \"failure_detail\": " + esc(failureDetail));
        System.out.println("}");
    }
}
