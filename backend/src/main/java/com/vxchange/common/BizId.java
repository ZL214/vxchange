package com.vxchange.common;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 业务单号生成，例如 DD20261204153012345。
 * 时间精确到秒 + 自增序列，保证同一秒内批量生成也不会重复。
 */
public final class BizId {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private static final AtomicLong SEQ = new AtomicLong(100);

    private BizId() {
    }

    public static synchronized String of(String prefix) {
        String time = LocalDateTime.now().format(FMT);
        long seq = SEQ.incrementAndGet();
        return prefix + time + String.format("%04d", seq % 10000);
    }

    public static String productNo() {
        return of("P");
    }

    public static String orderNo() {
        return of("DD");
    }

    public static String disputeNo() {
        return of("JF");
    }

    public static String withdrawNo() {
        return of("TX");
    }
}
