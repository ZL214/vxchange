package com.vxchange.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("products")
public class Product {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String productNo;
    private Long sellerId;
    private String title;
    private String game;
    private String server;
    private String type;
    private Double price;
    private Double rentDay;
    private Double depositRate;
    private String level;
    private String rankName;
    private Integer heroes;
    private Integer skins;
    private String bindInfo;
    private String banInfo;
    private String description;
    private String status;
    private String rejectReason;
    private Integer viewCount;
    private Integer tradeCount;
    private Long createdAt;
    private Long updatedAt;
    private Long publishedAt;
}
