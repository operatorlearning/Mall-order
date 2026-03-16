package com.mall.order.util;

import java.net.InetAddress;
import java.net.UnknownHostException;

/**
 * 雪花算法ID生成器
 * 分布式唯一ID: 时间戳(41位) + 机器ID(5位) + 数据中心ID(5位) + 序列号(12位)
 */
public class SnowflakeIdGenerator {

    /** 开始时间戳 (2024-01-01) */
    private static final long START_TIMESTAMP = 1704067200000L;

    /** 机器ID位数 */
    private static final long WORKER_ID_BITS = 5L;
    /** 数据中心ID位数 */
    private static final long DATA_CENTER_ID_BITS = 5L;
    /** 序列号位数 */
    private static final long SEQUENCE_BITS = 12L;

    /** 最大值 */
    private static final long MAX_WORKER_ID = ~(-1L << WORKER_ID_BITS);
    private static final long MAX_DATA_CENTER_ID = ~(-1L << DATA_CENTER_ID_BITS);
    private static final long MAX_SEQUENCE = ~(-1L << SEQUENCE_BITS);

    /** 位移 */
    private static final long WORKER_ID_SHIFT = SEQUENCE_BITS;
    private static final long DATA_CENTER_ID_SHIFT = SEQUENCE_BITS + WORKER_ID_BITS;
    private static final long TIMESTAMP_LEFT_SHIFT = SEQUENCE_BITS + WORKER_ID_BITS + DATA_CENTER_ID_BITS;

    private final long workerId;
    private final long dataCenterId;
    private long sequence = 0L;
    private long lastTimestamp = -1L;

    private static final SnowflakeIdGenerator INSTANCE = new SnowflakeIdGenerator(getWorkId(), 1);

    public SnowflakeIdGenerator(long workerId, long dataCenterId) {
        if (workerId > MAX_WORKER_ID || workerId < 0) {
            throw new IllegalArgumentException("Worker ID超出范围");
        }
        if (dataCenterId > MAX_DATA_CENTER_ID || dataCenterId < 0) {
            throw new IllegalArgumentException("DataCenter ID超出范围");
        }
        this.workerId = workerId;
        this.dataCenterId = dataCenterId;
    }

    /**
     * 生成下一个ID
     */
    public synchronized long nextId() {
        long timestamp = System.currentTimeMillis();

        if (timestamp < lastTimestamp) {
            throw new RuntimeException("时钟回拨, 拒绝生成ID");
        }

        if (timestamp == lastTimestamp) {
            sequence = (sequence + 1) & MAX_SEQUENCE;
            if (sequence == 0) {
                timestamp = waitNextMillis(lastTimestamp);
            }
        } else {
            sequence = 0L;
        }

        lastTimestamp = timestamp;

        return ((timestamp - START_TIMESTAMP) << TIMESTAMP_LEFT_SHIFT)
                | (dataCenterId << DATA_CENTER_ID_SHIFT)
                | (workerId << WORKER_ID_SHIFT)
                | sequence;
    }

    /**
     * 生成订单号 (字符串格式)
     */
    public static String generateOrderNo() {
        return String.valueOf(INSTANCE.nextId());
    }

    /**
     * 生成ID
     */
    public static long generateId() {
        return INSTANCE.nextId();
    }

    private long waitNextMillis(long lastTimestamp) {
        long timestamp = System.currentTimeMillis();
        while (timestamp <= lastTimestamp) {
            timestamp = System.currentTimeMillis();
        }
        return timestamp;
    }

    /**
     * 根据机器IP生成WorkerId
     */
    private static long getWorkId() {
        try {
            InetAddress address = InetAddress.getLocalHost();
            byte[] ipAddressBytes = address.getAddress();
            return ((ipAddressBytes[ipAddressBytes.length - 2] & 0B11) << 3)
                    | (ipAddressBytes[ipAddressBytes.length - 1] & 0B111);
        } catch (UnknownHostException e) {
            return 1L;
        }
    }
}
