import robocode.control.BattlefieldSpecification;
import robocode.control.BattleSpecification;
import robocode.control.RobocodeEngine;
import robocode.control.RobotSpecification;
import robocode.control.events.BattleAdaptor;
import robocode.control.events.TurnEndedEvent;
import robocode.control.snapshot.IBulletSnapshot;
import robocode.control.snapshot.IRobotSnapshot;
import robocode.control.snapshot.ITurnSnapshot;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Captures tick-by-tick Robocode turn snapshots via {@link RobocodeEngine} and exports
 * a compact JSON replay for {@code dashboard/replay.html} heat-maps and playback.
 *
 * Usage: java -cp "<robocodeHome>/libs/*:." ReplayCapture <robocodeHome> <robotsCommaList> <outJson> [rounds]
 */
public class ReplayCapture {
    public static void main(String[] args) throws IOException {
        if (args.length < 3) {
            System.err.println("Usage: ReplayCapture <robocodeHome> <robotsCommaList> <outJson> [rounds]");
            System.exit(1);
        }

        File robocodeHome = new File(args[0]);
        String selectedRobots = args[1];
        File outJson = new File(args[2]);
        int rounds = args.length >= 4 ? Integer.parseInt(args[3]) : 1;
        int width = 1000;
        int height = 800;

        RobocodeEngine.setLogMessagesEnabled(false);
        RobocodeEngine engine = new RobocodeEngine(robocodeHome);
        engine.setVisible(false);

        List<String> frameJson = new ArrayList<>();

        engine.addBattleListener(new BattleAdaptor() {
            @Override
            public void onTurnEnded(TurnEndedEvent e) {
                ITurnSnapshot snap = e.getTurnSnapshot();
                if (snap == null || snap.getRound() != 0 || (snap.getTurn() % 2) != 0) {
                    return;
                }
                StringBuilder sb = new StringBuilder();
                sb.append("{\"t\":").append(snap.getTurn()).append(",\"r\":[");
                IRobotSnapshot[] robots = snap.getRobots();
                boolean first = true;
                for (IRobotSnapshot r : robots) {
                    if (r.getEnergy() <= 0.0) {
                        continue;
                    }
                    if (!first) sb.append(",");
                    first = false;
                    sb.append(String.format(Locale.US,
                            "{\"n\":\"%s\",\"x\":%.1f,\"y\":%.1f,\"h\":%.3f,\"e\":%.1f}",
                            escapeJson(r.getShortName()), r.getX(), r.getY(),
                            r.getBodyHeading(), r.getEnergy()));
                }
                sb.append("],\"b\":[");
                IBulletSnapshot[] bullets = snap.getBullets();
                first = true;
                for (IBulletSnapshot b : bullets) {
                    if (!first) sb.append(",");
                    first = false;
                    sb.append(String.format(Locale.US, "[%.1f,%.1f]", b.getX(), b.getY()));
                }
                sb.append("]}");
                frameJson.add(sb.toString());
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

        if (outJson.getParentFile() != null) {
            outJson.getParentFile().mkdirs();
        }
        try (PrintWriter pw = new PrintWriter(new FileWriter(outJson))) {
            pw.printf(Locale.US, "{\"width\":%d,\"height\":%d,\"frames\":[%n", width, height);
            for (int i = 0; i < frameJson.size(); i++) {
                pw.print("  " + frameJson.get(i));
                if (i + 1 < frameJson.size()) pw.print(",");
                pw.println();
            }
            pw.println("]}");
        }
        System.out.println("Captured " + frameJson.size() + " replay frames to " + outJson);
    }

    private static String escapeJson(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
