package com.vxchange.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("order_accounts")
public class OrderAccount {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long orderId;
    private String accountUser;
    private String accountPwd;
    private String note;
    private Integer visible;
    private Long createdAt;
}
