package com.hitsz.aircraftwar2026;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.view.WindowManager;
import android.widget.EditText;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import com.hitsz.aircraftwar2026.application.AudioManager;
import com.hitsz.aircraftwar2026.application.BaseGame;
import com.hitsz.aircraftwar2026.application.EasyGame;
import com.hitsz.aircraftwar2026.application.HardGame;
import com.hitsz.aircraftwar2026.application.NormalGame;
import com.hitsz.aircraftwar2026.dao.Record;
import com.hitsz.aircraftwar2026.dao.RecordDao;
import com.hitsz.aircraftwar2026.dao.RecordDaoSqliteImpl;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * 游戏页面（主线程）。
 * 游戏循环在 BaseGame 的子线程里跑，子线程不能直接操作 UI，
 * 游戏结束时通过 Handler 把消息发回本 Activity，由主线程弹出对话框并跳转排行榜。
 */
public class GameActivity extends AppCompatActivity {

    private BaseGame game;
    private String difficulty;

    private final Handler handler = new Handler(Looper.getMainLooper()) {
        @Override
        public void handleMessage(Message msg) {
            if (msg.what == BaseGame.MSG_GAME_OVER) {
                showGameOverDialog(msg.arg1);
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        difficulty = getIntent().getStringExtra(MainActivity.EXTRA_DIFFICULTY);
        if (difficulty == null) {
            difficulty = "EASY";
        }
        boolean music = getIntent().getBooleanExtra(MainActivity.EXTRA_MUSIC, true);

        // 全屏沉浸，保持屏幕常亮
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().getAttributes().layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        WindowInsetsControllerCompat controller =
                WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        controller.hide(WindowInsetsCompat.Type.systemBars());
        controller.setSystemBarsBehavior(
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);

        AudioManager.getInstance().init(this, music);

        switch (difficulty) {
            case "NORMAL":
                game = new NormalGame(this, handler);
                break;
            case "HARD":
                game = new HardGame(this, handler);
                break;
            default:
                game = new EasyGame(this, handler);
                break;
        }
        setContentView(game);
    }

    @Override
    protected void onPause() {
        super.onPause();
        AudioManager.getInstance().pauseAll();
    }

    @Override
    protected void onResume() {
        super.onResume();
        AudioManager.getInstance().resumeAll();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacksAndMessages(null);
        if (game != null) {
            game.stopLoop();
        }
        AudioManager.getInstance().release();
    }

    /** 游戏结束：输入名字，写入 SQLite，然后跳转排行榜 */
    private void showGameOverDialog(int score) {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        final EditText input = new EditText(this);
        input.setHint("请输入名字");
        input.setSingleLine(true);

        new AlertDialog.Builder(this)
                .setTitle("游戏结束")
                .setMessage("你的得分为：" + score + "\n请输入名字记录得分：")
                .setView(input)
                .setCancelable(false)
                .setPositiveButton("确定", (dialog, which) -> {
                    String name = input.getText().toString().trim();
                    if (name.isEmpty()) {
                        name = "匿名";
                    }
                    String time = new SimpleDateFormat("MM-dd HH:mm", Locale.getDefault())
                            .format(new Date());
                    RecordDao dao = new RecordDaoSqliteImpl(this, difficulty);
                    dao.addRecord(new Record(name, score, time));
                    openRank();
                })
                .setNegativeButton("不记录", (dialog, which) -> openRank())
                .show();
    }

    private void openRank() {
        Intent intent = new Intent(this, RankActivity.class);
        intent.putExtra(MainActivity.EXTRA_DIFFICULTY, difficulty);
        startActivity(intent);
        finish();
    }
}
