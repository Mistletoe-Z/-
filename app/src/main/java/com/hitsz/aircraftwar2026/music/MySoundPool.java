package com.hitsz.aircraftwar2026.music;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.SoundPool;

import java.util.HashMap;
import java.util.Map;

/**
 * 对 SoundPool 的封装：播放短促、对延迟敏感的游戏音效。
 * 音效在构造时一次性预加载，播放时只需要 key。
 */
public class MySoundPool {

    private final SoundPool soundPool;
    private final Map<String, Integer> soundMap = new HashMap<>();
    private final Context context;

    public MySoundPool(Context context) {
        this.context = context.getApplicationContext();
        AudioAttributes attributes = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build();
        soundPool = new SoundPool.Builder()
                .setMaxStreams(8)
                .setAudioAttributes(attributes)
                .build();
    }

    /** 预加载一个音效 */
    public void load(String key, int resId) {
        soundMap.put(key, soundPool.load(context, resId, 1));
    }

    /** 播放指定音效，没加载完成时静默跳过 */
    public void play(String key) {
        Integer id = soundMap.get(key);
        if (id != null) {
            soundPool.play(id, 1f, 1f, 1, 0, 1f);
        }
    }

    public void release() {
        soundPool.release();
        soundMap.clear();
    }
}
