package com.hitsz.aircraftwar2026.dao;

import java.util.List;

/**
 * 排行榜数据访问接口。
 * 文件存储与 SQLite 存储提供同一套接口，界面层与 Adapter 只依赖本接口，
 * 换存储方式只需替换实现类。
 */
public interface RecordDao {
    /** 新增一条记录 */
    void addRecord(Record record);

    /** 取出当前难度的全部记录，按分数从高到低排序 */
    List<Record> getAllRecords();

    /** 删除一条记录 */
    void deleteRecord(Record record);
}
