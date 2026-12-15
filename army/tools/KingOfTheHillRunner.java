import robocode.BattleResults;
import robocode.control.BattlefieldSpecification;
import robocode.control.BattleSpecification;
import robocode.control.RobocodeEngine;
import robocode.control.RobotSpecification;
import robocode.control.events.BattleAdaptor;
import robocode.control.events.BattleCompletedEvent;
import robocode.control.events.TurnEndedEvent;
import robocode.control.snapshot.IRobotSnapshot;
import robocode.control.snapshot.ITurnSnapshot;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Custom Robocode Game Mode: "King of the Hill" Zone Control.
 * Awards +3 zone points per tick spent inside the center capture circle (r = 180 px),
 * combining zone control with standard Robocode damage/survival scores.
 *
 * Usage: java -cp "<robocodeHome>/libs/*:." KingOfTheHillRunner <robocodeHome> <robotsCommaList> <outJson> [rounds]
 */
public class KingOfTheHillRunner {
    private static final double ZONE_RADIUS = 180.0;
    private static final int ZONE_POINTS_PER_TICK = 3;

    private static final class Entry {
        final String name;
        int zoneTicks;
        int robocodeScore;

        Entry(String name) {
            this.name = name;
        }

        int totalKothScore() {
            return robocodeScore + zoneTicks * ZONE_POINTS_PER_TICK;
        }
    }

    public static void main(String[] args) throws IOException {
        if (args.length < 3) {
            System.err.println("Usage: KingOfTheHillRunner <robocodeHome> <robotsCommaList> <outJson> [rounds]");
            System.exit(1);
        }

        File robocodeHome = new File(args[0]);
        String selectedRobots = args[1];
        File outJson = new File(args[2]);
        int rounds = args.length >= 4 ? Integer.parseInt(args[3]) : 5;
        int width = 1000;
        int height = 800;
        double cx = width / 2.0;
        double cy = height / 2.0;

        RobocodeEngine.setLogMessagesEnabled(false);
        RobocodeEngine engine = new RobocodeEngine(robocodeHome);
        engine.setVisible(false);

        Map<String, Entry> ledger = new LinkedHashMap<>();

        engine.addBattleListener(new BattleAdaptor() {
            @Override
            public void onTurnEnded(TurnEndedEvent e) {
                ITurnSnapshot snap = e.getTurnSnapshot();
                if (snap == null) {
                    return;
                }
                for (IRobotSnapshot r : snap.getRobots()) {
                    if (r.getEnergy() <= 0.0) {
                        continue;
                    }
                    double d = Math.hypot(r.getX() - cx, r.getY() - cy);
                    if (d <= ZONE_RADIUS) {
                        String key = r.getTeamName() != null && !r.getTeamName().isEmpty()
                                ? r.getTeamName()
                                : r.getName();
                        ledger.computeIfAbsent(key, Entry::new).zoneTicks++;
                    }
                }
            }

            @Override
            public void onBattleCompleted(BattleCompletedEvent e) {
                for (BattleResults br : e.getSortedResults()) {
                    String key = br.getTeamLeaderName();
                    ledger.computeIfAbsent(key, Entry::new).robocodeScore += br.getScore();
                }
            }
        });

        RobotSpecification[] specs = engine.getLocalRepository(selectedRobots);
        if (specs == null || specs.length < 2) {
            System.err.println("ERROR: Could not resolve robots: " + selectedRobots);
            engine.close();
            System.exit(1);
        }

        BattlefieldSpecification field = new BattlefieldSpecification(width, height);
        BattleSpecification battleSpec = new BattleSpecification(rounds, field, specs);
        engine.runBattle(battleSpec, true);
        engine.close();

        List<Entry> ranked = new ArrayList<>(ledger.values());
        ranked.sort(Comparator.comparingInt(Entry::totalKothScore).reversed());

        if (outJson.getParentFile() != null) {
            outJson.getParentFile().mkdirs();
        }
        try (PrintWriter pw = new PrintWriter(new FileWriter(outJson))) {
            pw.printf(Locale.US, "{\"mode\":\"king_of_the_hill\",\"zone_radius\":%.0f,\"rounds\":%d,\"standings\":[%n",
                    ZONE_RADIUS, rounds);
            for (int i = 0; i < ranked.size(); i++) {
                Entry en = ranked.get(i);
                pw.printf(Locale.US,
                        "  {\"rank\":%d,\"contestant\":\"%s\",\"koth_score\":%d,\"robocode_score\":%d,\"zone_ticks\":%d}%s%n",
                        i + 1, escapeJson(en.name), en.totalKothScore(),
                        en.robocodeScore, en.zoneTicks, (i + 1 < ranked.size() ? "," : ""));
            }
            pw.println("]}");
        }

        System.out.println("=== King of the Hill Standings ===");
        for (int i = 0; i < ranked.size(); i++) {
            Entry en = ranked.get(i);
            System.out.printf("  %d. %s — %d KOTH pts (score=%d, zone_ticks=%d)%n",
                    i + 1, en.name, en.totalKothScore(), en.robocodeScore, en.zoneTicks);
        }
    }

    private static String escapeJson(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
