package com.hitsz.aircraftwar2026;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.hitsz.aircraftwar2026.application.BaseGame;
import com.hitsz.aircraftwar2026.application.EasyGame;

/**
 * 实验二 步骤3：游戏循环迁移。
 * BaseGame 继承 SurfaceView，在子线程里 lockCanvas -> 绘制 -> unlockCanvasAndPost。
 * 验证点：能看到背景（滚动）和英雄机。
 */
public class MainActivity extends AppCompatActivity {

    private BaseGame game;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // 默认使用简单模式
        game = new EasyGame(this, null);
        setContentView(game);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // 退出界面后，绘制线程必须停止
        if (game != null) {
            game.stopLoop();
        }
    }
}
