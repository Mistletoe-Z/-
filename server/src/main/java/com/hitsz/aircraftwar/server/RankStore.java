package com.hitsz.aircraftwar.server;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * 云排行榜的存储层（服务端 SQLite）。
 * 排序放在服务端：用 SQL 的 ORDER BY score DESC LIMIT n，手机端不需要拉全表自己排。
 * 每次操作各开一个连接，用完即关，简单且线程安全（SQLite 自己负责文件锁）。
 */
public class RankStore {

    private final String url;

    public RankStore(String dbPath) throws SQLException {
        this.url = "jdbc:sqlite:" + dbPath;
        try (Connection conn = DriverManager.getConnection(url);
             Statement st = conn.createStatement()) {
            st.executeUpdate("CREATE TABLE IF NOT EXISTS ranks ("
                    + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + "name TEXT NOT NULL, "
                    + "score INTEGER NOT NULL, "
                    + "difficulty TEXT NOT NULL, "
                    + "time TEXT NOT NULL)");
        }
    }

    /** 新增一条成绩 */
    public void insert(RankEntry e) throws SQLException {
        String sql = "INSERT INTO ranks(name, score, difficulty, time) VALUES(?, ?, ?, ?)";
        try (Connection conn = DriverManager.getConnection(url);
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, e.name);
            ps.setInt(2, e.score);
            ps.setString(3, e.difficulty);
            ps.setString(4, e.time);
            ps.executeUpdate();
        }
    }

    /**
     * 查询榜单，按分数从高到低（同分先上榜的在前）。
     *
     * @param difficulty 只看某个难度；null 表示不限
     * @param limit      最多返回多少条
     */
    public List<RankEntry> query(String difficulty, int limit) throws SQLException {
        String sql = "SELECT name, score, difficulty, time FROM ranks"
                + (difficulty != null ? " WHERE difficulty = ?" : "")
                + " ORDER BY score DESC, id ASC LIMIT ?";
        List<RankEntry> list = new ArrayList<>();
        try (Connection conn = DriverManager.getConnection(url);
             PreparedStatement ps = conn.prepareStatement(sql)) {
            int i = 1;
            if (difficulty != null) {
                ps.setString(i++, difficulty);
            }
            ps.setInt(i, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new RankEntry(rs.getString(1), rs.getInt(2), rs.getString(3), rs.getString(4)));
                }
            }
        }
        return list;
    }
}
