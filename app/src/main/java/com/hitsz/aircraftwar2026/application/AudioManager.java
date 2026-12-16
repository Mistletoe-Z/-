package com.hitsz.aircraftwar2026.application;

import android.content.Context;
import android.util.Log;

import com.hitsz.aircraftwar2026.R;
import com.hitsz.aircraftwar2026.music.MyMediaPlayer;
import com.hitsz.aircraftwar2026.music.MySoundPool;

/**
 * 音频总管理（单例，对外接口与 Windows 版一致，飞机/道具类无需改动）。
 * 内部用 MyMediaPlayer 播背景音乐、MySoundPool 播音效，并受「音乐开关」控制。
 */
public class AudioManager {
    private static final AudioManager instance = new AudioManager();

    private MyMediaPlayer bgm;
    private MyMediaPlayer bossBgm;
    private MySoundPool soundPool;

    private boolean musicEnabled = true;
    /** 当前这局游戏是否「想要」放背景音乐，游戏结束/退出后置 false */
    private boolean bgmWanted = false;
    private boolean bossPlaying = false;

    private AudioManager() {}

    public static AudioManager getInstance() {
        return instance;
    }

    /** 创建播放器并预加载音效（进入游戏时调用，传 Activity 也只保存 ApplicationContext） */
    public synchronized void init(Context context, boolean musicEnabled) {
        release();
        this.musicEnabled = musicEnabled;
        bgm = new MyMediaPlayer(context, R.raw.bgm);
        bossBgm = new MyMediaPlayer(context, R.raw.bgm_boss);
        soundPool = new MySoundPool(context);
        soundPool.load("bullet_hit", R.raw.bullet_hit);
        soundPool.load("bomb", R.raw.bomb_explosion);
        soundPool.load("supply", R.raw.get_supply);
        soundPool.load("game_over", R.raw.game_over);
    }

    /** 普通背景音乐当前是否正在播放（供测试和界面查询） */
    public synchronized boolean isNormalBgmPlaying() {
        return bgm != null && bgm.isPlaying();
    }

    /** Boss 背景音乐当前是否正在播放 */
    public synchronized boolean isBossBgmPlaying() {
        return bossBgm != null && bossBgm.isPlaying();
    }

    public synchronized void setMusicEnabled(boolean enabled) {
        this.musicEnabled = enabled;
        if (!enabled) {
            pauseAll();
        } else {
            resumeAll();
        }
    }

    // ---------- 背景音乐 ----------

    /** 播放普通 BGM */
    public synchronized void playNormalBGM() {
        bgmWanted = true;
        bossPlaying = false;
        if (bossBgm != null) {
            bossBgm.release();
        }
        if (musicEnabled && bgm != null) {
            bgm.start();
        }
    }

    public synchronized void stopNormalBGM() {
        if (bgm != null) {
            bgm.release();
        }
    }

    /** 播放 Boss BGM，同时暂停普通 BGM */
    public synchronized void playBossBGM() {
        if (!bgmWanted || bossPlaying) {
            return;
        }
        bossPlaying = true;
        Log.d("Audio", "Boss 出现：暂停普通 BGM，播放 Boss BGM");
        if (bgm != null) {
            bgm.pause();
        }
        if (musicEnabled && bossBgm != null) {
            bossBgm.start();
        }
    }

    /** 停止 Boss BGM，自动恢复普通 BGM（从暂停处继续） */
    public synchronized void stopBossBGM() {
        if (!bossPlaying) {
            return;
        }
        bossPlaying = false;
        Log.d("Audio", "Boss 消失：停止 Boss BGM，恢复普通 BGM");
        if (bossBgm != null) {
            bossBgm.release();
        }
        if (bgmWanted && musicEnabled && bgm != null) {
            if (bgm.hasPlayer()) {
                bgm.resume();
            } else {
                bgm.start();
            }
        }
    }

    /** Activity 切到后台时暂停全部背景音乐 */
    public synchronized void pauseAll() {
        if (bgm != null) {
            bgm.pause();
        }
        if (bossBgm != null) {
            bossBgm.pause();
        }
    }

    /** 回到前台时恢复（受音乐开关与「这局还在进行」约束） */
    public synchronized void resumeAll() {
        if (!bgmWanted || !musicEnabled) {
            return;
        }
        if (bossPlaying) {
            if (bossBgm != null) {
                if (bossBgm.hasPlayer()) {
                    bossBgm.resume();
                } else {
                    bossBgm.start();
                }
            }
        } else if (bgm != null) {
            if (bgm.hasPlayer()) {
                bgm.resume();
            } else {
                bgm.start();
            }
        }
    }

    /** 一局游戏结束：停掉所有背景音乐 */
    public synchronized void stopAllBGM() {
        bgmWanted = false;
        bossPlaying = false;
        if (bgm != null) {
            bgm.release();
        }
        if (bossBgm != null) {
            bossBgm.release();
        }
    }

    // ---------- 音效 ----------

    public void playGetSupplySound() {
        playEffect("supply");
    }

    public void gameoverSound() {
        playEffect("game_over");
    }

    public void bullethitSound() {
        playEffect("bullet_hit");
    }

    public void bombSound() {
        playEffect("bomb");
    }

    /** 最近一次音效的播放流 id（0 表示没播出），供测试检查 */
    private volatile int lastEffectStreamId = 0;

    public int getLastEffectStreamId() {
        return lastEffectStreamId;
    }

    private synchronized void playEffect(String key) {
        if (musicEnabled && soundPool != null) {
            lastEffectStreamId = soundPool.play(key);
        }
    }

    /** 释放所有音频资源 */
    public synchronized void release() {
        bgmWanted = false;
        bossPlaying = false;
        if (bgm != null) {
            bgm.release();
            bgm = null;
        }
        if (bossBgm != null) {
            bossBgm.release();
            bossBgm = null;
        }
        if (soundPool != null) {
            soundPool.release();
            soundPool = null;
        }
    }
}
