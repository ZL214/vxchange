package com.vxchange.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 卖家钱包：在途 / 可提现 / 冻结 / 提现中 / 已提现 / 欠款。
 * 注意：余额只能通过 WalletService 记账修改，禁止在别处直接 set。
 */
@Data
@TableName("wallet_accounts")
public class WalletAccount {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private Double transiting;
    private Double available;
    private Double frozen;
    private Double withdrawing;
    private Double withdrawn;
    private Double debt;
    private Long updatedAt;
}
