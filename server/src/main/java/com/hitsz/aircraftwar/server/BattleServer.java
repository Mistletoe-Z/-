package com.hitsz.aircraftwar.server;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/**
 * 联机对战服务端（TCP Socket 长连接）。
 * <p>
 * 职责（对应实验五指导书）：
 * 1. 配对开局：凑齐 2 名玩家就给双方广播 START；
 * 2. 消息转发：一方分数变化，立即转发给对方；
 * 3. 结算裁决：双方都阵亡（或断线）后，向双方发送最终结果 RESULT。
 * <p>
 * 报文约定：一行一条 JSON（以换行作为"一条消息"的边界）。
 * <pre>
 * 客户端 -> 服务端
 *   {"type":"JOIN","name":"玩家名"}      加入匹配
 *   {"type":"SCORE","score":350}         我的分数变化了
 *   {"type":"DEAD","score":350}          我阵亡了（最终分数）
 * 服务端 -> 客户端
 *   {"type":"WAITING"}                                   等待对手
 *   {"type":"START","opponent":"对手名"}                  双方就位，开局
 *   {"type":"OPPONENT_SCORE","score":120}                对手分数更新
 *   {"type":"OPPONENT_DEAD","score":120}                 对手阵亡
 *   {"type":"OPPONENT_LEFT","score":120}                 对手断线（按阵亡处理）
 *   {"type":"RESULT","myScore":350,"oppScore":120,"result":"WIN|LOSE|DRAW"}   对战结束
 * </pre>
 */
public class BattleServer {

    private static final Gson GSON = new Gson();

    private final int port;
    /** 正在等待配对的玩家；对它的读写都在 synchronized(this) 内进行 */
    private Player waiting;
    private int roomSeq = 0;

    public BattleServer(int port) {
        this.port = port;
    }

    /** 监听端口，阻塞接收连接；每个客户端开一个独立线程处理 */
    public void start() throws IOException {
        try (ServerSocket serverSocket = new ServerSocket(port)) {
            Log.info("对战服务已启动，监听 TCP 端口 " + port);
            int seq = 0;
            while (true) {
                Socket socket = serverSocket.accept();
                Player player = new Player(socket, ++seq);
                Log.info("玩家#" + player.id + " 连接: " + socket.getRemoteSocketAddress());
                Thread t = new Thread(player, "player-" + player.id);
                t.start();
            }
        }
    }

    // ------------------------------------------------------------------ 配对

    private synchronized void match(Player p) {
        if (p.room != null) {
            return; // 已经在对局中，忽略重复 JOIN
        }
        if (waiting != null && waiting != p && !waiting.closed) {
            Player first = waiting;
            waiting = null;
            Room room = new Room(++roomSeq, first, p);
            first.room = room;
            p.room = room;
            room.start();
        } else {
            waiting = p;
            JsonObject msg = new JsonObject();
            msg.addProperty("type", "WAITING");
            p.send(msg);
            Log.info("玩家#" + p.id + "(" + p.name + ") 进入等待队列");
        }
    }

    private synchronized void removeWaiting(Player p) {
        if (waiting == p) {
            waiting = null;
        }
    }

    // ------------------------------------------------------------------ 房间

    /** 一局对战：两名玩家 */
    private static class Room {
        final int id;
        final Player a;
        final Player b;
        boolean finished = false;

        Room(int id, Player a, Player b) {
            this.id = id;
            this.a = a;
            this.b = b;
        }

        Player other(Player p) {
            return p == a ? b : a;
        }

        synchronized void start() {
            Log.info("房间#" + id + " 开局: " + a.name + " vs " + b.name);
            sendStart(a, b);
            sendStart(b, a);
        }

        private void sendStart(Player to, Player opponent) {
            JsonObject msg = new JsonObject();
            msg.addProperty("type", "START");
            msg.addProperty("opponent", opponent.name);
            to.send(msg);
        }

        /** 转发分数 */
        synchronized void onScore(Player p, int score) {
            if (finished || p.dead) {
                return;
            }
            p.score = score;
            JsonObject msg = new JsonObject();
            msg.addProperty("type", "OPPONENT_SCORE");
            msg.addProperty("score", score);
            other(p).send(msg);
        }

