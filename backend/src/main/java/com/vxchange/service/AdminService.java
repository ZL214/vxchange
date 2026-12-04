package com.vxchange.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.vxchange.common.BizException;
import com.vxchange.common.MoneyUtil;
import com.vxchange.common.St;
import com.vxchange.dto.AuthDtos;
import com.vxchange.dto.ProductDtos;
import com.vxchange.entity.*;
import com.vxchange.mapper.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AdminService {

    private final UserMapper userMapper;
    private final OrderMapper orderMapper;
    private final ProductMapper productMapper;
    private final DisputeMapper disputeMapper;
    private final WithdrawalMapper withdrawalMapper;
    private final NoticeMapper noticeMapper;
    private final AdminLogMapper adminLogMapper;
    private final WalletAccountMapper walletMapper;
    private final ReviewMapper reviewMapper;
    private final SysConfigService configService;
    private final ProductService productService;
    private final OrderService orderService;
    private final DisputeService disputeService;
    private final NotifyService notifyService;
    private final WithdrawService withdrawService;

    private static final List<String> DEAL_STATUS = List.of(
            St.ORDER_TO_DELIVER, St.ORDER_TO_ACCEPT, St.ORDER_RENTING,
            St.ORDER_COMPLETED, St.ORDER_DISPUTE, St.ORDER_REFUNDED);

    /* ==================== 数据看板 ==================== */

    public ProductDtos.StatsVO dashboard() {
        long now = System.currentTimeMillis();
        LocalDate today = LocalDate.now();
        long todayStart = today.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli();

        List<Order> orders = orderMapper.selectList(null);
        List<Order> dealOrders = orders.stream()
                .filter(o -> o.getStatus() != null && DEAL_STATUS.contains(o.getStatus()))
                .toList();

        double gmv = dealOrders.stream().mapToDouble(o -> nz(o.getTotalAmount())).sum();
        double fee = dealOrders.stream().mapToDouble(o -> nz(o.getFeeAmount())).sum();
        long pendingProducts = productMapper.selectCount(new LambdaQueryWrapper<Product>()
                .eq(Product::getStatus, St.PROD_PENDING));
        long onSale = productMapper.selectCount(new LambdaQueryWrapper<Product>()
                .eq(Product::getStatus, St.PROD_ON_SALE));

        double pendingWithdraw = withdrawalMapper.selectList(new LambdaQueryWrapper<Withdrawal>()
                        .eq(Withdrawal::getStatus, St.WD_PENDING))
                .stream().mapToDouble(w -> nz(w.getAmount())).sum();

        long todayOrders = dealOrders.stream()
                .filter(o -> o.getPayAt() != null && o.getPayAt() >= todayStart).count();
        double todayGmv = dealOrders.stream()
                .filter(o -> o.getPayAt() != null && o.getPayAt() >= todayStart)
                .mapToDouble(o -> nz(o.getTotalAmount())).sum();

        long disputes = orders.stream().filter(o -> St.ORDER_DISPUTE.equals(o.getStatus())).count();
        double disputeRate = dealOrders.isEmpty() ? 0
                : Math.round(disputes * 1000.0 / dealOrders.size()) / 10.0;

        long weekAgo = now - 7 * 86_400_000L;
        Set<Long> activeUsers = orders.stream()
                .filter(o -> o.getPayAt() != null && o.getPayAt() >= weekAgo)
                .flatMap(o -> java.util.stream.Stream.of(o.getBuyerId(), o.getSellerId()))
                .collect(Collectors.toSet());

        double pooled = orders.stream()
                .filter(o -> St.ORDER_TO_DELIVER.equals(o.getStatus())
                        || St.ORDER_TO_ACCEPT.equals(o.getStatus())
                        || St.ORDER_RENTING.equals(o.getStatus()))
                .mapToDouble(o -> nz(o.getTotalAmount())).sum();

        List<ProductDtos.DailyPoint> daily = new ArrayList<>();
        for (int i = 6; i >= 0; i--) {
            LocalDate day = today.minusDays(i);
            long start = day.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli();
            long end = start + 86_400_000L;
            List<Order> dayOrders = dealOrders.stream()
                    .filter(o -> o.getPayAt() != null && o.getPayAt() >= start && o.getPayAt() < end)
                    .toList();
            daily.add(new ProductDtos.DailyPoint(day.getMonthValue() + "/" + day.getDayOfMonth(),
                    MoneyUtil.round(dayOrders.stream().mapToDouble(o -> nz(o.getTotalAmount())).sum()),
                    dayOrders.size()));
        }

        return new ProductDtos.StatsVO(onSale, orders.size(), MoneyUtil.round(gmv), MoneyUtil.round(fee),
                disputeRate, pendingProducts, MoneyUtil.round(pendingWithdraw), todayOrders,
                MoneyUtil.round(todayGmv), activeUsers.size(), MoneyUtil.round(pooled), daily);
    }

    private double nz(Double value) {
        return value == null ? 0 : value;
    }

    /* ==================== 用户管理 ==================== */

    public List<Map<String, Object>> users(String keyword) {
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<User>()
                .ne(User::getRole, St.ROLE_ADMIN)
                .orderByDesc(User::getCreatedAt);
        if (keyword != null && !keyword.isBlank()) {
            wrapper.and(w -> w.like(User::getNickname, keyword).or().like(User::getUsername, keyword));
        }
        List<User> users = userMapper.selectList(wrapper);
        List<Map<String, Object>> list = new ArrayList<>();
        for (User user : users) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("user", AuthService.toVO(user));
            item.put("productCount", productMapper.selectCount(new LambdaQueryWrapper<Product>()
                    .eq(Product::getSellerId, user.getId())));
            item.put("orderCount", orderMapper.selectCount(new LambdaQueryWrapper<Order>()
                    .eq(Order::getBuyerId, user.getId())));
            WalletAccount wallet = walletMapper.selectOne(new LambdaQueryWrapper<WalletAccount>()
                    .eq(WalletAccount::getUserId, user.getId()));
            item.put("wallet", wallet);
            list.add(item);
        }
        return list;
    }

    @Transactional
    public void setUserStatus(Long adminId, Long userId, String status, String reason) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BizException(404, "用户不存在");
        }
        if (St.ROLE_ADMIN.equals(user.getRole())) {
            throw new BizException("不能对管理员执行该操作");
        }
        User update = new User();
        update.setId(userId);
        update.setStatus(status);
        if (St.USER_BANNED.equals(status)) {
            update.setRiskLevel("HIGH");
        }
        userMapper.updateById(update);

        if (St.USER_BANNED.equals(status)) {
            // 封禁时联动下架其在售商品
            List<Product> products = productMapper.selectList(new LambdaQueryWrapper<Product>()
                    .eq(Product::getSellerId, userId)
                    .in(Product::getStatus, St.PROD_ON_SALE, St.PROD_PENDING, St.PROD_PAUSED));
            products.forEach(p -> {
                p.setStatus(St.PROD_OFF_SHELF);
                p.setUpdatedAt(System.currentTimeMillis());
                productMapper.updateById(p);
            });
        }

        adminLog(adminId, "SET_USER_STATUS", "USER", String.valueOf(userId),
                "将用户 " + user.getNickname() + " 状态改为 " + status + (reason == null ? "" : "，原因：" + reason));
        notifyService.push(userId, St.USER_BANNED.equals(status) ? "账号已被封禁" : "账号状态变更",
                reason == null ? "你的账号状态已被平台调整。" : reason, "/");
    }

    /* ==================== 配置 / 公告 ==================== */

    public Map<String, String> configs() {
        return configService.all();
    }

    public void updateConfigs(Long adminId, Map<String, String> values) {
        configService.update(values, "管理员修改");
        adminLog(adminId, "UPDATE_CONFIG", "CONFIG", null, String.valueOf(values));
    }

    public List<Notice> notices() {
        return noticeMapper.selectList(new LambdaQueryWrapper<Notice>()
                .orderByDesc(Notice::getCreatedAt)
                .last("limit 50"));
    }

    public void addNotice(Long adminId, String title, String content) {
        Notice notice = new Notice();
        notice.setTitle(title);
        notice.setContent(content);
        notice.setActive(1);
        notice.setCreatedAt(System.currentTimeMillis());
        noticeMapper.insert(notice);
        adminLog(adminId, "ADD_NOTICE", "NOTICE", String.valueOf(notice.getId()), title);
    }

    public void removeNotice(Long adminId, Long id) {
        noticeMapper.deleteById(id);
        adminLog(adminId, "DELETE_NOTICE", "NOTICE", String.valueOf(id), null);
    }

    /* ==================== 订单 / 纠纷 / 提现 ==================== */

    public List<OrderDtosOrders> orders(String status) {
        LambdaQueryWrapper<Order> wrapper = new LambdaQueryWrapper<Order>()
                .orderByDesc(Order::getCreatedAt)
                .last("limit 200");
        if (status != null && !status.isBlank() && !"ALL".equals(status)) {
            wrapper.eq(Order::getStatus, status);
        }
        return orderMapper.selectList(wrapper).stream()
                .map(o -> new OrderDtosOrders(orderService.toVO(o), disputeMapper.selectCount(
                        new LambdaQueryWrapper<Dispute>().eq(Dispute::getOrderId, o.getId()))))
                .toList();
    }

    public record OrderDtosOrders(com.vxchange.dto.OrderDtos.OrderVO order, long disputeCount) {
    }

    public List<AdminLog> logs() {
        return adminLogMapper.selectList(new LambdaQueryWrapper<AdminLog>()
                .orderByDesc(AdminLog::getCreatedAt)
                .last("limit 100"));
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

    /* 便捷转发，避免 Controller 依赖过多 */
    public ProductService productService() {
        return productService;
    }

    public WithdrawService withdrawService() {
        return withdrawService;
    }

    public DisputeService disputeService() {
        return disputeService;
    }

    public List<Review> reviews() {
        return reviewMapper.selectList(new LambdaQueryWrapper<Review>()
                .orderByDesc(Review::getCreatedAt)
                .last("limit 100"));
    }
}
