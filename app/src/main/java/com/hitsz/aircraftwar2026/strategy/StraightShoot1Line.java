package com.hitsz.aircraftwar2026.strategy;

import com.hitsz.aircraftwar2026.strategy.ShootStrategy;
import com.hitsz.aircraftwar2026.aircraft.AbstractAircraft;
import com.hitsz.aircraftwar2026.bullet.BaseBullet;
import com.hitsz.aircraftwar2026.bullet.EnemyBullet;
import com.hitsz.aircraftwar2026.bullet.HeroBullet;

import java.util.LinkedList;
import java.util.List;

public class StraightShoot1Line implements ShootStrategy {
    //多发子弹横向偏移
    private int bulletshiftx = 10;
    //每次射击发射子弹数量
    private int shootNum = 1;
    //子弹标量飞行速度
    private int bulletSpeed = 5;
    //英雄机子弹飞行速度（原 5，现为 2 倍），敌机仍用 bulletSpeed
    private static final int HERO_BULLET_SPEED = 10;
    //多子弹发散角,子弹越多圆心越大，方便改变弹道形状
    private double spreadAngle = 2.0;//比较密集

    public StraightShoot1Line(){
    }

    @Override
    public List<BaseBullet> shoot(AbstractAircraft aircraft, int power){
        List<BaseBullet> res = new LinkedList<>();
        int x = aircraft.getLocationX();
        int y = aircraft.getLocationY();//固定向上偏移
        int direction = (aircraft instanceof com.hitsz.aircraftwar2026.aircraft.HeroAircraft) ? -1 : 1;
        double baseAngle = (direction == -1) ? -90.0 : 90.0;

        BaseBullet bullet;
        for(int i=0; i<shootNum; i++){
            //计算当前子弹的角度
//            double angleOffset = (i - (shootNum - 1) / 2.0) * spreadAngle;
//            double radian = Math.toRadians(baseAngle + angleOffset);
            int speedX = 0;
            int speed = (direction == -1) ? HERO_BULLET_SPEED : bulletSpeed;
            int speedY = aircraft.getSpeedY()+direction* speed;
            if(aircraft instanceof com.hitsz.aircraftwar2026.aircraft.HeroAircraft){
                bullet = new HeroBullet(x + (i*2 - shootNum + 1)*bulletshiftx, y, speedX, speedY, power);
            }else{
                bullet = new EnemyBullet(x + (i*2 - shootNum + 1)*bulletshiftx, y, speedX, speedY, power);
            }
            res.add(bullet);
        }
        return res;
    }
}
