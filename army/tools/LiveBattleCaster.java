import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import robocode.BattleResults;
import robocode.control.BattlefieldSpecification;
import robocode.control.BattleSpecification;
import robocode.control.RobocodeEngine;
import robocode.control.RobotSpecification;
import robocode.control.events.BattleAdaptor;
import robocode.control.events.BattleCompletedEvent;
import robocode.control.events.RoundStartedEvent;
import robocode.control.events.TurnEndedEvent;
import robocode.control.snapshot.IBulletSnapshot;
import robocode.control.snapshot.IRobotSnapshot;
import robocode.control.snapshot.ITurnSnapshot;

import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Live Battle Caster & Esports Broadcast Plugin for Classic Robocode.
 * Hooks {@link RobocodeEngine} turn events and streams real-time minimap telemetry,
 * bullet positions, kill feed, and play-by-play commentary over HTTP + SSE.
 *
 * Usage:
 *   java -cp "<robocodeHome>/libs/*:army/bin-tools" LiveBattleCaster \
 *     <robocodeHome> <robotsCommaList> [--gui] [--port 8765] [--rounds 5]
 */
public class LiveBattleCaster {
    private static final int MAX_FEED = 12;

    private final AtomicReference<String> latestStateJson =
            new AtomicReference<>("{\"round\":0,\"turn\":0,\"width\":1000,\"height\":800,\"robots\":[],\"bullets\":[],\"feed\":[]}");
    private final List<OutputStream> sseClients = new CopyOnWriteArrayList<>();
    private final Deque<String> feed = new ArrayDeque<>();
    private final Map<String, Boolean> aliveMap = new HashMap<>();
    private final Map<String, Boolean> lowHpWarned = new HashMap<>();
    private boolean firstBloodTaken = false;
    private int framesBroadcast = 0;

    public static void main(String[] args) throws Exception {
        if (args.length < 2) {
            System.err.println("Usage: LiveBattleCaster <robocodeHome> <robotsCommaList> [--gui] [--port N] [--rounds N]");
            System.exit(1);
        }

        File robocodeHome = new File(args[0]);
        String selectedRobots = args[1];
        boolean gui = false;
        int port = 8765;
        int rounds = 3;

        for (int i = 2; i < args.length; i++) {
            if ("--gui".equals(args[i])) {
                gui = true;
            } else if ("--port".equals(args[i]) && i + 1 < args.length) {
                port = Integer.parseInt(args[++i]);
            } else if ("--rounds".equals(args[i]) && i + 1 < args.length) {
                rounds = Integer.parseInt(args[++i]);
            }
        }

        new LiveBattleCaster().start(robocodeHome, selectedRobots, gui, port, rounds);
    }

