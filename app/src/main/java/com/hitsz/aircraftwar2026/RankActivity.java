package com.hitsz.aircraftwar2026;

import android.app.AlertDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ListView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.hitsz.aircraftwar2026.dao.Record;
import com.hitsz.aircraftwar2026.dao.RecordDao;
import com.hitsz.aircraftwar2026.dao.RecordDaoSqliteImpl;

import java.util.ArrayList;
import java.util.List;

/**
 * 排行榜页面：ListView + 自定义 BaseAdapter 展示记录，可切换难度、删除记录。
 * 数据来自 RecordDao（SQLite 实现），页面本身不关心数据怎么存。
 */
public class RankActivity extends AppCompatActivity {

    private static final String[] DIFFICULTIES = {"EASY", "NORMAL", "HARD"};
    private static final String[] LABELS = {"简单", "普通", "困难"};

    private ListView listView;
    private TextView tvEmpty;
    private TextView tvTitle;
    private final Button[] tabs = new Button[3];

    private final List<Record> records = new ArrayList<>();
    private RankAdapter adapter;
    private RecordDao dao;
    private String difficulty;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_rank);

        difficulty = getIntent().getStringExtra(MainActivity.EXTRA_DIFFICULTY);
        if (difficulty == null) {
            difficulty = "EASY";
        }

        listView = findViewById(R.id.lv_rank);
        tvEmpty = findViewById(R.id.tv_empty);
        tvTitle = findViewById(R.id.tv_title);
        tabs[0] = findViewById(R.id.tab_easy);
        tabs[1] = findViewById(R.id.tab_normal);
        tabs[2] = findViewById(R.id.tab_hard);
        // 注册点击监听器
        for (int i = 0; i < tabs.length; i++) {
            final String d = DIFFICULTIES[i];
            tabs[i].setOnClickListener(v -> switchDifficulty(d));//难度页签触发
        }
        findViewById(R.id.btn_back).setOnClickListener(v -> finish());//返回按钮触发

        adapter = new RankAdapter(this, records, this::confirmDelete);
        listView.setAdapter(adapter);

        switchDifficulty(difficulty);
    }

    /** 切换难度：换一个 DAO，重新读取数据并刷新列表 */
    private void switchDifficulty(String d) {
        difficulty = d;
        dao = new RecordDaoSqliteImpl(this, difficulty);
        refresh();
        for (int i = 0; i < tabs.length; i++) {
            boolean selected = DIFFICULTIES[i].equals(difficulty);
            tabs[i].setAlpha(selected ? 1f : 0.45f);
            if (selected) {
                tvTitle.setText("排行榜 · " + LABELS[i]);
            }
        }
    }

    private void refresh() {
        records.clear();
        records.addAll(dao.getAllRecords());
        adapter.notifyDataSetChanged();
        tvEmpty.setVisibility(records.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void confirmDelete(Record record) {
        new AlertDialog.Builder(this)
                .setTitle("提示")
                .setMessage("是否确定删除 " + record.getName() + "（" + record.getScore() + " 分）的记录？")
                .setPositiveButton("删除", (dialog, which) -> {
                    dao.deleteRecord(record);   // 先删数据源
                    refresh();                  // 再刷新列表
                })
                .setNegativeButton("取消", null)
                .show();
    }
}