        /** 玩家阵亡 */
        synchronized void onDead(Player p, int score) {
            if (finished || p.dead) {
                return;
            }
            p.dead = true;
            p.score = score;
            Log.info("房间#" + id + " " + p.name + " 阵亡, 得分 " + score);
            JsonObject msg = new JsonObject();
            msg.addProperty("type", "OPPONENT_DEAD");
            msg.addProperty("score", score);
            other(p).send(msg);
            checkFinish();
        }

        /** 玩家断线：还没阵亡的按阵亡处理 */
        synchronized void onLeave(Player p) {
            if (finished) {
                return;
            }
            if (!p.dead) {
                p.dead = true;
                Log.info("房间#" + id + " " + p.name + " 断线, 按阵亡处理, 得分 " + p.score);
                JsonObject msg = new JsonObject();
                msg.addProperty("type", "OPPONENT_LEFT");
                msg.addProperty("score", p.score);
                other(p).send(msg);
            }
            checkFinish();
        }

        /** 双方都阵亡 -> 裁决并发送结果 */
        private void checkFinish() {
            if (finished || !(a.dead && b.dead)) {
                return;
            }
            finished = true;
            Log.info("房间#" + id + " 结束: " + a.name + "=" + a.score + ", " + b.name + "=" + b.score);
            sendResult(a, b);
            sendResult(b, a);
            a.close();
            b.close();
        }

        private void sendResult(Player to, Player opponent) {
            JsonObject msg = new JsonObject();
            msg.addProperty("type", "RESULT");
            msg.addProperty("myScore", to.score);
            msg.addProperty("oppScore", opponent.score);
            msg.addProperty("result", to.score > opponent.score ? "WIN"
                    : to.score < opponent.score ? "LOSE" : "DRAW");
            to.send(msg);
        }
    }

    // ------------------------------------------------------------------ 玩家（一个连接）

    private class Player implements Runnable {
        final int id;
        final Socket socket;
        final BufferedReader in;
        final PrintWriter out;
        String name = "玩家";
        volatile Room room;
        volatile int score = 0;
        volatile boolean dead = false;
        volatile boolean closed = false;

        Player(Socket socket, int id) throws IOException {
            this.socket = socket;
            this.id = id;
            this.in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            // autoFlush=true：println 之后立即发出去
            this.out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
        }

        @Override
        public void run() {
            try {
                String line;
                // 一行就是一条完整 JSON 报文
                while ((line = in.readLine()) != null) {
                    handle(line);
                }
            } catch (IOException e) {
                // 连接被对端重置/关闭，按断线处理
            } finally {
                Log.info("玩家#" + id + "(" + name + ") 断开连接");
                removeWaiting(this);
                Room r = room;
                if (r != null) {
                    r.onLeave(this);
                }
                close();
            }
        }

        private void handle(String line) {
            JsonObject json;
            try {
                json = JsonParser.parseString(line).getAsJsonObject();
            } catch (Exception e) {
                Log.info("玩家#" + id + " 发来无法解析的报文: " + line);
                return;
            }
            String type = json.has("type") ? json.get("type").getAsString() : "";
            switch (type) {
                case "JOIN":
                    if (json.has("name") && !json.get("name").getAsString().trim().isEmpty()) {
                        name = json.get("name").getAsString().trim();
                    }
                    match(this);
                    break;
                case "SCORE":
                    if (room != null && json.has("score")) {
                        room.onScore(this, json.get("score").getAsInt());
                    }
                    break;
                case "DEAD":
                    if (room != null) {
                        int s = json.has("score") ? json.get("score").getAsInt() : score;
                        room.onDead(this, s);
                    }
                    break;
                default:
                    Log.info("玩家#" + id + " 未知报文类型: " + type);
            }
        }

        /** 多线程都会往同一个连接写（转发线程、结算），加锁保证一行不被拆开 */
        synchronized void send(JsonObject msg) {
            if (closed) {
                return;
            }
            out.println(GSON.toJson(msg));
        }

        void close() {
            closed = true;
            try {
                socket.close();
            } catch (IOException ignored) {
            }
        }
    }
}
