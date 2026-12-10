package com.hitsz.aircraftwar2026.dao;

import android.content.Context;
import android.util.Log;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * 文件存储版 DAO（实验四第一步）：
 * 把整个记录列表序列化到应用私有目录 getFilesDir() 下的 records_难度.dat。
 * 每次增删都要整体读出、整体写回，数据量大时效率低，后续由 SQLite 实现替代。
 */
public class RecordDaoFileImpl implements RecordDao {
    private static final String TAG = "RecordDaoFileImpl";

    private final File file;

    public RecordDaoFileImpl(Context context, String difficulty) {
        // 路径不硬编码，通过 Context 取沙箱目录
        this.file = new File(context.getApplicationContext().getFilesDir(),
                "records_" + difficulty + ".dat");
    }

    @Override
    @SuppressWarnings("unchecked")
    public List<Record> getAllRecords() {
        if (!file.exists()) {
            return new ArrayList<>();
        }
        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(file))) {
            return (List<Record>) ois.readObject();
        } catch (Exception e) {
            Log.e(TAG, "read records failed", e);
            return new ArrayList<>();
        }
    }

    @Override
    public void addRecord(Record record) {
        List<Record> records = getAllRecords();
        records.add(record);
        records.sort((r1, r2) -> Integer.compare(r2.getScore(), r1.getScore()));
        save(records);
    }

    @Override
    public void deleteRecord(Record record) {
        List<Record> records = getAllRecords();
        for (int i = 0; i < records.size(); i++) {
            Record r = records.get(i);
            if (r.getScore() == record.getScore()
                    && r.getName().equals(record.getName())
                    && r.getTime().equals(record.getTime())) {
                records.remove(i);
                break;
            }
        }
        save(records);
    }

    private void save(List<Record> records) {
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(file))) {
            oos.writeObject(records);
        } catch (IOException e) {
            Log.e(TAG, "write records failed", e);
        }
    }
}
