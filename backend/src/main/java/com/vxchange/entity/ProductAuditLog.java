package com.vxchange.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("product_audit_logs")
public class ProductAuditLog {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long productId;
    private String action;
    private Long operatorId;
    private String reason;
    private String detail;
    private Long createdAt;
}
