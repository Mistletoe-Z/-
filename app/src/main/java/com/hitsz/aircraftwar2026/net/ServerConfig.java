package com.hitsz.aircraftwar2026.net;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.Random;

/**
 * 联网相关的配置：服务端地址、端口、玩家昵称。
 * <p>
 * 服务端地址决定"连到哪里"，协议和代码都不用变：
 * - 模拟器访问电脑本机：10.0.2.2（模拟器里的 localhost 指的是模拟器自己，不是电脑）
 * - 真机和电脑在同一个 WiFi：填电脑的局域网 IP（在电脑上用 ipconfig 查看）
 * - 云服务器：填服务器公网 IP
 */
public final class ServerConfig {

    /** 联机对战（TCP Socket）端口 */
    public static final int BATTLE_PORT = 8888;
    /** 云排行榜（HTTP）端口 */
    public static final int HTTP_PORT = 8080;

    public static final String DEFAULT_HOST = "10.0.2.2";

    private static final String PREFS = "settings";
    private static final String KEY_HOST = "server_host";
    private static final String KEY_NAME = "player_name";

    private ServerConfig() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static String getHost(Context context) {
        String host = prefs(context).getString(KEY_HOST, DEFAULT_HOST);
        return host == null || host.trim().isEmpty() ? DEFAULT_HOST : host.trim();
    }

    public static void setHost(Context context, String host) {
        prefs(context).edit().putString(KEY_HOST, host == null ? "" : host.trim()).apply();
    }

    /** 昵称；第一次使用时随机生成一个，之后保存下来 */
    public static String getNickname(Context context) {
        SharedPreferences p = prefs(context);
        String name = p.getString(KEY_NAME, null);
        if (name == null || name.trim().isEmpty()) {
            name = "玩家" + (1000 + new Random().nextInt(9000));
            p.edit().putString(KEY_NAME, name).apply();
        }
        return name.trim();
    }

    public static void setNickname(Context context, String name) {
        if (name != null && !name.trim().isEmpty()) {
            prefs(context).edit().putString(KEY_NAME, name.trim()).apply();
        }
    }

    /** 云排行榜接口的根地址，例如 http://10.0.2.2:8080 */
    public static String httpBase(Context context) {
        return "http://" + getHost(context) + ":" + HTTP_PORT;
    }
}
