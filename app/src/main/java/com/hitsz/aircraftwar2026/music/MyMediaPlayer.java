package com.hitsz.aircraftwar2026.music;

import android.content.Context;
import android.media.MediaPlayer;
import android.util.Log;

/**
 * 对 MediaPlayer 的封装：播放时间较长的背景音乐（普通 BGM、Boss BGM）。
 * 一个对象对应一首循环播放的曲子，音频逻辑与 Activity/游戏逻辑解耦。
 */
public class MyMediaPlayer {
    private static final String TAG = "MyMediaPlayer";

    private final Context context;   // ApplicationContext
    private final int resId;
    private MediaPlayer player;

    public MyMediaPlayer(Context context, int resId) {
        this.context = context.getApplicationContext();
        this.resId = resId;
    }

    /** 从头开始循环播放 */
    public synchronized void start() {
        release();
        try {
            // create 把 构造 + setDataSource + prepare 三步合并
            player = MediaPlayer.create(context, resId);
            if (player == null) {
                Log.e(TAG, "MediaPlayer.create failed, res=" + resId);
                return;
            }
            player.setLooping(true);
            player.start();
        } catch (Exception e) {
            Log.e(TAG, "start error", e);
        }
    }

    /** 暂停（可 resume 继续） */
    public synchronized void pause() {
        try {
            if (player != null && player.isPlaying()) {
                player.pause();
            }
        } catch (IllegalStateException e) {
            Log.w(TAG, "pause error", e);
        }
    }

    /** 从暂停处继续 */
    public synchronized void resume() {
        try {
            if (player != null && !player.isPlaying()) {
                player.start();
            }
        } catch (IllegalStateException e) {
            Log.w(TAG, "resume error", e);
        }
    }

    public synchronized boolean isPlaying() {
        try {
            return player != null && player.isPlaying();
        } catch (IllegalStateException e) {
            return false;
        }
    }

    public synchronized boolean hasPlayer() {
        return player != null;
    }

    /** 彻底释放资源 */
    public synchronized void release() {
        if (player != null) {
            try {
                player.stop();
            } catch (IllegalStateException ignored) {
            }
            player.release();
            player = null;
        }
    }
}
