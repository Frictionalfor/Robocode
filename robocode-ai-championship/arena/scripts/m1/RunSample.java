import robocode.BattleResults;
import robocode.control.BattlefieldSpecification;
import robocode.control.BattleSpecification;
import robocode.control.RobocodeEngine;
import robocode.control.RobotSpecification;
import robocode.control.events.BattleAdaptor;
import robocode.control.events.BattleCompletedEvent;
import robocode.control.events.BattleErrorEvent;
import robocode.control.events.BattleMessageEvent;

import java.io.File;

/**
 * M1 sample battle: sample.Corners vs sample.SittingDuck, 5 rounds, 800x600.
 *
 * Usage: java -Djava.awt.headless=true -cp "$ROBOCODE_HOME/libs/*:." RunSample <robocodeHome>
 *
 * Expected output lines (order may vary):
 *   BATTLE COMPLETED
 *   rank 1: sample.Corners ...
 *   rank 2: sample.SittingDuck ...
 *
 * Exit code 0 on success, 1 on any error.
 */
public class RunSample {

    public static void main(String[] args) {
        if (args.length < 1) {
            System.err.println("Usage: RunSample <robocodeHome>");
            System.exit(1);
        }

        File robocodeHome = new File(args[0]);
        if (!robocodeHome.isDirectory()) {
            System.err.println("ERROR: not a directory: " + robocodeHome);
            System.exit(1);
        }

        RobocodeEngine.setLogMessagesEnabled(false);
        RobocodeEngine.setLogErrorsEnabled(true);

        RobocodeEngine engine = new RobocodeEngine(robocodeHome);
        engine.setVisible(false);

        final int[] errorCount = {0};

        engine.addBattleListener(new BattleAdaptor() {
            @Override
            public void onBattleCompleted(BattleCompletedEvent e) {
                System.out.println("BATTLE COMPLETED");
                BattleResults[] results = e.getSortedResults();
                for (BattleResults r : results) {
                    System.out.printf("  rank %d: %-30s  score=%d  firsts=%d%n",
                            r.getRank(),
                            r.getTeamLeaderName(),
                            r.getScore(),
                            r.getFirsts());
                }
            }

            @Override
            public void onBattleError(BattleErrorEvent e) {
                System.err.println("BATTLE ERROR: " + e.getError());
                errorCount[0]++;
            }

            @Override
            public void onBattleMessage(BattleMessageEvent e) {
                // suppress noisy engine messages
            }
        });

        // Select the two sample robots
        RobotSpecification[] repo = engine.getLocalRepository("sample.Corners,sample.SittingDuck");
        if (repo == null || repo.length < 2) {
            System.err.println("ERROR: could not load sample.Corners and sample.SittingDuck from "
                    + robocodeHome + "/robots/");
            System.err.println("  found " + (repo == null ? 0 : repo.length) + " robot(s)");
            engine.close();
            System.exit(1);
        }

        BattlefieldSpecification battlefield = new BattlefieldSpecification(800, 600);
        BattleSpecification spec = new BattleSpecification(5, battlefield, repo);

        engine.runBattle(spec, /* waitTillOver= */ true);
        engine.close();

        if (errorCount[0] > 0) {
            System.err.println("FAILED: " + errorCount[0] + " battle error(s).");
            System.exit(1);
        }

        System.out.println("M1 PASSED");
        System.exit(0);
    }
}
