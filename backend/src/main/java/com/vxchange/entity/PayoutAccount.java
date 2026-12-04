package com.vxchange.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("payout_accounts")
public class PayoutAccount {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private String accountType;
    private String accountNo;
    private String accountName;
    private Integer isDefault;
    private Long createdAt;
}
