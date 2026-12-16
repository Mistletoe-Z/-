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
import com.hitsz.aircraftwar2026.net.CloudRankClient;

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

    // 实验五：数据来源可切换（本地 SQLite / 云端服务器）
    private boolean cloud = false;
    private Button btnLocal;
    private Button btnCloud;
    /** 云端请求的序号：快速切换时，只采用最后一次请求的结果 */
    private int requestSeq = 0;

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
        btnLocal = findViewById(R.id.src_local);
        btnCloud = findViewById(R.id.src_cloud);
        btnLocal.setOnClickListener(v -> switchSource(false));//本地榜触发
        btnCloud.setOnClickListener(v -> switchSource(true));//云端榜触发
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
        reload();
    }

    /** 切换数据来源：本地 / 云端 */
    private void switchSource(boolean toCloud) {
        cloud = toCloud;
        reload();
    }

    /** 按当前「来源 + 难度」重新加载并刷新界面 */
    private void reload() {
        for (int i = 0; i < tabs.length; i++) {
            boolean selected = DIFFICULTIES[i].equals(difficulty);
            tabs[i].setAlpha(selected ? 1f : 0.45f);
            if (selected) {
                tvTitle.setText("排行榜 · " + LABELS[i] + (cloud ? " · 云端" : ""));
            }
        }
        btnLocal.setAlpha(cloud ? 0.45f : 1f);
        btnCloud.setAlpha(cloud ? 1f : 0.45f);
        adapter.setShowDelete(!cloud);
        if (cloud) {
            refreshCloud();
        } else {
            refresh();
        }
    }

    private void refresh() {
        records.clear();
        records.addAll(dao.getAllRecords());
        adapter.notifyDataSetChanged();
        tvEmpty.setText("暂无记录");
        tvEmpty.setVisibility(records.isEmpty() ? View.VISIBLE : View.GONE);
    }

    /** 从云端拉取榜单：异步请求，回调已在主线程，可以直接刷新列表 */
    private void refreshCloud() {
        final int seq = ++requestSeq;
        records.clear();
        adapter.notifyDataSetChanged();
        tvEmpty.setText("正在加载云端榜单…");
        tvEmpty.setVisibility(View.VISIBLE);

        CloudRankClient.fetch(this, difficulty, new CloudRankClient.FetchCallback() {
            @Override
            public void onSuccess(List<Record> list) {
                if (seq != requestSeq || isFinishing() || isDestroyed()) {
                    return; // 已经切换到别的榜单/页面，这个结果作废
                }
                records.clear();
                records.addAll(list);
                adapter.notifyDataSetChanged();
                tvEmpty.setText("云端暂无记录");
                tvEmpty.setVisibility(records.isEmpty() ? View.VISIBLE : View.GONE);
            }

            @Override
            public void onFailure(String message) {
                if (seq != requestSeq || isFinishing() || isDestroyed()) {
                    return;
                }
                tvEmpty.setText("云端连接失败\n" + message + "\n（请确认服务端已启动、地址正确）");
                tvEmpty.setVisibility(View.VISIBLE);
            }
        });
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
