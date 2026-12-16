package com.hitsz.aircraftwar.server;

/**
 * 一条云排行榜记录，也是接口 JSON 的数据格式：
 * {"name":"张三","score":980,"difficulty":"EASY","time":"12-16 18:30"}
 * （上传时客户端只需要给 name、score、difficulty，time 由服务端生成）
 */
public class RankEntry {
    public String name;
    public int score;
    public String difficulty;
    public String time;

    public RankEntry() {
    }

    public RankEntry(String name, int score, String difficulty, String time) {
        this.name = name;
        this.score = score;
        this.difficulty = difficulty;
        this.time = time;
    }
}
