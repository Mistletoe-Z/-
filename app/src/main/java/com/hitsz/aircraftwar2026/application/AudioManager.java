package com.hitsz.aircraftwar2026.application;

import android.content.Context;

/**
 * 音频管理占位（实验二阶段）。
 * 飞机、道具类里已经通过 AudioManager.getInstance() 调用音频接口，
 * 这里先保留同样的接口但什么都不做，实验三再换成 MediaPlayer / SoundPool 的真实现，
 * 这样飞机、道具类不用再改。
 */
public class AudioManager {
    private static final AudioManager instance = new AudioManager();

    private AudioManager() {}

    public static AudioManager getInstance() {
        return instance;
    }

    public void init(Context context, boolean musicEnabled) {}
    public void setMusicEnabled(boolean enabled) {}
    public void playNormalBGM() {}
    public void stopNormalBGM() {}
    public void playBossBGM() {}
    public void stopBossBGM() {}
    public void pauseAll() {}
    public void resumeAll() {}
    public void stopAllBGM() {}
    public void playGetSupplySound() {}
    public void gameoverSound() {}
    public void bullethitSound() {}
    public void bombSound() {}
    public void release() {}
}
