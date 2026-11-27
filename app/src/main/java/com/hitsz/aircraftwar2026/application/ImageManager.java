package com.hitsz.aircraftwar2026.application;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;

import com.hitsz.aircraftwar2026.R;
import com.hitsz.aircraftwar2026.aircraft.BossEnemy;
import com.hitsz.aircraftwar2026.aircraft.EliteEnemy;
import com.hitsz.aircraftwar2026.aircraft.EliteEnemyPro;
import com.hitsz.aircraftwar2026.aircraft.HeroAircraft;
import com.hitsz.aircraftwar2026.aircraft.JokerEnemy;
import com.hitsz.aircraftwar2026.aircraft.MobEnemy;
import com.hitsz.aircraftwar2026.bullet.EnemyBullet;
import com.hitsz.aircraftwar2026.bullet.HeroBullet;
import com.hitsz.aircraftwar2026.props.Bloodbonus;
import com.hitsz.aircraftwar2026.props.Bombbonus;
import com.hitsz.aircraftwar2026.props.FirePowerbonus;
import com.hitsz.aircraftwar2026.props.Frozenbonus;
import com.hitsz.aircraftwar2026.props.SuperFirebonus;

import java.util.HashMap;
import java.util.Map;

/**
 * 综合管理图片的加载、访问。
 * Windows 版用 ImageIO.read 读文件，Android 版改为 BitmapFactory + res/drawable 资源 id。
 * 图片只在第一次 init 时解码并缓存，游戏循环里不再解码（避免卡顿/OOM）。
 */
public class ImageManager {

    private static final Map<String, Bitmap> CLASSNAME_IMAGE_MAP = new HashMap<>();

    public static Bitmap BACKGROUND_IMAGE;
    public static Bitmap BACKGROUND_IMAGE2;
    public static Bitmap BACKGROUND_IMAGE3;
    public static Bitmap HERO_IMAGE;
    public static Bitmap HERO_BULLET_IMAGE;
    public static Bitmap ENEMY_BULLET_IMAGE;
    public static Bitmap MOB_ENEMY_IMAGE;
    public static Bitmap ELITE_ENEMY_IMAGE;
    public static Bitmap ELITE_ENEMY_PRO_IMAGE;
    public static Bitmap JOKER_ENEMY_IMAGE;
    public static Bitmap BOSS_ENEMY_IMAGE;
    public static Bitmap PROP_BLOOD_IMAGE;
    public static Bitmap PROP_FIRE_IMAGE;
    public static Bitmap PROP_SUPERFIRE_IMAGE;
    public static Bitmap PROP_FROZEN_IMAGE;
    public static Bitmap PROP_SWITCH_IMAGE;

    private static boolean initialized = false;

    /**
     * 加载全部图片。传入的 Context 只用来取 Resources，
     * 内部转成 ApplicationContext，避免静态变量持有 Activity 造成泄漏。
     */
    public static synchronized void init(Context context) {
        if (initialized) {
            return;
        }
        Context app = context.getApplicationContext();

        BACKGROUND_IMAGE = load(app, R.drawable.bg);
        BACKGROUND_IMAGE2 = load(app, R.drawable.bg2);
        BACKGROUND_IMAGE3 = load(app, R.drawable.bg3);

        HERO_IMAGE = load(app, R.drawable.hero);
        MOB_ENEMY_IMAGE = load(app, R.drawable.mob);
        HERO_BULLET_IMAGE = load(app, R.drawable.bullet_hero);
        ENEMY_BULLET_IMAGE = load(app, R.drawable.bullet_enemy);

        ELITE_ENEMY_IMAGE = load(app, R.drawable.elite);
        ELITE_ENEMY_PRO_IMAGE = load(app, R.drawable.eliteplus);
        JOKER_ENEMY_IMAGE = load(app, R.drawable.elitepro);
        BOSS_ENEMY_IMAGE = load(app, R.drawable.elitepro);

        PROP_BLOOD_IMAGE = load(app, R.drawable.prop_blood);
        PROP_FIRE_IMAGE = load(app, R.drawable.prop_bullet);
        PROP_SUPERFIRE_IMAGE = load(app, R.drawable.prop_bulletplus);
        PROP_FROZEN_IMAGE = load(app, R.drawable.prop_freeze);
        PROP_SWITCH_IMAGE = load(app, R.drawable.prop_bomb);

        CLASSNAME_IMAGE_MAP.put(HeroAircraft.class.getName(), HERO_IMAGE);
        CLASSNAME_IMAGE_MAP.put(MobEnemy.class.getName(), MOB_ENEMY_IMAGE);
        CLASSNAME_IMAGE_MAP.put(HeroBullet.class.getName(), HERO_BULLET_IMAGE);
        CLASSNAME_IMAGE_MAP.put(EnemyBullet.class.getName(), ENEMY_BULLET_IMAGE);

        CLASSNAME_IMAGE_MAP.put(EliteEnemy.class.getName(), ELITE_ENEMY_IMAGE);
        CLASSNAME_IMAGE_MAP.put(EliteEnemyPro.class.getName(), ELITE_ENEMY_PRO_IMAGE);
        CLASSNAME_IMAGE_MAP.put(JokerEnemy.class.getName(), JOKER_ENEMY_IMAGE);
        CLASSNAME_IMAGE_MAP.put(BossEnemy.class.getName(), BOSS_ENEMY_IMAGE);

        CLASSNAME_IMAGE_MAP.put(Bloodbonus.class.getName(), PROP_BLOOD_IMAGE);
        CLASSNAME_IMAGE_MAP.put(FirePowerbonus.class.getName(), PROP_FIRE_IMAGE);
        CLASSNAME_IMAGE_MAP.put(SuperFirebonus.class.getName(), PROP_SUPERFIRE_IMAGE);
        CLASSNAME_IMAGE_MAP.put(Frozenbonus.class.getName(), PROP_FROZEN_IMAGE);
        CLASSNAME_IMAGE_MAP.put(Bombbonus.class.getName(), PROP_SWITCH_IMAGE);

        initialized = true;
    }

    private static Bitmap load(Context context, int resId) {
        BitmapFactory.Options options = new BitmapFactory.Options();
        // 关闭按屏幕密度缩放：图片按原始像素加载，保持与 Windows 版一致的逻辑尺寸
        options.inScaled = false;
        return BitmapFactory.decodeResource(context.getResources(), resId, options);
    }

    public static Bitmap get(String className) {
        return CLASSNAME_IMAGE_MAP.get(className);
    }

    public static Bitmap get(Object obj) {
        if (obj == null) {
            return null;
        }
        return get(obj.getClass().getName());
    }
}
