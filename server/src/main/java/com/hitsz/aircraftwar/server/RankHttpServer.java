package com.hitsz.aircraftwar.server;

import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Executors;

/**
 * 云排行榜 HTTP 服务（JDK 自带的 com.sun.net.httpserver.HttpServer，零依赖）。
 * <p>
 * 一个路由 /api/ranks，按请求方法分流（请求—响应模式，非实时）：
 * <pre>
 * POST /api/ranks                          上传成绩
 *      请求体 {"name":"张三","score":980,"difficulty":"EASY"}
 *      响应   {"code":200}   参数不合法时 {"code":400,"msg":"..."}
 * GET  /api/ranks?difficulty=EASY&limit=20 查询榜单，按分数降序
 *      响应   [{"name":"张三","score":980,"difficulty":"EASY","time":"12-16 18:30"}, ...]
 * </pre>
 */
public class RankHttpServer {

    private static final Gson GSON = new Gson();
    private static final Set<String> DIFFICULTIES = Set.of("EASY", "NORMAL", "HARD");
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("MM-dd HH:mm");
    private static final int DEFAULT_LIMIT = 20;
    private static final int MAX_LIMIT = 100;

    private final int port;
    private final RankStore store;

    public RankHttpServer(int port, RankStore store) {
        this.port = port;
        this.store = store;
    }

    public void start() throws IOException {
        // 第二个参数 backlog=0 表示用系统默认值
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/api/ranks", this::handleRanks);
        // 多个请求并发处理
        server.setExecutor(Executors.newFixedThreadPool(4));
        server.start();
        Log.info("云排行榜服务已启动，监听 HTTP 端口 " + port + "  (POST/GET /api/ranks)");
    }

    private void handleRanks(HttpExchange ex) throws IOException {
        try {
            String method = ex.getRequestMethod();
            if ("POST".equals(method)) {
                handlePost(ex);
            } else if ("GET".equals(method)) {
                handleGet(ex);
            } else {
                reply(ex, 405, "{\"code\":405,\"msg\":\"只支持 GET 和 POST\"}");
            }
        } catch (SQLException e) {
            Log.info("数据库错误: " + e.getMessage());
            reply(ex, 500, "{\"code\":500,\"msg\":\"服务器内部错误\"}");
        } finally {
            ex.close();
        }
    }

    /** POST：解析 JSON -> 校验 -> 入库 */
    private void handlePost(HttpExchange ex) throws IOException, SQLException {
        String body = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        RankEntry entry;
        try {
            entry = GSON.fromJson(body, RankEntry.class);
        } catch (JsonSyntaxException e) {
            entry = null;
        }
        String error = validate(entry);
        if (error != null) {
            Log.info("拒绝上传: " + error + "  body=" + body);
            reply(ex, 400, GSON.toJson(Map.of("code", 400, "msg", error)));
            return;
        }
        entry.name = entry.name.trim();
        entry.time = LocalDateTime.now().format(TIME_FMT); // 时间由服务端生成，防止客户端伪造
        store.insert(entry);
        Log.info("收到成绩: " + entry.name + " " + entry.score + " (" + entry.difficulty + ")");
        reply(ex, 200, "{\"code\":200}");
    }

    /** GET：按分数降序返回榜单 */
    private void handleGet(HttpExchange ex) throws IOException, SQLException {
        Map<String, String> q = parseQuery(ex.getRequestURI().getRawQuery());
        String difficulty = q.get("difficulty");
        if (difficulty != null && !DIFFICULTIES.contains(difficulty)) {
            reply(ex, 400, "{\"code\":400,\"msg\":\"difficulty 只能是 EASY / NORMAL / HARD\"}");
            return;
        }
        int limit = DEFAULT_LIMIT;
        try {
            if (q.containsKey("limit")) {
                limit = Math.max(1, Math.min(MAX_LIMIT, Integer.parseInt(q.get("limit"))));
            }
        } catch (NumberFormatException ignored) {
        }
        List<RankEntry> list = store.query(difficulty, limit);
        reply(ex, 200, GSON.toJson(list));
    }

    /** 参数校验：返回 null 表示通过 */
    private static String validate(RankEntry e) {
        if (e == null) {
            return "请求体不是合法的 JSON";
        }
        if (e.name == null || e.name.trim().isEmpty() || e.name.trim().length() > 20) {
            return "name 不能为空且不超过 20 个字符";
        }
        if (e.score < 0 || e.score > 10_000_000) {
            return "score 不合法";
        }
        if (e.difficulty == null || !DIFFICULTIES.contains(e.difficulty)) {
            return "difficulty 只能是 EASY / NORMAL / HARD";
        }
        return null;
    }

    private static Map<String, String> parseQuery(String raw) {
        Map<String, String> map = new HashMap<>();
        if (raw == null || raw.isEmpty()) {
            return map;
        }
        for (String pair : raw.split("&")) {
            int i = pair.indexOf('=');
            String k = i < 0 ? pair : pair.substring(0, i);
            String v = i < 0 ? "" : pair.substring(i + 1);
            map.put(URLDecoder.decode(k, StandardCharsets.UTF_8), URLDecoder.decode(v, StandardCharsets.UTF_8));
        }
        return map;
    }

    private static void reply(HttpExchange ex, int status, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().add("Content-Type", "application/json; charset=UTF-8");
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes); // 写完必须关闭流，否则客户端会一直等
        }
    }
}
