package com.hitsz.aircraftwar2026.factory;
import com.hitsz.aircraftwar2026.aircraft.AbstractAircraft;
import com.hitsz.aircraftwar2026.aircraft.MobEnemy;
import com.hitsz.aircraftwar2026.application.ImageManager;
import com.hitsz.aircraftwar2026.application.ScreenConfig;

public class MobFactory implements EnemyFactory {
    @Override
    public AbstractAircraft createAircraft() {
        return new MobEnemy(
                (int) (Math.random() * (ScreenConfig.WINDOW_WIDTH - ImageManager.MOB_ENEMY_IMAGE.getWidth())),
                (int) (Math.random() * ScreenConfig.WINDOW_HEIGHT * 0.05),
                0,
                10,
                30
        );
    }
}