package com.vxchange.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("orders")
public class Order {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String orderNo;
    private Long productId;
    private Long buyerId;
    private Long sellerId;
    private String mode;
    private String titleSnapshot;
    private String gameSnapshot;
    private String serverSnapshot;
    private Integer days;
    private Double rentAmount;
    private Double depositAmount;
    private Double totalAmount;
    private Double feeRate;
    private Double feeAmount;
    private Double sellerIncome;
    private String status;
    private Long payAt;
    private Long deliverDeadline;
    private Long deliverAt;
    private Long acceptDeadline;
    private Long rentEndAt;
    private Long settledAt;
    private Long afterSaleUntil;
    private Integer extendUsed;
    private Integer reviewed;
    private String cancelReason;
    private Double refundAmount;
    private String refundReason;
    private Long refundAt;
    private Long createdAt;
    private Long updatedAt;
}
