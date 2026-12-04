package com.vxchange.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("dispute_evidences")
public class DisputeEvidence {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long disputeId;
    private Long uploaderId;
    private String type;
    private String url;
    private String content;
    private Long createdAt;
}
