package com.hitsz.aircraftwar2026;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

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
import com.hitsz.aircraftwar2026.net.BattleClient;
import com.hitsz.aircraftwar2026.net.CloudRankClient;
import com.hitsz.aircraftwar2026.net.ServerConfig;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * 游戏页面（主线程）。
 * 游戏循环在 BaseGame 的子线程里跑，子线程不能直接操作 UI，
 * 游戏结束时通过 Handler 把消息发回本 Activity，由主线程弹出对话框并跳转排行榜。
 * <p>
 * 实验五：同一个页面还支持「联机对战」模式（EXTRA_ONLINE=true）：
 * 先显示匹配页 → 服务端配齐两人后开局 → 游戏中实时同步对方分数 →
 * 己方阵亡后等待对方 → 双方都阵亡，服务端下发最终结果，两边同时展示。
 */
public class GameActivity extends AppCompatActivity {

    private BaseGame game;
    private String difficulty;

    // ---------- 联机对战 ----------
    private boolean online = false;
    private BattleClient battle;
    private String opponentName = "对手";
    private int opponentScore = 0;
    private boolean opponentDead = false;
    private int myFinalScore = 0;
    private boolean resultShown = false;
    private TextView tvMatchStatus;
    private AlertDialog waitingDialog;
    private AlertDialog resultDialog;

    private final Handler handler = new Handler(Looper.getMainLooper()) {
        @Override
        public void handleMessage(Message msg) {
            if (msg.what == BaseGame.MSG_GAME_OVER) {
                if (online) {
                    onOnlineGameOver(msg.arg1);
                } else {
                    showGameOverDialog(msg.arg1);
                }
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
        online = getIntent().getBooleanExtra(MainActivity.EXTRA_ONLINE, false);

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

        if (online) {
            // 联机：先连接服务器匹配对手，等服务端发来 START 才创建游戏
            showMatching();
        } else {
            startGameView();
        }
    }

    /** 按难度创建游戏并显示 */
    private void startGameView() {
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
        if (online) {
            game.setOnlineMode(opponentName);
            // 己方分数一变化就发给服务端（回调发生在游戏线程，sendScore 只是入队，不会卡住游戏）
            game.setScoreListener(score -> battle.sendScore(score));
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
        if (battle != null) {
            battle.close();
        }
        dismissQuietly(waitingDialog);
        dismissQuietly(resultDialog);
        if (game != null) {
            game.stopLoop();
        }
        AudioManager.getInstance().release();
    }

    private void dismissQuietly(AlertDialog dialog) {
        if (dialog != null && dialog.isShowing()) {
            dialog.dismiss();
        }
    }

    // =====================================================================
    //                              单机：游戏结束
    // =====================================================================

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
                    // 同时上传到云排行榜：异步进行，失败也不影响本地记录。
                    // 结果提示用 ApplicationContext，因为页面马上会关闭
                    final Context app = getApplicationContext();
                    CloudRankClient.upload(app, name, score, difficulty, (ok, msg) ->
                            Toast.makeText(app, ok ? "已上传到云排行榜"
                                    : "云端上传失败（成绩已保存在本地）：" + msg, Toast.LENGTH_LONG).show());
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

    // =====================================================================
    //                              联机对战
    // =====================================================================

    /** 匹配页：连接服务器并等待对手 */
    private void showMatching() {
        setContentView(R.layout.activity_matching);
        tvMatchStatus = findViewById(R.id.tv_match_status);
        findViewById(R.id.btn_cancel).setOnClickListener(v -> finish());

        String host = ServerConfig.getHost(this);
        tvMatchStatus.setText("正在连接服务器\n" + host + ":" + ServerConfig.BATTLE_PORT + " …");

        battle = new BattleClient(battleListener);
        battle.connect(host, ServerConfig.BATTLE_PORT, ServerConfig.getNickname(this));
    }

    /** 服务端消息的回调：BattleClient 已经切回主线程，这里可以直接更新界面 */
    private final BattleClient.Listener battleListener = new BattleClient.Listener() {
        @Override
        public void onWaiting() {
            if (tvMatchStatus != null && game == null) {
                tvMatchStatus.setText("已连接服务器\n正在等待对手加入…");
            }
        }

        @Override
        public void onStart(String opponent) {
            opponentName = opponent;
            opponentScore = 0;
            opponentDead = false;
            startGameView();
        }

        @Override
        public void onOpponentScore(int score) {
            opponentScore = score;
            if (game != null) {
                game.setOpponentScore(score);
            }
            refreshWaitingDialog();
        }

        @Override
        public void onOpponentDead(int score) {
            opponentScore = score;
            opponentDead = true;
            if (game != null) {
                game.setOpponentScore(score);
                game.setOpponentDead(true);
            }
            refreshWaitingDialog();
            Toast.makeText(GameActivity.this, opponentName + " 已阵亡", Toast.LENGTH_SHORT).show();
        }

        @Override
        public void onOpponentLeft(int score) {
            onOpponentDead(score);
            Toast.makeText(GameActivity.this, opponentName + " 已断线，按阵亡处理", Toast.LENGTH_SHORT).show();
        }

        @Override
        public void onResult(int myScore, int oppScore, String result) {
            showResultDialog(myScore, oppScore, result);
        }

        @Override
        public void onError(String message) {
            if (resultShown || isFinishing() || isDestroyed()) {
                return;
            }
            // 还没开局：提示后返回；对战中途断线：提示后返回开始页
            new AlertDialog.Builder(GameActivity.this)
                    .setTitle("联机失败")
                    .setMessage(message)
                    .setCancelable(false)
                    .setPositiveButton("返回", (d, w) -> finish())
                    .show();
        }
    };

    /** 己方阵亡：把最终分数告诉服务端，然后等待对方结束 */
    private void onOnlineGameOver(int score) {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        myFinalScore = score;
        battle.sendDead(score);
        if (resultShown) {
            return;
        }
        waitingDialog = new AlertDialog.Builder(this)
                .setTitle("你已阵亡")
                .setMessage(waitingMessage())
                .setCancelable(false)
                .setNegativeButton("退出对战", (d, w) -> finish())
                .create();
        waitingDialog.show();
    }

    private String waitingMessage() {
        return "你的得分：" + myFinalScore
                + "\n" + opponentName + " 的得分：" + opponentScore
                + (opponentDead ? "（已阵亡）" : "（仍在战斗…）")
                + "\n\n等待对手结束，双方都阵亡后显示最终结果";
    }

    /** 对手分数变化时，如果己方已阵亡正在等待，就实时刷新等待框里的对手分数 */
    private void refreshWaitingDialog() {
        if (waitingDialog != null && waitingDialog.isShowing()) {
            waitingDialog.setMessage(waitingMessage());
        }
    }

    /** 服务端裁决后，双方同时展示最终分数 */
    private void showResultDialog(int myScore, int oppScore, String result) {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        resultShown = true;
        dismissQuietly(waitingDialog);
        String title;
        switch (result) {
            case "WIN":
                title = "你赢了！";
                break;
            case "LOSE":
                title = "你输了";
                break;
            default:
                title = "平局";
                break;
        }
        resultDialog = new AlertDialog.Builder(this)
                .setTitle(title)
                .setMessage("对战结束\n\n你的得分：" + myScore + "\n" + opponentName + " 的得分：" + oppScore)
                .setCancelable(false)
                .setPositiveButton("返回", (d, w) -> finish())
                .create();
        resultDialog.show();
    }
}
