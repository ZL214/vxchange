package com.vxchange.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("disputes")
public class Dispute {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String disputeNo;
    private Long orderId;
    private Long buyerId;
    private Long sellerId;
    private String reason;
    private String description;
    private String state;
    private Long replyDeadline;
    private String sellerReply;
    private Long replyAt;
    private String verdict;
    private Double refundAmount;
    private String adminNote;
    private Long judgeId;
    private Long judgedAt;
    private Long createdAt;
}
