package com.hitsz.aircraftwar2026.net;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.hitsz.aircraftwar2026.dao.Record;

import java.io.IOException;
import java.net.SocketTimeoutException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.HttpUrl;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

/**
 * 云排行榜客户端（HTTP 请求—响应模式，非实时）。
 * <p>
 * 固定套路：建客户端 → 造请求 → newCall 拿到 Call → enqueue 异步回调。
 * - enqueue 会自动在子线程里联网，不会阻塞主线程；
 * - onResponse / onFailure 也在子线程，所以这里统一用主线程 Handler 把结果送回，
 *   调用方的回调里可以直接更新界面。
 * <p>
 * 两个接口（与服务端 RankHttpServer 对应）：
 * POST /api/ranks  上传成绩  {"name":"张三","score":980,"difficulty":"EASY"}
 * GET  /api/ranks?difficulty=EASY&limit=50  查询榜单（服务端已按分数降序）
 */
public final class CloudRankClient {

    /** 上传结果（主线程回调） */
    public interface UploadCallback {
        void onResult(boolean success, String message);
    }

    /** 查询结果（主线程回调） */
    public interface FetchCallback {
        void onSuccess(List<Record> records);

        void onFailure(String message);
    }

    /** 与服务端约定的 JSON 数据格式 */
    private static class RankDto {
        String name;
        int score;
        String difficulty;
        String time;

        RankDto(String name, int score, String difficulty) {
            this.name = name;
            this.score = score;
            this.difficulty = difficulty;
        }
    }

    // OkHttpClient 全局复用一个实例（内部有连接池，每次 new 一个很浪费）
    private static final OkHttpClient CLIENT = new OkHttpClient.Builder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .writeTimeout(8, TimeUnit.SECONDS)
            .build();
    private static final MediaType JSON = MediaType.parse("application/json; charset=utf-8");
    private static final Gson GSON = new Gson();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private CloudRankClient() {
    }

    /** 上传一条成绩 */
    public static void upload(Context context, String name, int score, String difficulty, UploadCallback cb) {
        HttpUrl url = HttpUrl.parse(ServerConfig.httpBase(context) + "/api/ranks");
        if (url == null) {
            MAIN.post(() -> cb.onResult(false, "服务器地址格式不正确"));
            return;
        }
        String json = GSON.toJson(new RankDto(name, score, difficulty));
        Request request = new Request.Builder()
                .url(url)
                .post(RequestBody.create(json, JSON))
                .build();

        CLIENT.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                String msg = describe(e);
                MAIN.post(() -> cb.onResult(false, msg));
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                try (Response r = response) {
                    boolean ok = r.isSuccessful();
                    String msg = ok ? "ok" : "服务器返回 " + r.code();
                    MAIN.post(() -> cb.onResult(ok, msg));
                }
            }
        });
    }

    /** 拉取某个难度的榜单（最多 50 条） */
    public static void fetch(Context context, String difficulty, FetchCallback cb) {
        HttpUrl base = HttpUrl.parse(ServerConfig.httpBase(context) + "/api/ranks");
        if (base == null) {
            MAIN.post(() -> cb.onFailure("服务器地址格式不正确"));
            return;
        }
        HttpUrl url = base.newBuilder()
                .addQueryParameter("difficulty", difficulty)
                .addQueryParameter("limit", "50")
                .build();
        Request request = new Request.Builder().url(url).get().build();

        CLIENT.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                String msg = describe(e);
                MAIN.post(() -> cb.onFailure(msg));
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                try (Response r = response) {
                    if (!r.isSuccessful() || r.body() == null) {
                        String msg = "服务器返回 " + r.code();
                        MAIN.post(() -> cb.onFailure(msg));
                        return;
                    }
                    // r.body().string() 拿到的是 JSON 数组字符串
                    String body = r.body().string();
                    List<RankDto> dtos = GSON.fromJson(body, new TypeToken<List<RankDto>>() {
                    }.getType());
                    List<Record> list = new ArrayList<>();
                    if (dtos != null) {
                        for (RankDto d : dtos) {
                            list.add(new Record(d.name, d.score, d.time == null ? "" : d.time));
                        }
                    }
                    MAIN.post(() -> cb.onSuccess(list));
                } catch (RuntimeException e) {
                    // JSON 格式不对等
                    MAIN.post(() -> cb.onFailure("数据解析失败"));
                }
            }
        });
    }

    private static String describe(IOException e) {
        if (e instanceof SocketTimeoutException) {
            return "连接超时";
        }
        return "无法连接到服务器";
    }
}
