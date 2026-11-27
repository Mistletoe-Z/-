package com.hitsz.aircraftwar2026.factory;
import com.hitsz.aircraftwar2026.aircraft.AbstractAircraft;
import com.hitsz.aircraftwar2026.aircraft.JokerEnemy;
import com.hitsz.aircraftwar2026.application.ImageManager;
import com.hitsz.aircraftwar2026.application.ScreenConfig;

public class JokerEnemyFactory implements EnemyFactory{
    @Override
    public AbstractAircraft createAircraft() {
        return new JokerEnemy(
                (int) (Math.random() * (ScreenConfig.WINDOW_WIDTH - ImageManager.MOB_ENEMY_IMAGE.getWidth())),
                (int) (Math.random() * ScreenConfig.WINDOW_HEIGHT * 0.05),
                3,
                10,
                120
        );
    }
}
