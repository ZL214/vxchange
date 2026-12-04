package com.vxchange.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("withdrawals")
public class Withdrawal {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String withdrawNo;
    private Long sellerId;
    private Double amount;
    private String status;
    private String accountSnapshot;
    private String handleNote;
    private Long operatorId;
    private Long createdAt;
    private Long handledAt;
}
