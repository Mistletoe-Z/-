package com.hitsz.aircraftwar.server;

/**
 * 服务端入口：同时提供
 * - 联机对战（TCP Socket，默认 8888）
 * - 云排行榜（HTTP，默认 8080，阶段二加入）
 * 用法: ServerMain [对战端口] [HTTP端口]
 */
public class ServerMain {

    public static void main(String[] args) throws Exception {
        int battlePort = args.length > 0 ? Integer.parseInt(args[0]) : 8888;

        BattleServer battle = new BattleServer(battlePort);
        // accept() 会一直阻塞，放进单独线程；主线程留给后续其他服务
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
