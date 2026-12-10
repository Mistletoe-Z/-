package com.hitsz.aircraftwar2026.dao;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.util.ArrayList;
import java.util.List;

/**
 * SQLite 版 DAO（实验四第二步）：与文件版实现同一个 RecordDao 接口，
 * 界面与 Adapter 无需任何改动。三种难度共用一张表，用 difficulty 列区分。
 */
public class RecordDaoSqliteImpl implements RecordDao {

    private final RankDbHelper helper;
    private final String difficulty;

    public RecordDaoSqliteImpl(Context context, String difficulty) {
        this.helper = new RankDbHelper(context);
        this.difficulty = difficulty;
    }

    @Override
    public void addRecord(Record record) {
        SQLiteDatabase db = helper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(RankDbHelper.COL_NAME, record.getName());
        values.put(RankDbHelper.COL_SCORE, record.getScore());
        values.put(RankDbHelper.COL_TIME, record.getTime());
        values.put(RankDbHelper.COL_DIFFICULTY, difficulty);
        db.insert(RankDbHelper.TABLE, null, values);
    }

    @Override
    public List<Record> getAllRecords() {
        List<Record> list = new ArrayList<>();
        SQLiteDatabase db = helper.getReadableDatabase();
        // orderBy 传 "score DESC" 直接得到排行榜顺序
        try (Cursor cursor = db.query(RankDbHelper.TABLE,
                new String[]{RankDbHelper.COL_ID, RankDbHelper.COL_NAME,
                        RankDbHelper.COL_SCORE, RankDbHelper.COL_TIME},
                RankDbHelper.COL_DIFFICULTY + "=?", new String[]{difficulty},
                null, null, RankDbHelper.COL_SCORE + " DESC, " + RankDbHelper.COL_ID + " ASC")) {
            while (cursor.moveToNext()) {
                list.add(new Record(cursor.getLong(0), cursor.getString(1),
                        cursor.getInt(2), cursor.getString(3)));
            }
        }
        return list;
    }

    @Override
    public void deleteRecord(Record record) {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.delete(RankDbHelper.TABLE, RankDbHelper.COL_ID + "=?",
                new String[]{String.valueOf(record.getId())});
    }
}
