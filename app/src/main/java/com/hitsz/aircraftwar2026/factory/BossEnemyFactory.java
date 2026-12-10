package com.hitsz.aircraftwar2026.factory;

import com.hitsz.aircraftwar2026.aircraft.AbstractAircraft;
import com.hitsz.aircraftwar2026.aircraft.BossEnemy;
import com.hitsz.aircraftwar2026.aircraft.JokerEnemy;
import com.hitsz.aircraftwar2026.application.AudioManager;
import com.hitsz.aircraftwar2026.application.ImageManager;
import com.hitsz.aircraftwar2026.application.ScreenConfig;

public class BossEnemyFactory implements EnemyFactory{
    @Override
    public AbstractAircraft createAircraft() {
        AudioManager.getInstance().playBossBGM();
        return new BossEnemy(
                (int) (Math.random() * (ScreenConfig.WINDOW_WIDTH - ImageManager.MOB_ENEMY_IMAGE.getWidth())),
                (int) (Math.random() * ScreenConfig.WINDOW_HEIGHT * 0.05),
                2,
                10,
                200
        );
    }
}
