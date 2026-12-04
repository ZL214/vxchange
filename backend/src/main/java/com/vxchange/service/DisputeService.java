package com.vxchange.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.vxchange.common.*;
import com.vxchange.dto.DisputeDtos;
import com.vxchange.entity.*;
import com.vxchange.mapper.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class DisputeService {

    private final DisputeMapper disputeMapper;
    private final DisputeEvidenceMapper evidenceMapper;
    private final OrderMapper orderMapper;
    private final ProductMapper productMapper;
    private final UserMapper userMapper;
    private final AdminLogMapper adminLogMapper;
    private final WalletService walletService;
    private final SysConfigService configService;
    private final NotifyService notifyService;
    private final OrderService orderService;

    /* ==================== 买家发起 ==================== */

    @Transactional
    public Long create(Long buyerId, Long orderId, DisputeDtos.CreateReq req) {
        Order order = orderMapper.selectById(orderId);
        if (order == null || !order.getBuyerId().equals(buyerId)) {
            throw new BizException(403, "无权对该订单发起申诉");
        }
        if (St.ORDER_DISPUTE.equals(order.getStatus())) {
            throw new BizException("该订单已有进行中的纠纷");
        }
        boolean inAccept = St.ORDER_TO_ACCEPT.equals(order.getStatus());
        boolean renting = St.ORDER_RENTING.equals(order.getStatus());
        boolean inAfterSale = St.ORDER_COMPLETED.equals(order.getStatus())
                && order.getAfterSaleUntil() != null
                && System.currentTimeMillis() < order.getAfterSaleUntil();
        if (!inAccept && !renting && !inAfterSale) {
            throw new BizException("当前订单不在可申诉时间范围内");
        }

        long now = System.currentTimeMillis();
        Dispute dispute = new Dispute();
        dispute.setDisputeNo(BizId.disputeNo());
        dispute.setOrderId(orderId);
        dispute.setBuyerId(buyerId);
        dispute.setSellerId(order.getSellerId());
        dispute.setReason(req.reason());
        dispute.setDescription(req.description());
        dispute.setState(St.DISPUTE_SELLER_REPLY);
        dispute.setReplyDeadline(now + configService.hours(SysConfigService.DISPUTE_REPLY_HOURS));
        dispute.setRefundAmount(0.0);
        dispute.setCreatedAt(now);
        disputeMapper.insert(dispute);

        if (req.images() != null) {
            for (String url : req.images()) {
                if (url == null || url.isBlank()) {
                    continue;
                }
                DisputeEvidence evidence = new DisputeEvidence();
                evidence.setDisputeId(dispute.getId());
                evidence.setUploaderId(buyerId);
                evidence.setType("IMAGE");
                evidence.setUrl(url);
                evidence.setCreatedAt(now);
                evidenceMapper.insert(evidence);
            }
        }

        boolean alreadySettled = order.getSettledAt() != null;
        order.setStatus(St.ORDER_DISPUTE);
        order.setUpdatedAt(now);
        orderMapper.updateById(order);

        // 已结算的钱从在途/可提转入冻结；未结算的订单卖家还没拿到钱，冻结额为 0
        if (alreadySettled) {
            walletService.freezeForDispute(order.getSellerId(), order.getOrderNo(), order.getSellerIncome());
        }

        orderService.addTimeline(orderId, "买家发起售后申诉：" + req.reason() + "，订单资金冻结", true);
        notifyService.push(order.getSellerId(), "买家发起申诉",
                "订单 " + order.getOrderNo() + " 买家申诉：" + req.reason()
                        + "，请在 " + configService.getInt(SysConfigService.DISPUTE_REPLY_HOURS) + " 小时内答辩。",
                "/seller/disputes");
        notifyService.pushAdmins("新纠纷待处理", "工单 " + dispute.getDisputeNo() + " 已创建，等待卖家答辩。", "/admin/disputes");
        return dispute.getId();
    }

    /* ==================== 卖家答辩 ==================== */

    @Transactional
    public void reply(Long sellerId, Long disputeId, String content) {
        Dispute dispute = requireDispute(disputeId);
        if (!dispute.getSellerId().equals(sellerId)) {
            throw new BizException(403, "只能答辩自己的纠纷");
        }
        if (!St.DISPUTE_SELLER_REPLY.equals(dispute.getState())) {
            throw new BizException("当前状态不能提交答辩");
        }
        long now = System.currentTimeMillis();
        dispute.setSellerReply(content);
        dispute.setReplyAt(now);
        dispute.setState(St.DISPUTE_JUDGING);
        disputeMapper.updateById(dispute);

        Order order = orderMapper.selectById(dispute.getOrderId());
        if (order != null) {
            orderService.addTimeline(order.getId(), "卖家已提交答辩，等待平台裁决", true);
        }
        notifyService.push(dispute.getBuyerId(), "卖家已答辩",
                "工单 " + dispute.getDisputeNo() + " 卖家已提交答辩，平台正在裁决。", "/orders/" + dispute.getOrderId());
        notifyService.pushAdmins("纠纷待裁决", "工单 " + dispute.getDisputeNo() + " 已答辩，等待你裁决。", "/admin/disputes");
    }

    /* ==================== 管理员裁决 ==================== */

    @Transactional
    public void judge(Long adminId, Long disputeId, DisputeDtos.JudgeReq req) {
        Dispute dispute = requireDispute(disputeId);
        if (St.DISPUTE_DONE.equals(dispute.getState())) {
            throw new BizException("该纠纷已裁决");
        }
        Order order = orderMapper.selectById(dispute.getOrderId());
        if (order == null) {
            throw new BizException("订单不存在");
        }
        long now = System.currentTimeMillis();
        double total = order.getTotalAmount();
        double frozenAmount = order.getSettledAt() != null ? order.getSellerIncome() : 0;

        String verdict = req.verdict();
        double refund;
        double remainToSeller;

        if (St.VERDICT_FULL.equals(verdict)) {
            refund = total;
            remainToSeller = 0;
            order.setStatus(St.ORDER_REFUNDED);
            order.setRefundAmount(refund);
            order.setRefundReason("平台裁决：全额退款");
            order.setRefundAt(now);
            restoreProduct(order);
        } else if (St.VERDICT_PART.equals(verdict)) {
            refund = req.refundAmount() == null ? 0 : MoneyUtil.round(req.refundAmount());
            if (refund <= 0 || refund >= total) {
                throw new BizException("部分退款金额需大于 0 且小于订单实付金额");
            }
            // 退款先冲押金：押金不计入卖家收入与抽成基数，退押金不应让卖家受损
            double deposit = order.getDepositAmount() == null ? 0 : order.getDepositAmount();
            double refundToDeposit = Math.min(refund, deposit);
            double refundToRent = MoneyUtil.subtract(refund, refundToDeposit);
            // 只有冲租金的部分才按比例退还服务费，差额由卖家承担
            double rentBase = St.MODE_RENT.equals(order.getMode()) ? order.getRentAmount() : total;
            double feeRefund = MoneyUtil.gtZero(rentBase)
                    ? MoneyUtil.multiply(order.getFeeAmount(), refundToRent / rentBase) : 0;
            double sellerBearer = Math.max(0, MoneyUtil.subtract(refundToRent, feeRefund));
            remainToSeller = MoneyUtil.subtract(order.getSellerIncome(), sellerBearer);
            order.setStatus(St.ORDER_COMPLETED);
            order.setRefundAmount(refund);
            order.setRefundReason("平台裁决：部分退款 ¥" + refund
                    + (MoneyUtil.gtZero(refundToDeposit) ? "（含押金 ¥" + refundToDeposit + "）" : "")
                    + (MoneyUtil.gtZero(feeRefund) ? "，退还服务费 ¥" + feeRefund : ""));
            order.setRefundAt(now);
            order.setAfterSaleUntil(now + configService.days(SysConfigService.AFTER_SALE_DAYS));
        } else if (St.VERDICT_REJECT.equals(verdict)) {
            refund = 0;
            remainToSeller = order.getSellerIncome();
            order.setStatus(St.ORDER_COMPLETED);
            order.setSettledAt(order.getSettledAt() == null ? now : order.getSettledAt());
            order.setAfterSaleUntil(now + configService.days(SysConfigService.AFTER_SALE_DAYS));
        } else {
            throw new BizException("未知的裁决结果");
        }

        order.setUpdatedAt(now);
        orderMapper.updateById(order);

        dispute.setState(St.DISPUTE_DONE);
        dispute.setVerdict(verdict);
        dispute.setRefundAmount(refund);
        dispute.setAdminNote(req.note());
        dispute.setJudgeId(adminId);
        dispute.setJudgedAt(now);
        disputeMapper.updateById(dispute);

        if (MoneyUtil.gtZero(frozenAmount)) {
            // 已结算订单：冻结金额按裁决结果解除冻结
            walletService.settleDispute(order.getSellerId(), order.getOrderNo(), frozenAmount,
                    remainToSeller, verdictNote(verdict));
        } else if (St.VERDICT_FULL.equals(verdict)) {
            // 未结算订单且全额退款：卖家从未入账，无需处理钱包（商品已由 restoreProduct 回在售）
        } else {
            // 未结算订单的驳回 / 部分退款：必须补上完整结算收尾，
            // 否则商品会卡在「交易中」、成交数不增加、租号押金不退
            orderService.settleByDispute(order, verdictNote(verdict), remainToSeller, refund);
        }

        adminLog(adminId, "JUDGE_DISPUTE", "DISPUTE", dispute.getDisputeNo(),
                "裁决 " + verdict + "，退款 ¥" + refund);

        orderService.addTimeline(order.getId(), "平台裁决：" + verdictNote(verdict)
                + (MoneyUtil.gtZero(refund) ? "，退款 ¥" + MoneyUtil.round(refund) : ""), true);
        notifyService.push(dispute.getBuyerId(), "纠纷已裁决",
                "工单 " + dispute.getDisputeNo() + " 裁决结果：" + verdictNote(verdict)
                        + (MoneyUtil.gtZero(refund) ? "，退款 ¥" + MoneyUtil.round(refund) + " 原路退回。" : "。"),
                "/orders/" + order.getId());
        notifyService.push(dispute.getSellerId(), "纠纷已裁决",
                "工单 " + dispute.getDisputeNo() + " 裁决结果：" + verdictNote(verdict) + "。", "/seller/wallet");
    }

    private String verdictNote(String verdict) {
        return switch (verdict) {
            case St.VERDICT_FULL -> "全额退款";
            case St.VERDICT_PART -> "部分退款";
            default -> "驳回申诉";
        };
    }

    private void restoreProduct(Order order) {
        Product product = productMapper.selectById(order.getProductId());
        if (product == null) {
            return;
        }
        long now = System.currentTimeMillis();
        if (St.MODE_SALE.equals(order.getMode())) {
            // 整号出售已交付后退款：账号大概率已被买家改绑，不能自动重新上架，
            // 否则卖家可能在已失去账号控制权的情况下二次出售。置为下架，由卖家确认后手动上架。
            product.setStatus(St.PROD_OFF_SHELF);
        } else {
            // 租号退款：账号控制权仍在卖家手里，租期已止，可以直接回到在售
            product.setStatus(St.PROD_ON_SALE);
            product.setPublishedAt(now);
        }
        product.setUpdatedAt(now);
        productMapper.updateById(product);
    }

    /* ==================== 查询 ==================== */

    public Dispute requireDispute(Long id) {
        Dispute dispute = disputeMapper.selectById(id);
        if (dispute == null) {
            throw new BizException(404, "纠纷工单不存在");
        }
        return dispute;
    }

    public List<DisputeDtos.DisputeVO> listBySeller(Long sellerId) {
        return list(new LambdaQueryWrapper<Dispute>().eq(Dispute::getSellerId, sellerId));
    }

    public List<DisputeDtos.DisputeVO> listByBuyer(Long buyerId) {
        return list(new LambdaQueryWrapper<Dispute>().eq(Dispute::getBuyerId, buyerId));
    }

    public List<DisputeDtos.DisputeVO> listForAdmin(String state) {
        LambdaQueryWrapper<Dispute> wrapper = new LambdaQueryWrapper<Dispute>()
                .orderByDesc(Dispute::getCreatedAt);
        if (state != null && !state.isBlank() && !"ALL".equals(state)) {
            wrapper.eq(Dispute::getState, state);
        }
        return list(wrapper);
    }

    private List<DisputeDtos.DisputeVO> list(LambdaQueryWrapper<Dispute> wrapper) {
        wrapper.orderByDesc(Dispute::getCreatedAt).last("limit 100");
        return disputeMapper.selectList(wrapper).stream().map(this::toVO).toList();
    }

    public DisputeDtos.DisputeVO detail(Long disputeId, Long userId) {
        Dispute dispute = requireDispute(disputeId);
        if (!dispute.getBuyerId().equals(userId) && !dispute.getSellerId().equals(userId)
                && (UserContext.get() == null || !UserContext.get().isAdmin())) {
            throw new BizException(403, "无权查看该工单");
        }
        return toVO(dispute);
    }

    private DisputeDtos.DisputeVO toVO(Dispute dispute) {
        Order order = orderMapper.selectById(dispute.getOrderId());
        List<DisputeEvidence> evidences = evidenceMapper.selectList(new LambdaQueryWrapper<DisputeEvidence>()
                .eq(DisputeEvidence::getDisputeId, dispute.getId())
                .orderByAsc(DisputeEvidence::getId));
        List<DisputeDtos.EvidenceVO> evidenceVOs = evidences.stream().map(e -> {
            User uploader = userMapper.selectById(e.getUploaderId());
            return new DisputeDtos.EvidenceVO(e.getId(), e.getUploaderId(),
                    uploader == null ? "" : uploader.getNickname(), e.getType(), e.getUrl(),
                    e.getContent(), e.getCreatedAt());
        }).toList();
        User buyer = userMapper.selectById(dispute.getBuyerId());
        User seller = userMapper.selectById(dispute.getSellerId());
        return new DisputeDtos.DisputeVO(
                dispute.getId(), dispute.getDisputeNo(), dispute.getOrderId(),
                order == null ? null : order.getOrderNo(),
                dispute.getBuyerId(), buyer == null ? "买家" : buyer.getNickname(),
                dispute.getSellerId(), seller == null ? "卖家" : seller.getNickname(),
                dispute.getReason(), dispute.getDescription(), dispute.getState(),
                dispute.getReplyDeadline(), dispute.getSellerReply(), dispute.getReplyAt(),
                dispute.getVerdict(), dispute.getRefundAmount(), dispute.getAdminNote(),
                dispute.getCreatedAt(), dispute.getJudgedAt(), evidenceVOs,
                order == null ? null : orderService.toVO(order));
    }

    /** 买家补充举证 */
    public void addEvidence(Long userId, Long disputeId, List<String> images) {
        Dispute dispute = requireDispute(disputeId);
        if (!dispute.getBuyerId().equals(userId) && !dispute.getSellerId().equals(userId)) {
            throw new BizException(403, "无权上传材料");
        }
        long now = System.currentTimeMillis();
        for (String url : images) {
            DisputeEvidence evidence = new DisputeEvidence();
            evidence.setDisputeId(disputeId);
            evidence.setUploaderId(userId);
            evidence.setType("IMAGE");
            evidence.setUrl(url);
            evidence.setCreatedAt(now);
            evidenceMapper.insert(evidence);
        }
        Order order = orderMapper.selectById(dispute.getOrderId());
        if (order != null) {
            orderService.addTimeline(order.getId(), "一方补充了举证材料", true);
        }
    }

    public void adminLog(Long adminId, String action, String targetType, String targetId, String detail) {
        AdminLog log = new AdminLog();
        log.setAdminId(adminId);
        log.setAction(action);
        log.setTargetType(targetType);
        log.setTargetId(targetId);
        log.setDetail(detail);
        log.setCreatedAt(System.currentTimeMillis());
        adminLogMapper.insert(log);
    }
}
