package com.hitsz.aircraftwar2026;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.Switch;

import androidx.appcompat.app.AppCompatActivity;

import com.hitsz.aircraftwar2026.net.ServerConfig;

/**
 * 开始页面：选择难度进入游戏、联机对战、打开排行榜、音乐开关、服务器设置。
 */
public class MainActivity extends AppCompatActivity implements View.OnClickListener {

    public static final String EXTRA_DIFFICULTY = "difficulty";
    public static final String EXTRA_MUSIC = "music";
    /** 是否联机对战模式 */
    public static final String EXTRA_ONLINE = "online";

    private static final String PREFS = "settings";
    private static final String KEY_MUSIC = "music_enabled";

    private Switch musicSwitch;
    private EditText etHost;
    private EditText etNickname;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        findViewById(R.id.btn_easy).setOnClickListener(this);
        findViewById(R.id.btn_normal).setOnClickListener(this);
        findViewById(R.id.btn_hard).setOnClickListener(this);
        findViewById(R.id.btn_online).setOnClickListener(this);
        findViewById(R.id.btn_rank).setOnClickListener(this);

        // 联网设置：服务器地址、昵称（保存在 SharedPreferences）
        etHost = findViewById(R.id.et_host);
        etNickname = findViewById(R.id.et_nickname);
        etHost.setText(ServerConfig.getHost(this));
        etNickname.setText(ServerConfig.getNickname(this));

        // 音乐开关：状态保存在 SharedPreferences，下次启动依然有效
        musicSwitch = findViewById(R.id.switch_music);
        musicSwitch.setChecked(getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getBoolean(KEY_MUSIC, true));
        musicSwitch.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                        .edit().putBoolean(KEY_MUSIC, isChecked).apply();
            }
        });
    }

    @Override
    protected void onPause() {
        super.onPause();
        saveNetSettings();
    }

    /** 把输入框里的服务器地址和昵称存起来（进入联机、排行榜前、离开页面时都会调用） */
    private void saveNetSettings() {
        ServerConfig.setHost(this, etHost.getText().toString());
        ServerConfig.setNickname(this, etNickname.getText().toString());
    }

    @Override
    public void onClick(View v) {
        int id = v.getId();
        if (id == R.id.btn_easy) {
            startGame("EASY", false);
        } else if (id == R.id.btn_normal) {
            startGame("NORMAL", false);
        } else if (id == R.id.btn_hard) {
            startGame("HARD", false);
        } else if (id == R.id.btn_online) {
            // 联机对战固定使用普通模式，保证双方玩的是同一种难度
            saveNetSettings();
            startGame("NORMAL", true);
        } else if (id == R.id.btn_rank) {
            saveNetSettings();
            Intent intent = new Intent(this, RankActivity.class);
            intent.putExtra(EXTRA_DIFFICULTY, "EASY");
            startActivity(intent);
        }
    }

    /** 用 Intent 携带难度、音乐开关、是否联机，跳转到游戏页面 */
    private void startGame(String difficulty, boolean online) {
        Intent intent = new Intent(this, GameActivity.class);
        intent.putExtra(EXTRA_DIFFICULTY, difficulty);
        intent.putExtra(EXTRA_MUSIC, musicSwitch.isChecked());
        intent.putExtra(EXTRA_ONLINE, online);
        startActivity(intent);
    }
}
