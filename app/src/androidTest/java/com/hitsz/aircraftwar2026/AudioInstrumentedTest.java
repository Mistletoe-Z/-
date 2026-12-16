package com.hitsz.aircraftwar2026;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.hitsz.aircraftwar2026.aircraft.AbstractAircraft;
import com.hitsz.aircraftwar2026.aircraft.HeroAircraft;
import com.hitsz.aircraftwar2026.application.AudioManager;
import com.hitsz.aircraftwar2026.application.ImageManager;
import com.hitsz.aircraftwar2026.factory.BossEnemyFactory;
import com.hitsz.aircraftwar2026.music.MyMediaPlayer;
import com.hitsz.aircraftwar2026.music.MySoundPool;
import com.hitsz.aircraftwar2026.props.Bombbonus;

import java.util.ArrayList;

import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * 音乐音效的真机/模拟器测试（实验三的功能：MediaPlayer 播背景音乐，SoundPool 播音效）。
 * 直接驱动音频封装类，不依赖游戏里"碰巧"触发某个道具或 Boss，保证 4 个音效和 Boss 音乐都被覆盖。
 */
@RunWith(AndroidJUnit4.class)
public class AudioInstrumentedTest {

    private final Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();

    @After
    public void tearDown() {
        AudioManager.getInstance().release();
    }

    /** 等待条件成立，最多 timeoutMs 毫秒 */
    private interface Condition {
        boolean ok();
    }

    private static boolean waitFor(Condition c, long timeoutMs) throws InterruptedException {
        long end = System.currentTimeMillis() + timeoutMs;
        while (System.currentTimeMillis() < end) {
            if (c.ok()) {
                return true;
            }
            Thread.sleep(50);
        }
        return c.ok();
    }

    // ------------------------------------------------------------ SoundPool：4 个音效

    @Test
    public void allFourSoundEffectsLoadAndPlay() throws InterruptedException {
        MySoundPool pool = new MySoundPool(context);
        pool.load("bullet_hit", R.raw.bullet_hit);
        pool.load("bomb", R.raw.bomb_explosion);
        pool.load("supply", R.raw.get_supply);
        pool.load("game_over", R.raw.game_over);

        String[] keys = {"bullet_hit", "bomb", "supply", "game_over"};
        for (String key : keys) {
            // load 是异步的，先等它解码完成
            assertTrue(key + " 没有在 5 秒内加载完成", waitFor(() -> pool.isLoaded(key), 5000));
        }
        for (String key : keys) {
            int streamId = pool.play(key);
            assertTrue(key + " 播放失败，streamId=" + streamId, streamId > 0);
        }
        pool.release();
    }

    @Test
    public void effectBeforeLoadedIsSkippedNotCrash() {
        MySoundPool pool = new MySoundPool(context);
        // 没 load 过的 key：不应崩溃，返回 0 表示没有播出
        assertEquals(0, pool.play("not_exist"));
        pool.release();
    }

    // ------------------------------------------------------------ MediaPlayer：背景音乐

    @Test
    public void backgroundMusicStartPauseResume() {
        MyMediaPlayer player = new MyMediaPlayer(context, R.raw.bgm);
        player.start();
        assertTrue("开始后应在播放", player.isPlaying());
        player.pause();
        assertFalse("暂停后不应在播放", player.isPlaying());
        player.resume();
        assertTrue("恢复后应继续播放", player.isPlaying());
        player.release();
        assertFalse("释放后不应在播放", player.isPlaying());
    }

    // ------------------------------------------------------------ AudioManager：Boss 音乐切换

