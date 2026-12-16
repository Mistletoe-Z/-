package com.hitsz.aircraftwar.server;

/**
 * 服务端入口：同时提供
 * - 联机对战（TCP Socket，默认 8888）
 * - 云排行榜（HTTP，默认 8080，数据存 SQLite 文件）
 * 用法: ServerMain [对战端口] [HTTP端口] [数据库文件]
 */
public class ServerMain {

    public static void main(String[] args) throws Exception {
        int battlePort = args.length > 0 ? Integer.parseInt(args[0]) : 8888;
        int httpPort = args.length > 1 ? Integer.parseInt(args[1]) : 8080;
        String dbPath = args.length > 2 ? args[2] : "ranks.db";

        // 云排行榜：HttpServer 自己有后台线程，start() 立即返回
        RankStore store = new RankStore(dbPath);
        new RankHttpServer(httpPort, store).start();
        Log.info("云排行榜数据库: " + new java.io.File(dbPath).getAbsolutePath());

        // 联机对战：accept() 会一直阻塞，放进单独线程
        BattleServer battle = new BattleServer(battlePort);
        Thread battleThread = new Thread(() -> {
            try {
                battle.start();
            } catch (Exception e) {
                e.printStackTrace();
                System.exit(1);
            }
        }, "battle-server");
        battleThread.start();
    }
}
