package com.vxchange.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("order_timeline")
public class OrderTimeline {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long orderId;
    private String text;
    private Integer happened;
    private Long createdAt;
}
