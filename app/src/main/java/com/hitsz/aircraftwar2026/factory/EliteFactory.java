package com.hitsz.aircraftwar2026.factory;
import com.hitsz.aircraftwar2026.aircraft.AbstractAircraft;
import com.hitsz.aircraftwar2026.aircraft.EliteEnemy;
import com.hitsz.aircraftwar2026.application.ImageManager;
import com.hitsz.aircraftwar2026.application.ScreenConfig;

public class EliteFactory implements EnemyFactory {
    @Override
    public AbstractAircraft createAircraft() {
        return new EliteEnemy(
                (int) (Math.random() * (ScreenConfig.WINDOW_WIDTH - ImageManager.MOB_ENEMY_IMAGE.getWidth())),
                (int) (Math.random() * ScreenConfig.WINDOW_HEIGHT * 0.05),
                0,
                10, // 如果需要，速度和血量可以在这里单独调整
                60
        );
    }
}