import robocode.control.BattleSpecification;
import robocode.control.BattlefieldSpecification;
import robocode.control.RobocodeEngine;
import robocode.control.RobotSpecification;
import robocode.control.events.BattleAdaptor;
import robocode.control.events.BattleCompletedEvent;
import robocode.control.events.BattleErrorEvent;

import java.io.File;

public class RunCopilotPulse {
    public static void main(String[] args) {
        if (args.length < 2) {
            System.err.println("Usage: RunCopilotPulse <engineHome> <opponent>");
            System.exit(1);
        }

        RobocodeEngine.setLogMessagesEnabled(false);
        RobocodeEngine.setLogErrorsEnabled(true);
        RobocodeEngine engine = new RobocodeEngine(new File(args[0]));
        engine.setVisible(false);

        final int[] errors = {0};
        engine.addBattleListener(new BattleAdaptor() {
            @Override
            public void onBattleCompleted(BattleCompletedEvent event) {
                System.out.println("BATTLE COMPLETED");
                for (robocode.BattleResults result : event.getSortedResults()) {
                    System.out.printf("rank %d: %-30s score=%d firsts=%d%n",
                        result.getRank(), result.getTeamLeaderName(),
                        result.getScore(), result.getFirsts());
                }
            }

            @Override
            public void onBattleError(BattleErrorEvent event) {
                errors[0]++;
                System.err.println("BATTLE ERROR: " + event.getError());
            }
        });

        RobotSpecification[] robots =
            engine.getLocalRepository("CopilotPulse*," + args[1]);
        if (robots == null || robots.length != 2) {
            System.err.println("Could not load CopilotPulse and " + args[1]);
            engine.close();
            System.exit(1);
        }

        BattleSpecification battle =
            new BattleSpecification(10, new BattlefieldSpecification(800, 600), robots);
        engine.runBattle(battle, true);
        engine.close();

        if (errors[0] != 0) {
            System.exit(1);
        }
        System.out.println("BATTLE PASSED");
    }
}
