package army.test;

import army.core.EnemySnapshot;
import army.core.GeoMath;
import army.core.SquadMessage;
import army.core.TargetingEngine;
import robocode.Rules;

import java.awt.geom.Point2D;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;

/**
 * Self-contained verification tests for geometry, targeting, virtual guns, and radio messages.
 */
public class CoreMathTest {
    private static void assertTrue(boolean cond, String msg) {
        if (!cond) {
            throw new AssertionError("Test failed: " + msg);
        }
    }

    private static void assertNear(double actual, double expected, double eps, String msg) {
        if (Math.abs(actual - expected) > eps) {
            throw new AssertionError(
                    String.format("Test failed (%s): expected %.6f, got %.6f", msg, expected, actual));
        }
    }

    public static void main(String[] args) throws Exception {
        // 1. GeoMath projection and angle round-trip (Robocode 0 = +Y, PI/2 = +X)
        assertNear(GeoMath.angleBetween(0, 0, 0, 100), 0.0, 1e-6, "North angle");
        assertNear(GeoMath.angleBetween(0, 0, 100, 0), Math.PI / 2.0, 1e-6, "East angle");
        Point2D.Double p = GeoMath.project(100, 200, Math.PI / 2.0, 50);
        assertNear(p.x, 150.0, 1e-6, "Project East X");
        assertNear(p.y, 200.0, 1e-6, "Project East Y");

        // 2. Wall smoothing rotates away from wall boundary
        double smoothed = GeoMath.wallSmooth(790.0, 400.0, Math.PI / 2.0, 1, 140.0, 24.0, 800.0, 600.0);
        Point2D.Double lookahead = GeoMath.project(790.0, 400.0, smoothed, 140.0);
        assertTrue(lookahead.x <= 776.1, "Wall smooth keeps feeler away from East wall");

        // 3. Linear targeting leads a target moving East at velocity 8
        EnemySnapshot target = new EnemySnapshot("Enemy");
        target.x = 400.0;
        target.y = 400.0;
        target.heading = Math.PI / 2.0; // Moving East
        target.velocity = 8.0;
        target.deltaHeading = 0.0;
        double headOn = TargetingEngine.headOnAim(400.0, 100.0, target.x, target.y);
        double linear = TargetingEngine.linearAim(400.0, 100.0, target, 2.0, 800.0, 600.0);
        assertTrue(linear > headOn, "Linear aim leads East-moving target");

        // 4. VirtualGunSuite scores accurate virtual bullets
        TargetingEngine.VirtualGunSuite vgs = new TargetingEngine.VirtualGunSuite();
        double bulletPower = 2.0;
        double speed = Rules.getBulletSpeed(bulletPower);
        double simX = 400.0;
        double simY = 400.0;
        for (long t = 0; t < 40; t++) {
            target.x = simX;
            target.y = simY;
            target.lastSeenTime = t;
            vgs.update(target, t, 1000.0, 1000.0);
            if (t == 0) {
                vgs.selectBestAim(400.0, 100.0, target, bulletPower, t, 1000.0, 1000.0, true);
            }
            simX += 8.0; // moving East
            // stop once virtual bullets pass
            if (t * speed > 500.0) {
                break;
            }
        }
        int bestGun = vgs.getBestGunIndex();
        assertTrue(bestGun == TargetingEngine.VirtualGunSuite.LINEAR
                        || bestGun == TargetingEngine.VirtualGunSuite.CIRCULAR,
                "VirtualGunSuite prefers predictive gun over head-on, got " + bestGun);

        // 5. SquadMessage serialization round-trip
        SquadMessage original = new SquadMessage(
                SquadMessage.Type.PRIORITY_KILL, "BossBot", 320.5, 410.25, 1.2, 7.5, 88.0, 42L);
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (ObjectOutputStream oos = new ObjectOutputStream(baos)) {
            oos.writeObject(original);
        }
        SquadMessage decoded;
        try (ObjectInputStream ois = new ObjectInputStream(new ByteArrayInputStream(baos.toByteArray()))) {
            decoded = (SquadMessage) ois.readObject();
        }
        assertTrue("BossBot".equals(decoded.targetName), "SquadMessage targetName preserved");
        assertNear(decoded.targetX, 320.5, 1e-6, "SquadMessage targetX preserved");
        assertTrue(decoded.type == SquadMessage.Type.PRIORITY_KILL, "SquadMessage type preserved");

        // 6. Line-of-fire friendly-fire ray check
        assertTrue(GeoMath.isPointNearRay(100, 100, Math.PI / 2.0, 400, 250, 110, 44.0),
                "Ally directly in firing lane should block shot");
        assertTrue(!GeoMath.isPointNearRay(100, 100, Math.PI / 2.0, 400, 250, 200, 44.0),
                "Ally far off firing axis should not block shot");
        assertTrue(!GeoMath.isPointNearRay(100, 100, Math.PI / 2.0, 200, 350, 100, 44.0),
                "Ally behind enemy target should not block shot");

        System.out.println("ALL CORE MATH & TARGETING TESTS PASSED");
    }
}
