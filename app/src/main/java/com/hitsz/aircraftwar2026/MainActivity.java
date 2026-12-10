package com.hitsz.aircraftwar2026;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.CompoundButton;
import android.widget.Switch;

import androidx.appcompat.app.AppCompatActivity;

/**
 * 开始页面：选择难度进入游戏、打开排行榜、音乐开关。
 */
public class MainActivity extends AppCompatActivity implements View.OnClickListener {

    public static final String EXTRA_DIFFICULTY = "difficulty";
    public static final String EXTRA_MUSIC = "music";

    private static final String PREFS = "settings";
    private static final String KEY_MUSIC = "music_enabled";

    private Switch musicSwitch;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        findViewById(R.id.btn_easy).setOnClickListener(this);
        findViewById(R.id.btn_normal).setOnClickListener(this);
        findViewById(R.id.btn_hard).setOnClickListener(this);
        findViewById(R.id.btn_rank).setOnClickListener(this);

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
    public void onClick(View v) {
        int id = v.getId();
        if (id == R.id.btn_easy) {
            startGame("EASY");
        } else if (id == R.id.btn_normal) {
            startGame("NORMAL");
        } else if (id == R.id.btn_hard) {
            startGame("HARD");
        } else if (id == R.id.btn_rank) {
            Intent intent = new Intent(this, RankActivity.class);
            intent.putExtra(EXTRA_DIFFICULTY, "EASY");
            startActivity(intent);
        }
    }

    /** 用 Intent 携带难度、音乐开关跳转到游戏页面 */
    private void startGame(String difficulty) {
        Intent intent = new Intent(this, GameActivity.class);
        intent.putExtra(EXTRA_DIFFICULTY, difficulty);
        intent.putExtra(EXTRA_MUSIC, musicSwitch.isChecked());
        startActivity(intent);
    }
}
