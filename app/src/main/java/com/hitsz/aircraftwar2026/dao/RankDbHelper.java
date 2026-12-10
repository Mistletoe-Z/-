package com.hitsz.aircraftwar2026.dao;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

/**
 * 排行榜数据库：管理数据库的创建与版本升级。
 * 数据库文件位于 data/data/包名/databases/rank.db
 */
public class RankDbHelper extends SQLiteOpenHelper {
    private static final String DB_NAME = "rank.db";
    private static final int DB_VERSION = 1;

    public static final String TABLE = "rank";
    public static final String COL_ID = "_id";
    public static final String COL_NAME = "name";
    public static final String COL_SCORE = "score";
    public static final String COL_TIME = "time";
    public static final String COL_DIFFICULTY = "difficulty";

    public RankDbHelper(Context context) {
        super(context.getApplicationContext(), DB_NAME, null, DB_VERSION);
    }

    /** 首次创建数据库时调用：建表 */
    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE + " ("
                + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_NAME + " TEXT NOT NULL, "
                + COL_SCORE + " INTEGER NOT NULL, "
                + COL_TIME + " TEXT NOT NULL, "
                + COL_DIFFICULTY + " TEXT NOT NULL)");
    }

    /** 数据库版本升级时调用 */
    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE);
        onCreate(db);
    }
}
