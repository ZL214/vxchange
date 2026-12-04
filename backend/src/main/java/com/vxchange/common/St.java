package com.vxchange.common;

/**
 * 全项目状态常量（与 schema.sql 中的枚举一一对应）。
 */
public final class St {

    private St() {
    }

    // 用户
    public static final String ROLE_USER = "USER";
    public static final String ROLE_ADMIN = "ADMIN";
    public static final String USER_NORMAL = "NORMAL";
    public static final String USER_WARNING = "WARNING";
    public static final String USER_BANNED = "BANNED";

    // 商品
    public static final String PROD_DRAFT = "DRAFT";
    public static final String PROD_PENDING = "PENDING";
    public static final String PROD_ON_SALE = "ON_SALE";
    public static final String PROD_REJECTED = "REJECTED";
    public static final String PROD_PAUSED = "PAUSED";
    public static final String PROD_TRADING = "TRADING";
    public static final String PROD_SOLD = "SOLD";
    public static final String PROD_OFF_SHELF = "OFF_SHELF";

    // 交易方式
    public static final String MODE_SALE = "SALE";
    public static final String MODE_RENT = "RENT";

    // 订单
    public static final String ORDER_TO_PAY = "TO_PAY";
    public static final String ORDER_TO_DELIVER = "TO_DELIVER";
    public static final String ORDER_TO_ACCEPT = "TO_ACCEPT";
    public static final String ORDER_RENTING = "RENTING";
    public static final String ORDER_COMPLETED = "COMPLETED";
    public static final String ORDER_DISPUTE = "DISPUTE";
    public static final String ORDER_CANCELLED = "CANCELLED";
    public static final String ORDER_REFUNDED = "REFUNDED";

    // 纠纷
    public static final String DISPUTE_SELLER_REPLY = "SELLER_REPLY";
    public static final String DISPUTE_JUDGING = "JUDGING";
    public static final String DISPUTE_DONE = "DONE";
    public static final String VERDICT_FULL = "FULL_REFUND";
    public static final String VERDICT_PART = "PART_REFUND";
    public static final String VERDICT_REJECT = "REJECT";

    // 提现
    public static final String WD_PENDING = "PENDING";
    public static final String WD_DONE = "DONE";
    public static final String WD_REJECTED = "REJECTED";

    // 流水方向
    public static final String DIR_IN = "IN";
    public static final String DIR_OUT = "OUT";
    public static final String DIR_HOLD = "HOLD";
}
