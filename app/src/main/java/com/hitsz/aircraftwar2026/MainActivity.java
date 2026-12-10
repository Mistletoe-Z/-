package com.hitsz.aircraftwar2026;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import com.hitsz.aircraftwar2026.application.BaseGame;
import com.hitsz.aircraftwar2026.application.EasyGame;

/**
 * 实验二 步骤4：交互与逻辑收尾。
 * 触屏事件控制英雄机，敌机生成、碰撞判定、计分接回游戏循环。
 * 子线程不能直接操作 UI，游戏结束时通过 Handler 把消息发回主线程，这里先用 Toast 提示得分。
 */
public class MainActivity extends AppCompatActivity {

    private BaseGame game;

    private final Handler handler = new Handler(Looper.getMainLooper()) {
        @Override
        public void handleMessage(Message msg) {
            if (msg.what == BaseGame.MSG_GAME_OVER) {
                Toast.makeText(MainActivity.this, "游戏结束，得分：" + msg.arg1,
                        Toast.LENGTH_LONG).show();
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // 全屏沉浸：隐藏状态栏/导航栏，避免盖住得分和生命值
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        WindowInsetsControllerCompat controller =
                WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        controller.hide(WindowInsetsCompat.Type.systemBars());
        controller.setSystemBarsBehavior(
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);

        // 默认使用简单模式
        game = new EasyGame(this, handler);
        setContentView(game);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacksAndMessages(null);
        if (game != null) {
            game.stopLoop();
        }
    }
}
