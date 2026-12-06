import robocode.BattleResults;
import robocode.control.BattlefieldSpecification;
import robocode.control.BattleSpecification;
import robocode.control.RobocodeEngine;
import robocode.control.RobotSpecification;
import robocode.control.events.BattleAdaptor;
import robocode.control.events.BattleCompletedEvent;
import robocode.control.events.BattleErrorEvent;

import java.io.File;

/** Local smoke runner for the submitted robot against installed public samples. */
public final class LocalBattle {
    public static void main(String[] args) {
        if (args.length != 4) {
            throw new IllegalArgumentException("Usage: LocalBattle <home> <class1> <class2> <rounds>");
        }
        RobocodeEngine engine = new RobocodeEngine(new File(args[0]));
        engine.setVisible(false);
        final int[] errors = {0};
        engine.addBattleListener(new BattleAdaptor() {
            @Override
            public void onBattleCompleted(BattleCompletedEvent event) {
                System.out.println("BATTLE COMPLETED");
                for (BattleResults result : event.getSortedResults()) {
                    System.out.printf("rank %d: %s score=%d firsts=%d%n",
                            result.getRank(), result.getTeamLeaderName(),
                            result.getScore(), result.getFirsts());
                }
            }

            @Override
            public void onBattleError(BattleErrorEvent event) {
                System.err.println("BATTLE ERROR: " + event.getError());
                errors[0]++;
            }
        });

        RobotSpecification[] repository = engine.getLocalRepository();
        RobotSpecification[] selected = new RobotSpecification[2];
        for (int i = 0; i < 2; i++) {
            for (RobotSpecification candidate : repository) {
                if (args[i + 1].equals(candidate.getClassName())) {
                    selected[i] = candidate;
                    break;
                }
            }
            if (selected[i] == null) {
                engine.close();
                throw new IllegalStateException("Robot class not found: " + args[i + 1]);
            }
        }

        int rounds = Integer.parseInt(args[3]);
        BattleSpecification battle = new BattleSpecification(rounds,
                new BattlefieldSpecification(800, 600), selected);
        engine.runBattle(battle, true);
        engine.close();
        if (errors[0] > 0) {
            throw new IllegalStateException("Battle emitted " + errors[0] + " error(s)");
        }
    }
}
