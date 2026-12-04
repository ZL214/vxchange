package com.vxchange.common;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * 金额工具：全部用 BigDecimal 计算，最后保留 2 位小数，避免浮点误差。
 */
public final class MoneyUtil {

    private MoneyUtil() {
    }

    public static BigDecimal of(Double value) {
        return value == null ? BigDecimal.ZERO : BigDecimal.valueOf(value);
    }

    public static double round(Double value) {
        return of(value).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }

    public static double multiply(Double a, Double b) {
        return round(of(a).multiply(of(b)).doubleValue());
    }

    /** 按百分数费率抽取服务费，例如 amount=1880, rate=5 → 94.00 */
    public static double fee(Double base, Double percentRate) {
        return round(of(base).multiply(of(percentRate)).divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP).doubleValue());
    }

    public static double add(Double a, Double b) {
        return round(of(a).add(of(b)).doubleValue());
    }

    public static double subtract(Double a, Double b) {
        return round(of(a).subtract(of(b)).doubleValue());
    }

    public static double max(double a, double b) {
        return Math.max(a, b);
    }

    public static double min(double a, double b) {
        return Math.min(a, b);
    }

    public static boolean gtZero(Double value) {
        return of(value).compareTo(BigDecimal.ZERO) > 0;
    }

    public static boolean lt(Double a, Double b) {
        return of(a).compareTo(of(b)) < 0;
    }
}