    @Test
    public void bossMusicSwitchesAndRestoresNormalMusic() {
        AudioManager am = AudioManager.getInstance();
        am.init(context, true);

        am.playNormalBGM();
        assertTrue("普通 BGM 应在播放", am.isNormalBgmPlaying());
        assertFalse(am.isBossBgmPlaying());

        // Boss 出现：暂停普通 BGM，播放 Boss BGM
        am.playBossBGM();
        assertTrue("Boss BGM 应在播放", am.isBossBgmPlaying());
        assertFalse("Boss 出现时普通 BGM 应被暂停", am.isNormalBgmPlaying());

        // Boss 消失：停止 Boss BGM，普通 BGM 恢复
        am.stopBossBGM();
        assertFalse("Boss 消失后 Boss BGM 应停止", am.isBossBgmPlaying());
        assertTrue("Boss 消失后普通 BGM 应恢复", am.isNormalBgmPlaying());

        // 一局结束：全部停止
        am.stopAllBGM();
        assertFalse(am.isNormalBgmPlaying());
        assertFalse(am.isBossBgmPlaying());
    }

    @Test
    public void backgroundMusicPausesWhenActivityGoesToBackground() {
        AudioManager am = AudioManager.getInstance();
        am.init(context, true);
        am.playNormalBGM();
        assertTrue(am.isNormalBgmPlaying());

        am.pauseAll();   // Activity.onPause
        assertFalse("切到后台应暂停", am.isNormalBgmPlaying());
        am.resumeAll();  // Activity.onResume
        assertTrue("回到前台应恢复", am.isNormalBgmPlaying());
    }

    // ------------------------------------------------------------ 游戏类 -> 音频 的接线

    /** Boss 工厂生成 Boss 时切到 Boss 音乐，Boss 被击毁后恢复普通音乐（走的是游戏里真实的类） */
    @Test
    public void bossSpawnAndDeathDriveTheBossMusic() {
        ImageManager.init(context);
        AudioManager am = AudioManager.getInstance();
        am.init(context, true);
        am.playNormalBGM();
        assertTrue(am.isNormalBgmPlaying());

        AbstractAircraft boss = new BossEnemyFactory().createAircraft();   // 工厂里会调用 playBossBGM
        assertTrue("Boss 生成后应播放 Boss BGM", am.isBossBgmPlaying());
        assertFalse("Boss 生成后普通 BGM 应暂停", am.isNormalBgmPlaying());

        boss.vanish();                                                      // 击毁时会调用 stopBossBGM
        assertFalse("Boss 被击毁后 Boss BGM 应停止", am.isBossBgmPlaying());
        assertTrue("Boss 被击毁后普通 BGM 应恢复", am.isNormalBgmPlaying());
    }

    /** 英雄机吃到炸弹道具时播放爆炸音效 */
    @Test
    public void bombPropPlaysExplosionSound() throws InterruptedException {
        ImageManager.init(context);
        AudioManager am = AudioManager.getInstance();
        am.init(context, true);

        Bombbonus bomb = new Bombbonus(100, 100, 0, 5);
        // 音效是异步加载的：加载完成前 play 会返回 0，所以反复尝试直到播出或超时
        boolean played = waitFor(() -> {
            bomb.active(HeroAircraft.getInstance(), new ArrayList<>());
            return am.getLastEffectStreamId() > 0;
        }, 5000);
        assertTrue("炸弹道具生效时应播放爆炸音效", played);
    }

    // ------------------------------------------------------------ 音乐开关

    @Test
    public void musicSwitchOffPlaysNothing() {
        AudioManager am = AudioManager.getInstance();
        am.init(context, false);   // 开关关闭
        am.playNormalBGM();
        assertFalse("开关关闭时不应播放背景音乐", am.isNormalBgmPlaying());
        am.playBossBGM();
        assertFalse("开关关闭时不应播放 Boss 音乐", am.isBossBgmPlaying());
    }

    @Test
    public void musicSwitchTurnedOnLaterStartsPlaying() {
        AudioManager am = AudioManager.getInstance();
        am.init(context, false);
        am.playNormalBGM();
        assertFalse(am.isNormalBgmPlaying());

        am.setMusicEnabled(true);
        assertTrue("打开开关后应开始播放", am.isNormalBgmPlaying());
        am.setMusicEnabled(false);
        assertFalse("关闭开关后应停止播放", am.isNormalBgmPlaying());
    }
}