    public void start(File robocodeHome, String selectedRobots, boolean gui, int port, int rounds) throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 0);
        server.setExecutor(Executors.newCachedThreadPool());

        server.createContext("/health", ex -> {
            String body = String.format(Locale.US, "{\"status\":\"ok\",\"frames\":%d,\"port\":%d}", framesBroadcast, port);
            sendJson(ex, 200, body);
        });
        server.createContext("/state", ex -> sendJson(ex, 200, latestStateJson.get()));
        server.createContext("/events", this::handleSse);
        server.createContext("/", ex -> serveDashboardFile(ex, "dashboard/live.html", "text/html; charset=utf-8"));
        server.createContext("/styles.css", ex -> serveDashboardFile(ex, "dashboard/styles.css", "text/css; charset=utf-8"));

        server.start();
        System.out.println("LiveBattleCaster streaming at http://127.0.0.1:" + port + "/");

        RobocodeEngine.setLogMessagesEnabled(false);
        RobocodeEngine engine = new RobocodeEngine(robocodeHome);
        engine.setVisible(gui);

        int width = 1000;
        int height = 800;

        engine.addBattleListener(new BattleAdaptor() {
            @Override
            public void onRoundStarted(RoundStartedEvent e) {
                aliveMap.clear();
                lowHpWarned.clear();
                firstBloodTaken = false;
                pushFeed("ROUND " + (e.getRound() + 1) + " STARTED — FIGHT!");
            }

            @Override
            public void onTurnEnded(TurnEndedEvent e) {
                ITurnSnapshot snap = e.getTurnSnapshot();
                if (snap == null || (snap.getTurn() % 2) != 0) {
                    return;
                }
                IRobotSnapshot[] robots = snap.getRobots();
                for (IRobotSnapshot r : robots) {
                    String name = r.getShortName();
                    boolean wasAlive = aliveMap.getOrDefault(name, true);
                    boolean isAlive = r.getEnergy() > 0.0;
                    if (wasAlive && !isAlive) {
                        if (!firstBloodTaken) {
                            firstBloodTaken = true;
                            pushFeed("FIRST BLOOD! " + name + " has been destroyed!");
                        } else {
                            pushFeed("ELIMINATED: " + name + " went down!");
                        }
                    } else if (isAlive && r.getEnergy() < 15.0 && !lowHpWarned.getOrDefault(name, false)) {
                        lowHpWarned.put(name, true);
                        pushFeed("DANGER: " + name + " is critical (< 15 HP)!");
                    }
                    aliveMap.put(name, isAlive);
                }

                String json = buildStateJson(snap, width, height);
                latestStateJson.set(json);
                broadcastSse(json);
                framesBroadcast++;
            }

            @Override
            public void onBattleCompleted(BattleCompletedEvent e) {
                BattleResults[] res = e.getSortedResults();
                if (res.length > 0) {
                    pushFeed("VICTORY: " + res[0].getTeamLeaderName() + " wins (" + res[0].getScore() + " pts)!");
                }
            }
        });

        RobotSpecification[] specs = engine.getLocalRepository(selectedRobots);
        if (specs == null || specs.length < 2) {
            server.stop(0);
            engine.close();
            throw new IllegalArgumentException("Could not resolve robots: " + selectedRobots);
        }

        BattlefieldSpecification field = new BattlefieldSpecification(width, height);
        BattleSpecification battleSpec = new BattleSpecification(rounds, field, specs);
        engine.runBattle(battleSpec, true);
        engine.close();
        server.stop(0);
        System.out.println("LiveBattleCaster finished (" + framesBroadcast + " frames broadcast).");
    }

    private synchronized void pushFeed(String msg) {
        feed.addFirst(msg);
        while (feed.size() > MAX_FEED) {
            feed.removeLast();
        }
    }

    private synchronized String buildStateJson(ITurnSnapshot snap, int width, int height) {
        StringBuilder sb = new StringBuilder();
        sb.append("{\"round\":").append(snap.getRound() + 1)
                .append(",\"turn\":").append(snap.getTurn())
                .append(",\"width\":").append(width)
                .append(",\"height\":").append(height)
                .append(",\"robots\":[");

        IRobotSnapshot[] robots = snap.getRobots();
        for (int i = 0; i < robots.length; i++) {
            IRobotSnapshot r = robots[i];
            if (i > 0) sb.append(",");
            sb.append(String.format(Locale.US,
                    "{\"name\":\"%s\",\"x\":%.1f,\"y\":%.1f,\"heading\":%.3f,\"energy\":%.1f,\"alive\":%s}",
                    escapeJson(r.getShortName()), r.getX(), r.getY(),
                    r.getBodyHeading(), r.getEnergy(), (r.getEnergy() > 0.0 ? "true" : "false")));
        }

        sb.append("],\"bullets\":[");
        IBulletSnapshot[] bullets = snap.getBullets();
        for (int i = 0; i < bullets.length; i++) {
            if (i > 0) sb.append(",");
            sb.append(String.format(Locale.US, "[%.1f,%.1f]", bullets[i].getX(), bullets[i].getY()));
        }

        sb.append("],\"feed\":[");
        int fi = 0;
        for (String item : feed) {
            if (fi++ > 0) sb.append(",");
            sb.append("\"").append(escapeJson(item)).append("\"");
        }
        sb.append("]}");
        return sb.toString();
    }

    private void broadcastSse(String json) {
        byte[] payload = ("data: " + json + "\n\n").getBytes(StandardCharsets.UTF_8);
        for (OutputStream os : sseClients) {
            try {
                os.write(payload);
                os.flush();
            } catch (IOException e) {
                sseClients.remove(os);
            }
        }
    }

    private void handleSse(HttpExchange ex) throws IOException {
        ex.getResponseHeaders().set("Content-Type", "text/event-stream; charset=utf-8");
        ex.getResponseHeaders().set("Cache-Control", "no-cache");
        ex.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        ex.sendResponseHeaders(200, 0);
        sseClients.add(ex.getResponseBody());
    }

    private static void sendJson(HttpExchange ex, int code, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        ex.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        ex.sendResponseHeaders(code, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static void serveDashboardFile(HttpExchange ex, String relPath, String contentType) throws IOException {
        File f = new File(relPath);
        if (!f.isFile()) {
            byte[] msg = ("Missing " + relPath).getBytes(StandardCharsets.UTF_8);
            ex.sendResponseHeaders(404, msg.length);
            try (OutputStream os = ex.getResponseBody()) {
                os.write(msg);
            }
            return;
        }
        byte[] bytes = Files.readAllBytes(f.toPath());
        ex.getResponseHeaders().set("Content-Type", contentType);
        ex.sendResponseHeaders(200, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static String escapeJson(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
