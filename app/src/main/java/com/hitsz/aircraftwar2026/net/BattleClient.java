package com.hitsz.aircraftwar2026.net;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 联机对战客户端（TCP Socket 长连接）。
 * <p>
 * 遵守 Android 网络编程的三条硬约束：
 * 1. 声明了 INTERNET 权限（AndroidManifest.xml）；
 * 2. 主线程不能联网：连接和接收在专用子线程里，发送交给单线程的 writer 线程池；
 * 3. 子线程不能碰 UI：收到的消息统一用主线程 Handler 投递给 {@link Listener}。
 * <p>
 * 报文约定：一行一条 JSON（println 发、readLine 收，换行就是"一条消息"的边界），
 * 详见服务端 BattleServer 的注释。
 */
public class BattleClient {

    private static final String TAG = "Battle";

    /** 所有回调都在主线程执行，可以直接更新界面 */
    public interface Listener {
        /** 已连上服务器，正在等待对手 */
        void onWaiting();

        /** 对手就位，对局开始 */
        void onStart(String opponentName);

        /** 对手分数更新 */
        void onOpponentScore(int score);

        /** 对手阵亡 */
        void onOpponentDead(int score);

        /** 对手断线（按阵亡处理） */
        void onOpponentLeft(int score);

        /** 双方都结束，最终结果；result 为 WIN / LOSE / DRAW */
        void onResult(int myScore, int oppScore, String result);

        /** 连接失败或中途断开 */
        void onError(String message);
    }

    private final Listener listener;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    /** 所有发送都排进这个单线程队列，保证顺序且不阻塞游戏线程 */
    private final ExecutorService writer = Executors.newSingleThreadExecutor();

    private volatile Socket socket;
    private volatile PrintWriter out;
    private volatile boolean closed = false;
    /** 已经收到最终结果，之后连接被服务端关闭属于正常现象 */
    private volatile boolean finished = false;

    public BattleClient(Listener listener) {
        this.listener = listener;
    }

    // ------------------------------------------------------------------ 连接与接收

    /** 在子线程里连接服务器、加入匹配，并一直接收服务端消息 */
    public void connect(String host, int port, String playerName) {
        Thread t = new Thread(() -> run(host, port, playerName), "battle-client");
        t.start();
    }

    private void run(String host, int port, String playerName) {
        Socket s = new Socket();
        try {
            s.connect(new InetSocketAddress(host, port), 5000);
            if (closed) {
                s.close();
                return;
            }
            socket = s;
            BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
            out = new PrintWriter(new OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8), true);

            // 加入匹配
            JSONObject join = new JSONObject();
            join.put("type", "JOIN");
            join.put("name", playerName);
            sendNow(join);

            String line;
            while ((line = in.readLine()) != null) {
                handle(line);
            }
            if (!closed && !finished) {
                postError("与服务器的连接已断开");
            }
        } catch (IOException | JSONException e) {
            if (!closed && !finished) {
                Log.w(TAG, "连接异常", e);
                postError("连接服务器失败：" + host + ":" + port + "\n请确认服务端已启动、地址正确");
            }
        } finally {
            closeSocket();
        }
    }

    /** 处理一条服务端报文（在接收子线程里），转到主线程回调 */
    private void handle(String line) {
        Log.d(TAG, "recv " + line);
        try {
            JSONObject json = new JSONObject(line);
            String type = json.optString("type");
            switch (type) {
                case "WAITING":
                    mainHandler.post(listener::onWaiting);
                    break;
                case "START": {
                    String opponent = json.optString("opponent", "对手");
                    mainHandler.post(() -> listener.onStart(opponent));
                    break;
                }
                case "OPPONENT_SCORE": {
                    int score = json.optInt("score");
                    mainHandler.post(() -> listener.onOpponentScore(score));
                    break;
                }
                case "OPPONENT_DEAD": {
                    int score = json.optInt("score");
                    mainHandler.post(() -> listener.onOpponentDead(score));
                    break;
                }
                case "OPPONENT_LEFT": {
                    int score = json.optInt("score");
                    mainHandler.post(() -> listener.onOpponentLeft(score));
                    break;
                }
                case "RESULT": {
                    finished = true;
                    int my = json.optInt("myScore");
                    int opp = json.optInt("oppScore");
                    String result = json.optString("result");
                    mainHandler.post(() -> listener.onResult(my, opp, result));
                    break;
                }
                default:
                    Log.w(TAG, "未知报文: " + line);
            }
        } catch (JSONException e) {
            Log.w(TAG, "无法解析的报文: " + line, e);
        }
    }

    private void postError(String message) {
        mainHandler.post(() -> listener.onError(message));
    }

    // ------------------------------------------------------------------ 发送

    /** 我的分数变了（可在任意线程调用，不会阻塞调用者） */
    public void sendScore(int score) {
        sendAsync("SCORE", score);
    }

    /** 我阵亡了，附带最终分数 */
    public void sendDead(int score) {
        sendAsync("DEAD", score);
    }

    private void sendAsync(String type, int score) {
        if (closed) {
            return;
        }
        try {
            JSONObject json = new JSONObject();
            json.put("type", type);
            json.put("score", score);
            writer.execute(() -> sendNow(json));
        } catch (JSONException | java.util.concurrent.RejectedExecutionException ignored) {
        }
    }

    private void sendNow(JSONObject json) {
        PrintWriter w = out;
        if (w != null && !closed) {
            String line = json.toString(); // 单行，不含换行
            Log.d(TAG, "send " + line);
            w.println(line);
        }
    }

    // ------------------------------------------------------------------ 关闭

    /** 主动离开（可在主线程调用） */
    public void close() {
        closed = true;
        writer.shutdown();
        // Socket 的关闭放到子线程，避免在主线程做网络相关操作
        new Thread(this::closeSocket, "battle-close").start();
    }

    private void closeSocket() {
        Socket s = socket;
        if (s != null) {
            try {
                s.close();
            } catch (IOException ignored) {
            }
        }
    }
}
