package com.hitsz.aircraftwar2026.factory;

import com.hitsz.aircraftwar2026.aircraft.AbstractAircraft;
/**
 * 敌机工厂接口
 */
public interface EnemyFactory {
    /**
     * 制造一架敌机
     * @return 实例化后的敌机对象
     */
    AbstractAircraft createAircraft();
}