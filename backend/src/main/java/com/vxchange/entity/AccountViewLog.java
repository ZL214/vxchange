package com.vxchange.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("account_view_logs")
public class AccountViewLog {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long orderId;
    private Long viewerId;
    private String action;
    private String ip;
    private Long createdAt;
}
