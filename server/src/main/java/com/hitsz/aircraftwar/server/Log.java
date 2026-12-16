package com.hitsz.aircraftwar.server;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/** 最简单的带时间戳的控制台日志 */
final class Log {
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("HH:mm:ss.SSS");

    private Log() {
    }

    static void info(String msg) {
        System.out.println(LocalTime.now().format(FMT) + "  " + msg);
    }
}
