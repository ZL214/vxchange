package com.vxchange.service;

import com.vxchange.entity.SysConfig;
import com.vxchange.mapper.SysConfigMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 平台参数：后台可改，业务侧随时读取。
 * 所有时间/费率/比例参数都从这里取，不要在代码里写死。
 */
@Service
@RequiredArgsConstructor
public class SysConfigService {

    public static final String FEE_RATE = "fee.rate";
    public static final String DEPOSIT_RATE = "deposit.rate";
    public static final String ACCEPT_HOURS = "accept.hours";
    public static final String DELIVER_HOURS = "deliver.hours";
    public static final String AFTER_SALE_DAYS = "after.sale.days";
    public static final String DISPUTE_REPLY_HOURS = "dispute.reply.hours";
    public static final String WITHDRAW_MIN = "withdraw.min";
    public static final String NOTICE = "notice";

    private static final Map<String, String> DEFAULTS = new LinkedHashMap<>();

    static {
        DEFAULTS.put(FEE_RATE, "5");
        DEFAULTS.put(DEPOSIT_RATE, "50");
        DEFAULTS.put(ACCEPT_HOURS, "72");
        DEFAULTS.put(DELIVER_HOURS, "24");
        DEFAULTS.put(AFTER_SALE_DAYS, "7");
        DEFAULTS.put(DISPUTE_REPLY_HOURS, "48");
        DEFAULTS.put(WITHDRAW_MIN, "10");
        DEFAULTS.put(NOTICE, "平台全新上线：全程资金托管，验收 72 小时，结算后 7 天可提现。");
    }

    private final SysConfigMapper sysConfigMapper;
    private final Map<String, String> cache = new ConcurrentHashMap<>();

    public String get(String key) {
        String value = cache.get(key);
        if (value != null) {
            return value;
        }
        SysConfig config = sysConfigMapper.selectById(key);
        String result = config != null ? config.getConfigValue() : DEFAULTS.getOrDefault(key, "");
        cache.put(key, result);
        return result;
    }

    public double getDouble(String key) {
        try {
            return Double.parseDouble(get(key));
        } catch (Exception e) {
            return Double.parseDouble(DEFAULTS.getOrDefault(key, "0"));
        }
    }

    public int getInt(String key) {
        return (int) getDouble(key);
    }

    public long hours(String key) {
        return (long) (getDouble(key) * 3600_000);
    }

    public long days(String key) {
        return (long) (getDouble(key) * 86_400_000);
    }

    public Map<String, String> all() {
        Map<String, String> map = new LinkedHashMap<>(DEFAULTS);
        for (SysConfig config : sysConfigMapper.selectList(null)) {
            map.put(config.getConfigKey(), config.getConfigValue());
        }
        return map;
    }

    public void update(Map<String, String> values, String remark) {
        long now = System.currentTimeMillis();
        values.forEach((key, value) -> {
            SysConfig config = new SysConfig();
            config.setConfigKey(key);
            config.setConfigValue(value);
            config.setRemark(remark);
            config.setUpdatedAt(now);
            if (sysConfigMapper.selectById(key) == null) {
                sysConfigMapper.insert(config);
            } else {
                sysConfigMapper.updateById(config);
            }
            cache.put(key, value);
        });
    }

    /** 初始化默认参数（首次启动时调用） */
    public void initDefaults() {
        List<SysConfig> exists = sysConfigMapper.selectList(null);
        if (!exists.isEmpty()) {
            exists.forEach(c -> cache.put(c.getConfigKey(), c.getConfigValue()));
            return;
        }
        Map<String, String> defaults = new LinkedHashMap<>(DEFAULTS);
        update(defaults, "系统默认");
    }
}
