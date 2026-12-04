package com.vxchange.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.vxchange.common.BizException;
import com.vxchange.common.MoneyUtil;
import com.vxchange.common.St;
import com.vxchange.dto.ReviewDtos;
import com.vxchange.entity.Dispute;
import com.vxchange.entity.Order;
import com.vxchange.entity.Review;
import com.vxchange.entity.User;
import com.vxchange.mapper.DisputeMapper;
import com.vxchange.mapper.OrderMapper;
import com.vxchange.mapper.ReviewMapper;
import com.vxchange.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ReviewService {

    private final ReviewMapper reviewMapper;
    private final OrderMapper orderMapper;
    private final DisputeMapper disputeMapper;
    private final UserMapper userMapper;
    private final NotifyService notifyService;

    @Transactional
    public void create(Long buyerId, Long orderId, ReviewDtos.CreateReq req) {
        Order order = orderMapper.selectById(orderId);
        if (order == null || !order.getBuyerId().equals(buyerId)) {
            throw new BizException(403, "只能评价自己的订单");
        }
        if (!St.ORDER_COMPLETED.equals(order.getStatus())) {
            throw new BizException("订单完成后才能评价");
        }
        if (order.getReviewed() != null && order.getReviewed() == 1) {
            throw new BizException("这个订单已经评价过了");
        }
        Dispute dispute = disputeMapper.selectOne(new LambdaQueryWrapper<Dispute>()
                .eq(Dispute::getOrderId, orderId)
                .ne(Dispute::getState, St.DISPUTE_DONE)
                .last("limit 1"));
        if (dispute != null) {
            throw new BizException("纠纷处理完成后才能评价");
        }

        long now = System.currentTimeMillis();
        Review review = new Review();
        review.setOrderId(orderId);
        review.setProductId(order.getProductId());
        review.setBuyerId(buyerId);
        review.setSellerId(order.getSellerId());
        review.setStar(req.star());
        review.setContent(req.content());
        review.setTags(req.tags() == null ? null : String.join(",", req.tags()));
        review.setImages(req.images() == null ? null : String.join(",", req.images()));
        review.setAnonymous(Boolean.TRUE.equals(req.anonymous()) ? 1 : 0);
        review.setCreatedAt(now);
        reviewMapper.insert(review);

        order.setReviewed(1);
        orderMapper.updateById(order);

        refreshSellerRating(order.getSellerId());
        notifyService.push(order.getSellerId(), "收到新评价",
                "买家给了你 " + req.star() + " 星评价。", "/seller/dash");
    }

    public void reply(Long sellerId, Long reviewId, String content) {
        Review review = reviewMapper.selectById(reviewId);
        if (review == null) {
            throw new BizException(404, "评价不存在");
        }
        if (!review.getSellerId().equals(sellerId)) {
            throw new BizException(403, "只能回复自己的评价");
        }
        review.setReply(content);
        review.setReplyAt(System.currentTimeMillis());
        reviewMapper.updateById(review);
        notifyService.push(review.getBuyerId(), "卖家回复了你的评价", content, "/orders/" + review.getOrderId());
    }

    public List<ReviewDtos.ReviewVO> listByProduct(Long productId) {
        return toVOs(reviewMapper.selectList(new LambdaQueryWrapper<Review>()
                .eq(Review::getProductId, productId)
                .orderByDesc(Review::getCreatedAt)));
    }

    public List<ReviewDtos.ReviewVO> listBySeller(Long sellerId) {
        return toVOs(reviewMapper.selectList(new LambdaQueryWrapper<Review>()
                .eq(Review::getSellerId, sellerId)
                .orderByDesc(Review::getCreatedAt)
                .last("limit 50")));
    }

    private void refreshSellerRating(Long sellerId) {
        List<Review> reviews = reviewMapper.selectList(new LambdaQueryWrapper<Review>()
                .eq(Review::getSellerId, sellerId));
        if (reviews.isEmpty()) {
            return;
        }
        double avg = reviews.stream().mapToInt(Review::getStar).average().orElse(5.0);
        User update = new User();
        update.setId(sellerId);
        update.setRating(MoneyUtil.round(avg));
        userMapper.updateById(update);
    }

    private List<ReviewDtos.ReviewVO> toVOs(List<Review> reviews) {
        return reviews.stream().map(r -> {
            User buyer = userMapper.selectById(r.getBuyerId());
            boolean anonymous = r.getAnonymous() != null && r.getAnonymous() == 1;
            return new ReviewDtos.ReviewVO(r.getId(), r.getOrderId(), r.getProductId(), null,
                    r.getBuyerId(), anonymous ? "匿名用户" : (buyer == null ? "买家" : buyer.getNickname()),
                    anonymous ? null : (buyer == null ? null : buyer.getAvatar()),
                    r.getStar(), r.getContent(), split(r.getTags()), split(r.getImages()),
                    r.getReply(), r.getReplyAt(), anonymous, r.getCreatedAt());
        }).toList();
    }

    private List<String> split(String text) {
        if (text == null || text.isBlank()) {
            return List.of();
        }
        return Arrays.stream(text.split(",")).filter(s -> !s.isBlank()).collect(Collectors.toList());
    }
}
