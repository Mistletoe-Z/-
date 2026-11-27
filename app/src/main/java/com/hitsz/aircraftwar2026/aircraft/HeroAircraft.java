package com.hitsz.aircraftwar2026.aircraft;

import com.hitsz.aircraftwar2026.strategy.ShootStrategy;
import com.hitsz.aircraftwar2026.strategy.StraightShoot1Line;
import com.hitsz.aircraftwar2026.application.ImageManager;
import com.hitsz.aircraftwar2026.application.ScreenConfig;
import com.hitsz.aircraftwar2026.bullet.BaseBullet;
import com.hitsz.aircraftwar2026.bullet.HeroBullet;

import java.util.LinkedList;
import java.util.List;

/**
 * 英雄飞机，游戏玩家操控
 * @author hitsz
 */
public class HeroAircraft extends AbstractAircraft {
    private static HeroAircraft instance = null; //懒汉式单例生成
    //初始生命值（原 100，现 +100）
    private static final int INITIAL_HP = 200;
    //子弹威力
    private int power = 30;

    //子弹射击方向 (向上发射：-1，向下发射：1)
    private int directionx = -1;
    private int directiony = -1;

    private HeroAircraft(int locationX, int locationY, int speedX, int speedY, int hp) {
        super(locationX, locationY, speedX, speedY, hp);
        this.shootDefault = new StraightShoot1Line();
        this.strategy = this.shootDefault;
    }

    /** 新开一局游戏时丢弃旧单例，让英雄机按新的屏幕尺寸、满血重新创建 */
    public static synchronized void resetInstance(){
        instance = null;
    }

    public static synchronized HeroAircraft getInstance(){
        if (instance == null){
            instance = new HeroAircraft(
                    ScreenConfig.WINDOW_WIDTH / 2,
                    ScreenConfig.WINDOW_HEIGHT - ImageManager.HERO_IMAGE.getHeight() ,
                    0, 0, INITIAL_HP);
        }
        return instance;
    }

    /** 当前是否为基础射击模式（直射一列），未拾取火力道具 */
    public boolean isBasicShootMode(){
        return strategy == shootDefault;
    }


    @Override
    public void forward() {
        // 英雄机由鼠标控制，不通过forward函数移动
    }

    @Override
    /**
     * 通过射击产生子弹
     * @return 射击出的子弹List
     */
    public List<BaseBullet> shoot() {
        return strategy.shoot(this,power);
    }
    /**
     * 加血
     * **/
    public void UpHp(int UpHp){
        this.hp += UpHp;
    }
}
