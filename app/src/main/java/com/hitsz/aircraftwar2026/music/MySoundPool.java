package com.hitsz.aircraftwar2026.music;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.SoundPool;
import android.util.Log;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 对 SoundPool 的封装：播放短促、对延迟敏感的游戏音效。
 * 音效在构造时一次性预加载，播放时只需要 key。
 * <p>
 * SoundPool 的 load 是异步的：load() 立刻返回，音频在后台解码。
 * 解码完成前调用 play 会没有声音，所以这里用 OnLoadCompleteListener 记录哪些音效已就绪，
 * 没就绪的 play 直接跳过并打日志，而不是悄悄失败。
 */
public class MySoundPool {

    private static final String TAG = "MySoundPool";

    private final SoundPool soundPool;
    private final Map<String, Integer> soundMap = new HashMap<>();
    /** 已经加载（解码）成功的 sampleId，回调在 SoundPool 的内部线程，所以用并发集合 */
    private final Set<Integer> loadedIds = ConcurrentHashMap.newKeySet();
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
        soundPool.setOnLoadCompleteListener((pool, sampleId, status) -> {
            if (status == 0) {
                loadedIds.add(sampleId);
            }
            Log.d(TAG, "load complete sampleId=" + sampleId + " status=" + status);
        });
    }

    /** 预加载一个音效 */
    public void load(String key, int resId) {
        soundMap.put(key, soundPool.load(context, resId, 1));
    }

    /** 这个音效是否已经加载完成、可以播放 */
    public boolean isLoaded(String key) {
        Integer id = soundMap.get(key);
        return id != null && loadedIds.contains(id);
    }

    /**
     * 播放指定音效。
     *
     * @return 播放流的 streamId；0 表示没有播出（没加载完成或播放失败）
     */
    public int play(String key) {
        Integer id = soundMap.get(key);
        if (id == null || !loadedIds.contains(id)) {
            Log.w(TAG, "skip " + key + " (not loaded yet)");
            return 0;
        }
        int streamId = soundPool.play(id, 1f, 1f, 1, 0, 1f);
        // 每次命中都会播放，用 verbose 级别，平时看不到，需要时用 logcat -s MySoundPool:V 查看
        Log.v(TAG, "play " + key + " streamId=" + streamId);
        return streamId;
    }

    public void release() {
        soundPool.release();
        soundMap.clear();
        loadedIds.clear();
    }
}
