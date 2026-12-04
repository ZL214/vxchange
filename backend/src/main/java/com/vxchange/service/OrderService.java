package com.vxchange.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.vxchange.common.*;
import com.vxchange.dto.DisputeDtos;
import com.vxchange.dto.OrderDtos;
import com.vxchange.entity.*;
import com.vxchange.mapper.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderMapper orderMapper;
    private final ProductMapper productMapper;
    private final ProductImageMapper imageMapper;
    private final UserMapper userMapper;
    private final OrderAccountMapper orderAccountMapper;
    private final OrderTimelineMapper timelineMapper;
    private final AccountViewLogMapper viewLogMapper;
    private final DisputeMapper disputeMapper;
    private final DisputeEvidenceMapper evidenceMapper;
    private final WalletLedgerMapper ledgerMapper;
    private final WalletService walletService;
    private final SysConfigService configService;
    private final NotifyService notifyService;
    private final CryptoUtil cryptoUtil;

    private static final long DAY = 86_400_000L;
    private static final long HOUR = 3_600_000L;

    /* ==================== 计价 ==================== */

    public OrderDtos.PricePreview preview(Long productId, String mode, Integer days) {
        Product product = productMapper.selectById(productId);
        if (product == null) {
            throw new BizException(404, "商品不存在");
        }
        int rentDays = days == null || days < 1 ? 1 : days;
        double feeRate = configService.getDouble(SysConfigService.FEE_RATE);
        if (St.MODE_SALE.equals(mode)) {
            double total = product.getPrice() == null ? 0 : product.getPrice();
            double fee = MoneyUtil.fee(total, feeRate);
            return new OrderDtos.PricePreview(0, 0, total, fee, MoneyUtil.subtract(total, fee),
                    product.getDepositRate());
        }
        double rent = MoneyUtil.multiply(product.getRentDay(), (double) rentDays);
        double deposit = MoneyUtil.multiply(rent, product.getDepositRate());
        double total = MoneyUtil.add(rent, deposit);
        double fee = MoneyUtil.fee(rent, feeRate);
        return new OrderDtos.PricePreview(rent, deposit, total, fee,
                MoneyUtil.subtract(rent, fee), product.getDepositRate());
    }

    /* ==================== 下单 / 支付 ==================== */

    @Transactional
    public Long create(Long buyerId, OrderDtos.CreateReq req) {
        Product product = productMapper.selectById(req.productId());
        if (product == null || !St.PROD_ON_SALE.equals(product.getStatus())) {
            throw new BizException("该商品当前不可交易");
        }
        if (product.getSellerId().equals(buyerId)) {
            throw new BizException("不能购买自己发布的账号");
        }
        if (St.MODE_SALE.equals(req.mode()) && product.getPrice() == null) {
            throw new BizException("该商品不支持整号出售");
        }
        if (St.MODE_RENT.equals(req.mode()) && product.getRentDay() == null) {
            throw new BizException("该商品不支持出租");
        }
        if (St.MODE_RENT.equals(req.mode()) && (req.days() == null || req.days() < 1)) {
            throw new BizException("租期至少 1 天");
        }
        if (St.MODE_RENT.equals(req.mode()) && req.days() > 90) {
            throw new BizException("租期最长 90 天");
        }

        int days = St.MODE_RENT.equals(req.mode()) ? req.days() : 0;
        OrderDtos.PricePreview price = preview(product.getId(), req.mode(), days);
        long now = System.currentTimeMillis();

        Order order = new Order();
        order.setOrderNo(BizId.orderNo());
        order.setProductId(product.getId());
        order.setBuyerId(buyerId);
        order.setSellerId(product.getSellerId());
        order.setMode(req.mode());
        order.setTitleSnapshot(product.getTitle());
        order.setGameSnapshot(product.getGame());
        order.setServerSnapshot(product.getServer());
        order.setDays(days);
        order.setRentAmount(price.rent());
        order.setDepositAmount(price.deposit());
        order.setTotalAmount(price.total());
        order.setFeeRate(configService.getDouble(SysConfigService.FEE_RATE));
        order.setFeeAmount(price.fee());
        order.setSellerIncome(price.sellerIncome());
        order.setStatus(St.ORDER_TO_PAY);
        order.setExtendUsed(0);
        order.setReviewed(0);
        order.setRefundAmount(0.0);
        order.setCreatedAt(now);
        order.setUpdatedAt(now);
        orderMapper.insert(order);

        addTimeline(order.getId(), "订单已创建，等待买家付款", true);
        return order.getId();
    }

    /** 模拟支付：钱进平台托管，不进卖家账户 */
    @Transactional
    public void pay(Long buyerId, Long orderId) {
        Order order = requireOrder(orderId);
        if (!order.getBuyerId().equals(buyerId)) {
            throw new BizException(403, "只能支付自己的订单");
        }
        if (!St.ORDER_TO_PAY.equals(order.getStatus())) {
            throw new BizException("订单当前状态不能支付");
        }
        long now = System.currentTimeMillis();

        // 扣库存（一物一件）：条件更新保证同一商品不会被两人同时买走
        int locked = productMapper.update(null, new LambdaUpdateWrapper<Product>()
                .eq(Product::getId, order.getProductId())
                .eq(Product::getStatus, St.PROD_ON_SALE)
                .set(Product::getStatus, St.PROD_TRADING)
                .set(Product::getUpdatedAt, now));
        if (locked == 0) {
            throw new BizException("手慢了，该账号刚被别人下单");
        }

        order.setStatus(St.ORDER_TO_DELIVER);
        order.setPayAt(now);
        order.setDeliverDeadline(now + configService.hours(SysConfigService.DELIVER_HOURS));
        order.setUpdatedAt(now);
        orderMapper.updateById(order);

        addTimeline(order.getId(), "买家已付款 ¥" + MoneyUtil.round(order.getTotalAmount())
                + "，资金由平台托管，卖家不可直接使用", true);
        addTimeline(order.getId(), "等待卖家交付账号（超时自动取消并全额退款）", true);
        notifyService.push(order.getSellerId(), "有新订单待交付",
                "《" + order.getTitleSnapshot() + "》买家已付款，请在规定时间内完成交付。", "/seller/orders");
        notifyService.push(order.getBuyerId(), "支付成功",
                "订单 " + order.getOrderNo() + " 已付款 ¥" + MoneyUtil.round(order.getTotalAmount())
                        + "，资金由平台托管。", "/orders");
    }

    /* ==================== 交付 ==================== */

    @Transactional
    public void deliver(Long sellerId, Long orderId, OrderDtos.DeliverReq req) {
        Order order = requireOrder(orderId);
        if (!order.getSellerId().equals(sellerId)) {
            throw new BizException(403, "只能操作自己的订单");
        }
        if (!St.ORDER_TO_DELIVER.equals(order.getStatus())) {
            throw new BizException("订单当前状态不能交付");
        }
        if (System.currentTimeMillis() > order.getDeliverDeadline()) {
            throw new BizException("交付已超时，订单将自动取消");
        }
        long now = System.currentTimeMillis();

        OrderAccount account = new OrderAccount();
        account.setOrderId(orderId);
        account.setAccountUser(cryptoUtil.encrypt(req.accountUser().trim()));
        account.setAccountPwd(cryptoUtil.encrypt(req.accountPwd().trim()));
        account.setNote(req.note());
        account.setVisible(1);
        account.setCreatedAt(now);
        orderAccountMapper.insert(account);

        viewLog(orderId, sellerId, "DELIVER");

        if (St.MODE_SALE.equals(order.getMode())) {
            order.setStatus(St.ORDER_TO_ACCEPT);
            order.setAcceptDeadline(now + configService.hours(SysConfigService.ACCEPT_HOURS));
        } else {
            order.setStatus(St.ORDER_RENTING);
            order.setRentEndAt(now + (long) order.getDays() * DAY);
        }
        order.setDeliverAt(now);
        order.setUpdatedAt(now);
        orderMapper.updateById(order);

        addTimeline(orderId, "卖家已交付账号信息（加密保存，仅买家可见）", true);
        notifyService.push(order.getBuyerId(), "卖家已交付",
                "订单 " + order.getOrderNo() + " 已交付，请及时登录验号。", "/orders/" + orderId);
    }

    /** 卖家申请延期交付，只能申请一次 */
    @Transactional
    public void extendDeliver(Long sellerId, Long orderId) {
        Order order = requireOrder(orderId);
        if (!order.getSellerId().equals(sellerId)) {
            throw new BizException(403, "只能操作自己的订单");
        }
        if (!St.ORDER_TO_DELIVER.equals(order.getStatus())) {
            throw new BizException("当前状态不支持延期");
        }
        if (order.getExtendUsed() != null && order.getExtendUsed() >= 1) {
            throw new BizException("已经申请过一次延期，不能再申请");
        }
        order.setExtendUsed(1);
        order.setDeliverDeadline(order.getDeliverDeadline() + 24 * HOUR);
        order.setUpdatedAt(System.currentTimeMillis());
        orderMapper.updateById(order);
        addTimeline(orderId, "卖家申请延期交付 24 小时", true);
        notifyService.push(order.getBuyerId(), "卖家申请延期交付",
                "订单 " + order.getOrderNo() + " 交付时间延长 24 小时。", "/orders/" + orderId);
    }

    /** 买家查看账号信息（留痕） */
    public OrderDtos.AccountInfo account(Long orderId, Long userId) {
        Order order = requireOrder(orderId);
        OrderAccount account = orderAccountMapper.selectOne(new LambdaQueryWrapper<OrderAccount>()
                .eq(OrderAccount::getOrderId, orderId));
        if (account == null) {
            return new OrderDtos.AccountInfo(null, null, null, false, "卖家还没有交付账号信息");
        }
        boolean buyerSide = order.getBuyerId().equals(userId)
                || (UserContext.get() != null && UserContext.get().isAdmin());
        if (!buyerSide) {
            throw new BizException(403, "无权查看账号信息");
        }
        boolean statusVisible = St.ORDER_TO_ACCEPT.equals(order.getStatus())
                || St.ORDER_RENTING.equals(order.getStatus());
        boolean visible = account.getVisible() != null && account.getVisible() == 1 && statusVisible;
        if (!visible) {
            String tip = buyerSide && !UserContext.get().isAdmin()
                    ? "交易已结束，账号信息对买家隐藏"
                    : "当前状态不可查看";
            return new OrderDtos.AccountInfo(null, null, account.getNote(), false, tip);
        }
        viewLog(orderId, userId, "VIEW");
        return new OrderDtos.AccountInfo(
                cryptoUtil.decrypt(account.getAccountUser()),
                cryptoUtil.decrypt(account.getAccountPwd()),
                account.getNote(), true, "请尽快登录验号，验收期内可发起售后");
    }

    private void viewLog(Long orderId, Long viewerId, String action) {
        AccountViewLog log = new AccountViewLog();
        log.setOrderId(orderId);
        log.setViewerId(viewerId);
        log.setAction(action);
        log.setIp(UserContext.clientIp());
        log.setCreatedAt(System.currentTimeMillis());
        viewLogMapper.insert(log);
    }

    /* ==================== 验收 / 租期结束 ==================== */

    @Transactional
    public void confirmAccept(Long buyerId, Long orderId) {
        Order order = requireOrder(orderId);
        if (!order.getBuyerId().equals(buyerId)) {
            throw new BizException(403, "只能操作自己的订单");
        }
        if (!St.ORDER_TO_ACCEPT.equals(order.getStatus())) {
            throw new BizException("订单当前状态不能确认收货");
        }
        settle(order, "买家确认收货");
    }

    @Transactional
    public void finishRent(Long buyerId, Long orderId) {
        Order order = requireOrder(orderId);
        if (!order.getBuyerId().equals(buyerId)) {
            throw new BizException(403, "只能操作自己的订单");
        }
        if (!St.ORDER_RENTING.equals(order.getStatus())) {
            throw new BizException("订单当前不在租赁中");
        }
        settle(order, "租期结束");
    }

    /**
     * 结算：卖家应得先进「在途」，7 天售后期满才转「可提现」。
     * 押金不计入抽成基数，租期结束后原路退回买家。
     */
    private void settle(Order order, String reason) {
        settleInternal(order, reason, -1, -1);
    }

    /**
     * 纠纷裁决专用收尾。
     * 订单若还没结算（待验收 / 租赁中），裁决后必须补上结算动作，
     * 否则商品会永久卡在「交易中」、卖家成交数不增加、租号押金不退。
     *
     * @param income      卖家最终应得（由裁决结果算出）
     * @param buyerRefund 退给买家的金额；传 -1 表示按默认规则（租号退押金）
     */
    @Transactional
    public void settleByDispute(Order order, String reason, double income, double buyerRefund) {
        settleInternal(order, reason, income, buyerRefund);
    }

    private void settleInternal(Order order, String reason, double incomeOverride, double buyerRefund) {
        long now = System.currentTimeMillis();
        double base = St.MODE_SALE.equals(order.getMode()) ? order.getTotalAmount() : order.getRentAmount();
        double fee = MoneyUtil.fee(base, order.getFeeRate());
        double income = incomeOverride >= 0 ? MoneyUtil.round(incomeOverride) : MoneyUtil.subtract(base, fee);

        order.setStatus(St.ORDER_COMPLETED);
        order.setSettledAt(now);
        order.setAfterSaleUntil(now + configService.days(SysConfigService.AFTER_SALE_DAYS));
        order.setFeeAmount(fee);
        order.setSellerIncome(income);
        order.setUpdatedAt(now);

        if (buyerRefund >= 0) {
            order.setRefundAmount(MoneyUtil.round(buyerRefund));
            if (MoneyUtil.gtZero(buyerRefund)) {
                order.setRefundReason(reason + "，退款 ¥" + MoneyUtil.round(buyerRefund));
                order.setRefundAt(now);
            }
        } else if (St.MODE_RENT.equals(order.getMode()) && MoneyUtil.gtZero(order.getDepositAmount())) {
            order.setRefundAmount(order.getDepositAmount());
            order.setRefundReason("租期结束，押金原路退回买家");
            order.setRefundAt(now);
        }
        orderMapper.updateById(order);

        // 账号信息对买家隐藏
        OrderAccount account = orderAccountMapper.selectOne(new LambdaQueryWrapper<OrderAccount>()
                .eq(OrderAccount::getOrderId, order.getId()));
        if (account != null) {
            account.setVisible(0);
            orderAccountMapper.updateById(account);
        }

        // 商品状态：出售 → 已售出；出租 → 回到在售
        Product product = productMapper.selectById(order.getProductId());
        if (product != null) {
            product.setStatus(St.MODE_SALE.equals(order.getMode()) ? St.PROD_SOLD : St.PROD_ON_SALE);
            product.setTradeCount((product.getTradeCount() == null ? 0 : product.getTradeCount()) + 1);
            product.setUpdatedAt(now);
            if (St.MODE_RENT.equals(order.getMode())) {
                product.setPublishedAt(now);
            }
            productMapper.updateById(product);
        }

        walletService.settleToTransiting(order.getSellerId(), order.getOrderNo(), income,
                reason + "，订单结算（服务费 ¥" + MoneyUtil.round(fee) + " 已扣除）");

        User seller = userMapper.selectById(order.getSellerId());
        if (seller != null) {
            User update = new User();
            update.setId(seller.getId());
            update.setDealCount((seller.getDealCount() == null ? 0 : seller.getDealCount()) + 1);
            userMapper.updateById(update);
        }

        addTimeline(order.getId(), reason + "，订单完成", true);
        addTimeline(order.getId(), "卖家应得 ¥" + MoneyUtil.round(income)
                + " 已进入在途，售后期满后转为可提现", true);
        if (MoneyUtil.gtZero(order.getDepositAmount()) && St.MODE_RENT.equals(order.getMode())) {
            addTimeline(order.getId(), "押金 ¥" + MoneyUtil.round(order.getDepositAmount()) + " 已原路退回买家", true);
        }
        notifyService.push(order.getSellerId(), "订单已结算",
                "《" + order.getTitleSnapshot() + "》买家已验收，应得 ¥" + MoneyUtil.round(income)
                        + " 进入在途，售后期满可提现。", "/seller/wallet");
        notifyService.push(order.getBuyerId(), "订单已完成",
                "订单 " + order.getOrderNo() + " 已完成，7 天内可发起售后申诉，别忘了评价卖家。",
                "/orders/" + order.getId());
    }

    /* ==================== 取消 ==================== */

    @Transactional
    public void cancel(Long buyerId, Long orderId, String reason) {
        Order order = requireOrder(orderId);
        if (!order.getBuyerId().equals(buyerId)) {
            throw new BizException(403, "只能操作自己的订单");
        }
        if (!St.ORDER_TO_PAY.equals(order.getStatus()) && !St.ORDER_TO_DELIVER.equals(order.getStatus())) {
            throw new BizException("当前状态不能取消订单");
        }
        long now = System.currentTimeMillis();
        boolean paid = St.ORDER_TO_DELIVER.equals(order.getStatus());
        order.setStatus(St.ORDER_CANCELLED);
        order.setCancelReason(reason == null ? "买家主动取消" : reason);
        order.setUpdatedAt(now);
        if (paid) {
            order.setRefundAmount(order.getTotalAmount());
            order.setRefundReason("订单取消，全额原路退款");
            order.setRefundAt(now);
        }
        orderMapper.updateById(order);

        Product product = productMapper.selectById(order.getProductId());
        if (product != null && St.PROD_TRADING.equals(product.getStatus())) {
            product.setStatus(St.PROD_ON_SALE);
            product.setPublishedAt(now);
            product.setUpdatedAt(now);
            productMapper.updateById(product);
        }
        addTimeline(orderId, "买家取消订单" + (paid ? "，已支付金额全额原路退回" : ""), true);
        notifyService.push(order.getSellerId(), "订单已取消",
                "订单 " + order.getOrderNo() + " 已被买家取消。", "/seller/orders");
    }

    /* ==================== 查询 ==================== */

    public List<OrderDtos.OrderVO> buyerOrders(Long buyerId, String status) {
        return query(buyerId, true, status);
    }

    public List<OrderDtos.OrderVO> sellerOrders(Long sellerId, String status) {
        return query(sellerId, false, status);
    }

    private List<OrderDtos.OrderVO> query(Long userId, boolean asBuyer, String status) {
        LambdaQueryWrapper<Order> wrapper = new LambdaQueryWrapper<Order>()
                .orderByDesc(Order::getCreatedAt)
                .last("limit 100");
        if (asBuyer) {
            wrapper.eq(Order::getBuyerId, userId);
        } else {
            wrapper.eq(Order::getSellerId, userId);
        }
        if (status != null && !status.isBlank() && !"ALL".equals(status)) {
            wrapper.eq(Order::getStatus, status);
        }
        return toVOs(orderMapper.selectList(wrapper));
    }

    public OrderDtos.OrderDetail detail(Long orderId, Long userId) {
        Order order = requireOrder(orderId);
        if (!order.getBuyerId().equals(userId) && !order.getSellerId().equals(userId)
                && (UserContext.get() == null || !UserContext.get().isAdmin())) {
            throw new BizException(403, "无权查看该订单");
        }
        OrderDtos.OrderVO vo = toVO(order);
        List<OrderTimeline> timelines = timelineMapper.selectList(new LambdaQueryWrapper<OrderTimeline>()
                .eq(OrderTimeline::getOrderId, orderId)
                .orderByAsc(OrderTimeline::getId));
        List<OrderDtos.TimelineItem> items = timelines.stream()
                .map(t -> new OrderDtos.TimelineItem(t.getText(), t.getHappened() == 1, t.getCreatedAt()))
                .toList();

        Dispute dispute = disputeMapper.selectOne(new LambdaQueryWrapper<Dispute>()
                .eq(Dispute::getOrderId, orderId)
                .orderByDesc(Dispute::getId)
                .last("limit 1"));
        DisputeDtos.DisputeVO disputeVO = dispute == null ? null : toDisputeVO(dispute);

        OrderDtos.AccountInfo account = null;
        boolean canSee = order.getBuyerId().equals(userId);
        if (canSee) {
            account = account(orderId, userId);
        }
        return new OrderDtos.OrderDetail(vo, account, items, disputeVO);
    }

    public Order requireOrder(Long orderId) {
        Order order = orderMapper.selectById(orderId);
        if (order == null) {
            throw new BizException(404, "订单不存在");
        }
        return order;
    }

    /* ==================== 定时任务：超时自动处理 ==================== */

    @Scheduled(fixedDelay = 30_000, initialDelay = 20_000)
    @Transactional
    public void scanTimeouts() {
        long now = System.currentTimeMillis();

        // 1. 交付超时 → 自动取消并全额退款
        List<Order> deliverTimeout = orderMapper.selectList(new LambdaQueryWrapper<Order>()
                .eq(Order::getStatus, St.ORDER_TO_DELIVER)
                .lt(Order::getDeliverDeadline, now)
                .last("limit 50"));
        for (Order order : deliverTimeout) {
            order.setStatus(St.ORDER_CANCELLED);
            order.setCancelReason("卖家超时未交付，系统自动取消");
            order.setRefundAmount(order.getTotalAmount());
            order.setRefundReason("交付超时，全额原路退款");
            order.setRefundAt(now);
            order.setUpdatedAt(now);
            orderMapper.updateById(order);
            restoreProduct(order);
            addTimeline(order.getId(), "卖家超时未交付，系统自动取消并全额退款", true);
            notifyService.push(order.getBuyerId(), "订单已自动取消",
                    "卖家超时未交付，订单 " + order.getOrderNo() + " 已取消，款项原路退回。", "/orders");
            notifyService.push(order.getSellerId(), "订单因超时被取消",
                    "订单 " + order.getOrderNo() + " 因超期未交付被系统取消。", "/seller/orders");
        }

        // 2. 验收超时 → 自动确认收货并结算
        List<Order> acceptTimeout = orderMapper.selectList(new LambdaQueryWrapper<Order>()
                .eq(Order::getStatus, St.ORDER_TO_ACCEPT)
                .lt(Order::getAcceptDeadline, now)
                .last("limit 50"));
        for (Order order : acceptTimeout) {
            settle(order, "验收期届满，系统自动确认收货");
        }

        // 3. 租期结束 → 自动结束订单
        List<Order> rentTimeout = orderMapper.selectList(new LambdaQueryWrapper<Order>()
                .eq(Order::getStatus, St.ORDER_RENTING)
                .lt(Order::getRentEndAt, now)
                .last("limit 50"));
        for (Order order : rentTimeout) {
            settle(order, "租期结束，系统自动完成订单");
        }

        // 4. 售后期满 → 在途转可提现
        List<Order> afterSaleDone = orderMapper.selectList(new LambdaQueryWrapper<Order>()
                .eq(Order::getStatus, St.ORDER_COMPLETED)
                .lt(Order::getAfterSaleUntil, now)
                .last("limit 100"));
        for (Order order : afterSaleDone) {
            long released = ledgerMapper.selectCount(new LambdaQueryWrapper<WalletLedger>()
                    .eq(WalletLedger::getOrderNo, order.getOrderNo())
                    .eq(WalletLedger::getType, "RELEASE_TO_AVAILABLE"));
            if (released == 0) {
                walletService.releaseToAvailable(order.getSellerId(), order.getOrderNo(), order.getSellerIncome());
                addTimeline(order.getId(), "售后期满，卖家金额转入可提现", true);
                notifyService.push(order.getSellerId(), "资金可提现了",
                        "订单 " + order.getOrderNo() + " 售后期已满，¥"
                                + MoneyUtil.round(order.getSellerIncome()) + " 已转为可提现。", "/seller/wallet");
            }
        }

        // 5. 纠纷答辩超时 → 视为放弃答辩，进入待裁决
        List<Dispute> replyTimeout = disputeMapper.selectList(new LambdaQueryWrapper<Dispute>()
                .eq(Dispute::getState, St.DISPUTE_SELLER_REPLY)
                .lt(Dispute::getReplyDeadline, now)
                .last("limit 50"));
        for (Dispute dispute : replyTimeout) {
            dispute.setState(St.DISPUTE_JUDGING);
            disputeMapper.updateById(dispute);
            notifyService.pushAdmins("纠纷待裁决",
                    "工单 " + dispute.getDisputeNo() + " 卖家答辩超时，可进入裁决。", "/admin/disputes");
        }
    }

    private void restoreProduct(Order order) {
        Product product = productMapper.selectById(order.getProductId());
        if (product != null && St.PROD_TRADING.equals(product.getStatus())) {
            product.setStatus(St.PROD_ON_SALE);
            product.setPublishedAt(System.currentTimeMillis());
            product.setUpdatedAt(System.currentTimeMillis());
            productMapper.updateById(product);
        }
    }

    /* ==================== 转换 ==================== */

    public void addTimeline(Long orderId, String text, boolean happened) {
        OrderTimeline timeline = new OrderTimeline();
        timeline.setOrderId(orderId);
        timeline.setText(text);
        timeline.setHappened(happened ? 1 : 0);
        timeline.setCreatedAt(System.currentTimeMillis());
        timelineMapper.insert(timeline);
    }

    public List<OrderDtos.OrderVO> toVOs(List<Order> orders) {
        if (orders.isEmpty()) {
            return List.of();
        }
        Set<Long> userIds = new HashSet<>();
        orders.forEach(o -> {
            userIds.add(o.getBuyerId());
            userIds.add(o.getSellerId());
        });
        Map<Long, User> users = userMapper.selectBatchIds(userIds).stream()
                .collect(Collectors.toMap(User::getId, u -> u));
        Map<Long, String> images = imageMap(orders);
        Map<Long, Dispute> disputes = new HashMap<>();
        disputeMapper.selectList(new LambdaQueryWrapper<Dispute>()
                        .in(Dispute::getOrderId, orders.stream().map(Order::getId).toList()))
                .forEach(d -> disputes.put(d.getOrderId(), d));
        return orders.stream().map(o -> buildVO(o, users, images, disputes)).toList();
    }

    private Map<Long, String> imageMap(List<Order> orders) {
        Map<Long, String> map = new HashMap<>();
        List<Long> productIds = orders.stream().map(Order::getProductId).distinct().toList();
        if (productIds.isEmpty()) {
            return map;
        }
        imageMapper.selectList(new LambdaQueryWrapper<ProductImage>()
                        .in(ProductImage::getProductId, productIds)
                        .orderByAsc(ProductImage::getSort))
                .forEach(img -> map.putIfAbsent(img.getProductId(), img.getUrl()));
        return map;
    }

    public OrderDtos.OrderVO toVO(Order order) {
        Map<Long, User> users = new HashMap<>();
        User buyer = userMapper.selectById(order.getBuyerId());
        User seller = userMapper.selectById(order.getSellerId());
        if (buyer != null) {
            users.put(buyer.getId(), buyer);
        }
        if (seller != null) {
            users.put(seller.getId(), seller);
        }
        Map<Long, String> images = imageMap(List.of(order));
        Map<Long, Dispute> disputes = new HashMap<>();
        Dispute dispute = disputeMapper.selectOne(new LambdaQueryWrapper<Dispute>()
                .eq(Dispute::getOrderId, order.getId())
                .orderByDesc(Dispute::getId)
                .last("limit 1"));
        if (dispute != null) {
            disputes.put(order.getId(), dispute);
        }
        return buildVO(order, users, images, disputes);
    }

    private OrderDtos.OrderVO buildVO(Order o, Map<Long, User> users, Map<Long, String> images,
                                      Map<Long, Dispute> disputes) {
        User buyer = users.get(o.getBuyerId());
        User seller = users.get(o.getSellerId());
        Dispute dispute = disputes.get(o.getId());
        boolean canReview = St.ORDER_COMPLETED.equals(o.getStatus())
                && (o.getReviewed() == null || o.getReviewed() == 0)
                && (dispute == null || St.DISPUTE_DONE.equals(dispute.getState()));
        boolean canAfterSale = St.ORDER_TO_ACCEPT.equals(o.getStatus())
                || St.ORDER_RENTING.equals(o.getStatus())
                || (St.ORDER_COMPLETED.equals(o.getStatus())
                && o.getAfterSaleUntil() != null
                && System.currentTimeMillis() < o.getAfterSaleUntil());
        return new OrderDtos.OrderVO(
                o.getId(), o.getOrderNo(), o.getProductId(), images.get(o.getProductId()),
                o.getBuyerId(), buyer == null ? "买家" : buyer.getNickname(),
                o.getSellerId(), seller == null ? "卖家" : seller.getNickname(),
                o.getMode(), o.getTitleSnapshot(), o.getGameSnapshot(), o.getServerSnapshot(),
                o.getDays(), o.getRentAmount(), o.getDepositAmount(), o.getTotalAmount(),
                o.getFeeRate(), o.getFeeAmount(), o.getSellerIncome(), o.getStatus(),
                o.getPayAt(), o.getDeliverDeadline(), o.getDeliverAt(), o.getAcceptDeadline(),
                o.getRentEndAt(), o.getSettledAt(), o.getAfterSaleUntil(), o.getExtendUsed(),
                o.getReviewed() != null && o.getReviewed() == 1,
                o.getCancelReason(), o.getRefundAmount(), o.getRefundReason(), o.getRefundAt(),
                o.getCreatedAt(),
                dispute == null ? null : dispute.getDisputeNo(),
                dispute == null ? null : dispute.getState(),
                canReview, canAfterSale
        );
    }

    private DisputeDtos.DisputeVO toDisputeVO(Dispute d) {
        User buyer = userMapper.selectById(d.getBuyerId());
        User seller = userMapper.selectById(d.getSellerId());
        Order order = orderMapper.selectById(d.getOrderId());
        List<DisputeEvidence> evidences = evidenceMapper.selectList(new LambdaQueryWrapper<DisputeEvidence>()
                .eq(DisputeEvidence::getDisputeId, d.getId())
                .orderByAsc(DisputeEvidence::getId));
        List<DisputeDtos.EvidenceVO> evidenceVOs = evidences.stream().map(e -> {
            User uploader = userMapper.selectById(e.getUploaderId());
            return new DisputeDtos.EvidenceVO(e.getId(), e.getUploaderId(),
                    uploader == null ? "" : uploader.getNickname(), e.getType(), e.getUrl(),
                    e.getContent(), e.getCreatedAt());
        }).toList();
        return new DisputeDtos.DisputeVO(
                d.getId(), d.getDisputeNo(), d.getOrderId(), order == null ? null : order.getOrderNo(),
                d.getBuyerId(), buyer == null ? "买家" : buyer.getNickname(),
                d.getSellerId(), seller == null ? "卖家" : seller.getNickname(),
                d.getReason(), d.getDescription(), d.getState(), d.getReplyDeadline(),
                d.getSellerReply(), d.getReplyAt(), d.getVerdict(), d.getRefundAmount(),
                d.getAdminNote(), d.getCreatedAt(), d.getJudgedAt(), evidenceVOs,
                order == null ? null : toVO(order));
    }
}
