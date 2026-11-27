package com.hitsz.aircraftwar2026.dao;

import java.io.Serializable;

/**
 * 一条排行榜记录
 */
public class Record implements Serializable {
    private static final long serialVersionUID = 1L;

    /** 数据库主键，文件存储时无意义（-1） */
    private long id = -1;
    private final String name;
    private final int score;
    private final String time;

    public Record(String name, int score, String time) {
        this.name = name;
        this.score = score;
        this.time = time;
    }

    public Record(long id, String name, int score, String time) {
        this(name, score, time);
        this.id = id;
    }

    public long getId() { return id; }
    public String getName() { return name; }
    public int getScore() { return score; }
    public String getTime() { return time; }
}
