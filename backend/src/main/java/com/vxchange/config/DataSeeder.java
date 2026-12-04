package com.vxchange.config;

import com.vxchange.common.BizId;
import com.vxchange.common.MoneyUtil;
import com.vxchange.common.St;
import com.vxchange.entity.*;
import com.vxchange.mapper.*;
import com.vxchange.service.SysConfigService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.nio.file.Files;
import java.nio.file.Paths;

/**
 * 首次启动时写入演示数据。
 * 想重置：停掉后端，删除 backend/data/vxchange.db，再启动即可。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataSeeder implements ApplicationRunner {

    private final UserMapper userMapper;
    private final ProductMapper productMapper;
    private final OrderMapper orderMapper;
    private final WalletAccountMapper walletMapper;
    private final WalletLedgerMapper ledgerMapper;
    private final DisputeMapper disputeMapper;
    private final ReviewMapper reviewMapper;
    private final NoticeMapper noticeMapper;
    private final OrderTimelineMapper timelineMapper;
    private final PayoutAccountMapper payoutAccountMapper;
    private final SysConfigService configService;

    @Value("${vx.upload.dir}")
    private String uploadDir;

    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    @Override
    @Transactional
    public void run(ApplicationArguments args) throws Exception {
        Files.createDirectories(Paths.get(uploadDir));
        configService.initDefaults();

        if (userMapper.selectCount(null) > 0) {
            log.info("已存在数据，跳过种子数据写入");
            return;
        }
        long now = System.currentTimeMillis();
        long day = 86_400_000L;

        User admin = user("admin", "平台运营", St.ROLE_ADMIN, 5.0, 0, now - 200 * day);
        User buyer = user("buyer01", "半山雾", St.ROLE_USER, 5.0, 0, now - 120 * day);
        User seller1 = user("seller01", "夜航船", St.ROLE_USER, 4.9, 126, now - 300 * day);
        User seller2 = user("seller02", "落日邮差", St.ROLE_USER, 4.8, 64, now - 260 * day);

        payout(seller1.getId(), "ALIPAY", "nighthip@example.com", "夜航船");
        payout(seller2.getId(), "ALIPAY", "sunset@example.com", "落日邮差");

        Product p1 = product(seller1.getId(), "王者荣耀 荣耀王者 64星 全英雄 208皮肤 可换绑",
                "王者荣耀", "微信区 · 安卓", "BOTH", 1880.0, 25.0, "Lv.80", "荣耀王者 · 64星",
                118, 208, "手机可换绑 · 邮箱未绑 · 未实名", "无封禁记录",
                "一手自玩号，S38 赛季荣耀王者 64 星，全英雄 208 皮肤，含 6 个典藏。未实名、未绑邮箱，手机可换绑，交易后可协助改密。",
                St.PROD_TRADING, now - 8 * day);

        Product p2 = product(seller2.getId(), "原神 AR60 满愿力 5星角色32 专武14 全地图探索",
                "原神", "官服 · PC/移动", "SALE", 2600.0, null, "AR60", "满愿力 · 深渊36星",
                32, 41, "手机可换绑 · 已实名（可协助）", "无封禁记录",
                "开服号，5 星角色 32 个，专武 14 把，全地图 100% 探索。深渊稳定 36 星。",
                St.PROD_SOLD, now - 40 * day);

        Product p3 = product(seller1.getId(), "英雄联盟 电一艾欧尼亚 大师 全英雄 传说皮肤18",
                "英雄联盟", "电一 · 艾欧尼亚", "SALE", 980.0, null, "Lv.412", "大师 · 218LP",
                168, 142, "手机可换绑 · 未实名", "无封禁记录",
                "电一大师号，全英雄，传说皮肤 18 个，无封禁、无处罚记录，可改密换绑。",
                St.PROD_SOLD, now - 12 * day);

        product(seller1.getId(), "和平精英 无敌战神 全枪皮 可长租",
                "和平精英", "QQ区 · 安卓", "BOTH", 2300.0, 12.0, "Lv.72", "无敌战神",
                0, 156, "手机可换绑 · 未实名", "无封禁记录",
                "赛季无敌战神，全枪皮收集度高，支持按天出租，长期租可议价。",
                St.PROD_ON_SALE, now - 2 * day);

        product(seller2.getId(), "穿越火线 端游 王者之心 全英雄 稀有皮肤",
                "穿越火线", "华东一区", "SALE", 660.0, null, "Lv.55", "王者之心",
                0, 88, "手机可换绑 · 未实名", "无封禁记录",
                "端游老号，王者之心段位，英雄级武器 12 把，稀有皮肤齐全。",
                St.PROD_ON_SALE, now - 3 * day);

        product(seller1.getId(), "第五人格 六阶 全角色 稀有随身物品",
                "第五人格", "官服 · 安卓", "BOTH", 720.0, 8.0, "Lv.60", "六阶 · 殿堂",
                42, 96, "手机可换绑 · 未实名", "无封禁记录",
                "六阶殿堂号，全角色满级，稀有随身物品 20 件，支持短租体验。",
                St.PROD_ON_SALE, now - 1 * day);

        product(seller2.getId(), "永劫无间 天选之人 全英雄 限定外观",
                "永劫无间", "国服 · PC", "BOTH", 1180.0, 15.0, "Lv.88", "天选之人",
                18, 74, "手机可换绑 · 未实名", "无封禁记录",
                "天选之人段位，全英雄解锁，限定外观 26 套，可租可售。",
                St.PROD_ON_SALE, now - 5 * day);

        product(seller1.getId(), "王者荣耀 星耀III 90英雄 可短租体验号",
                "王者荣耀", "QQ区 · 安卓", "RENT", null, 6.0, "Lv.45", "星耀 III",
                90, 62, "手机可换绑 · 未实名", "无封禁记录",
                "租金便宜，适合短期体验，90 英雄 62 皮肤，租期内可正常游戏。",
                St.PROD_ON_SALE, now - 6 * 3_600_000L);

        // ---------- 订单 A：待卖家交付（演示交付流程） ----------
        Order orderA = new Order();
        orderA.setOrderNo(BizId.orderNo());
        orderA.setProductId(p1.getId());
        orderA.setBuyerId(buyer.getId());
        orderA.setSellerId(seller1.getId());
        orderA.setMode(St.MODE_SALE);
        orderA.setTitleSnapshot(p1.getTitle());
        orderA.setGameSnapshot(p1.getGame());
        orderA.setServerSnapshot(p1.getServer());
        orderA.setDays(0);
        orderA.setRentAmount(0.0);
        orderA.setDepositAmount(0.0);
        orderA.setTotalAmount(1880.0);
        orderA.setFeeRate(5.0);
        orderA.setFeeAmount(94.0);
        orderA.setSellerIncome(1786.0);
        orderA.setStatus(St.ORDER_TO_DELIVER);
        orderA.setPayAt(now - 2 * 3_600_000L);
        orderA.setDeliverDeadline(now + 22 * 3_600_000L);
        orderA.setExtendUsed(0);
        orderA.setReviewed(0);
        orderA.setRefundAmount(0.0);
        orderA.setCreatedAt(now - 2 * 3_600_000L);
        orderA.setUpdatedAt(now - 2 * 3_600_000L);
        orderMapper.insert(orderA);
        timeline(orderA.getId(), "买家已付款 ¥1880.00，资金由平台托管", true, now - 2 * 3_600_000L);
        timeline(orderA.getId(), "等待卖家交付账号", true, now - 2 * 3_600_000L);

        // ---------- 订单 B：已完成，售后期已满（演示可提现） ----------
        Order orderB = new Order();
        orderB.setOrderNo(BizId.orderNo());
        orderB.setProductId(p2.getId());
        orderB.setBuyerId(buyer.getId());
        orderB.setSellerId(seller2.getId());
        orderB.setMode(St.MODE_SALE);
        orderB.setTitleSnapshot(p2.getTitle());
        orderB.setGameSnapshot(p2.getGame());
        orderB.setServerSnapshot(p2.getServer());
        orderB.setDays(0);
        orderB.setRentAmount(0.0);
        orderB.setDepositAmount(0.0);
        orderB.setTotalAmount(2600.0);
        orderB.setFeeRate(5.0);
        orderB.setFeeAmount(130.0);
        orderB.setSellerIncome(2470.0);
        orderB.setStatus(St.ORDER_COMPLETED);
        orderB.setPayAt(now - 30 * day);
        orderB.setDeliverAt(now - 30 * day + 3_600_000L);
        orderB.setSettledAt(now - 29 * day);
        orderB.setAfterSaleUntil(now - 22 * day);
        orderB.setExtendUsed(0);
        orderB.setReviewed(1);
        orderB.setRefundAmount(0.0);
        orderB.setCreatedAt(now - 30 * day);
        orderB.setUpdatedAt(now - 22 * day);
        orderMapper.insert(orderB);

        // ---------- 订单 C：已完成但买家申诉中（演示纠纷裁决） ----------
        Order orderC = new Order();
        orderC.setOrderNo(BizId.orderNo());
        orderC.setProductId(p3.getId());
        orderC.setBuyerId(buyer.getId());
        orderC.setSellerId(seller1.getId());
        orderC.setMode(St.MODE_SALE);
        orderC.setTitleSnapshot(p3.getTitle());
        orderC.setGameSnapshot(p3.getGame());
        orderC.setServerSnapshot(p3.getServer());
        orderC.setDays(0);
        orderC.setRentAmount(0.0);
        orderC.setDepositAmount(0.0);
        orderC.setTotalAmount(980.0);
        orderC.setFeeRate(5.0);
        orderC.setFeeAmount(49.0);
        orderC.setSellerIncome(931.0);
        orderC.setStatus(St.ORDER_DISPUTE);
        orderC.setPayAt(now - 5 * day);
        orderC.setDeliverAt(now - 5 * day + 2 * 3_600_000L);
        orderC.setSettledAt(now - 4 * day);
        orderC.setAfterSaleUntil(now + 3 * day);
        orderC.setExtendUsed(0);
        orderC.setReviewed(0);
        orderC.setRefundAmount(0.0);
        orderC.setCreatedAt(now - 5 * day);
        orderC.setUpdatedAt(now - 2 * 3_600_000L);
        orderMapper.insert(orderC);
        timeline(orderC.getId(), "买家确认收货，订单完成", true, now - 4 * day);
        timeline(orderC.getId(), "买家发起售后申诉：账号被找回 / 无法登录", true, now - 2 * 3_600_000L);

        Dispute dispute = new Dispute();
        dispute.setDisputeNo(BizId.disputeNo());
        dispute.setOrderId(orderC.getId());
        dispute.setBuyerId(buyer.getId());
        dispute.setSellerId(seller1.getId());
        dispute.setReason("账号被找回 / 无法登录");
        dispute.setDescription("交付当天还能登录，第二天改密码后就登不上了，联系卖家未回复。附上登录失败截图。");
        dispute.setState(St.DISPUTE_SELLER_REPLY);
        dispute.setReplyDeadline(now + 46 * 3_600_000L);
        dispute.setRefundAmount(0.0);
        dispute.setCreatedAt(now - 2 * 3_600_000L);
        disputeMapper.insert(dispute);

        // ---------- 钱包（演示数据，流水与余额互相对得上） ----------
        wallet(seller1.getId(), 0.0, 1280.0, 931.0, 0.0, 12400.0, 0.0);
        ledger(seller1.getId(), "DD" + (now - 20 * day), "SETTLE_IN", St.DIR_IN, 1280.0,
                "历史订单结算（服务费已扣除）");
        ledger(seller1.getId(), "DD" + (now - 13 * day), "RELEASE_TO_AVAILABLE", St.DIR_IN, 1280.0,
                "售后期满，转入可提现");
        ledger(seller1.getId(), orderC.getOrderNo(), "SETTLE_IN", St.DIR_IN, 931.0,
                "买家确认收货，订单结算（服务费 ¥49.00 已扣除）");
        ledger(seller1.getId(), orderC.getOrderNo(), "DISPUTE_FREEZE", St.DIR_HOLD, 931.0,
                "买家发起申诉，订单资金冻结");
        ledger(seller1.getId(), "TX" + (now - 9 * day), "WITHDRAW_DONE", St.DIR_OUT, 6200.0, "提现已打款");
        ledger(seller1.getId(), "TX" + (now - 6 * day), "WITHDRAW_DONE", St.DIR_OUT, 6200.0, "提现已打款");

        wallet(seller2.getId(), 0.0, 2470.0, 0.0, 0.0, 0.0, 0.0);
        ledger(seller2.getId(), orderB.getOrderNo(), "SETTLE_IN", St.DIR_IN, 2470.0,
                "买家确认收货，订单结算（服务费 ¥130.00 已扣除）");
        ledger(seller2.getId(), orderB.getOrderNo(), "RELEASE_TO_AVAILABLE", St.DIR_IN, 2470.0,
                "售后期满，转入可提现");

        wallet(buyer.getId(), 0.0, 0.0, 0.0, 0.0, 0.0, 0.0);
        wallet(admin.getId(), 0.0, 0.0, 0.0, 0.0, 0.0, 0.0);

        // ---------- 评价 ----------
        Review review = new Review();
        review.setOrderId(orderB.getId());
        review.setProductId(p2.getId());
        review.setBuyerId(buyer.getId());
        review.setSellerId(seller2.getId());
        review.setStar(5);
        review.setContent("交付很快，账号和描述一致，配合改绑手机，整体体验不错。");
        review.setTags("描述相符,交付迅速,沟通顺畅");
        review.setAnonymous(0);
        review.setCreatedAt(now - 28 * day);
        reviewMapper.insert(review);

        // ---------- 公告 ----------
        notice("平台上线公告", "VXCHANGE 已上线：全程资金托管，验收 72 小时，结算后 7 天可提现，纠纷由平台仲裁。");
        notice("交易安全提示", "请勿在平台外私下交易，任何要求站外转账的行为都可能是诈骗。");

        log.info("演示数据写入完成：admin / buyer01 / seller01 / seller02，密码均为 123456");
    }

    private User user(String username, String nickname, String role, double rating,
                      int deals, long createdAt) {
        User user = new User();
        user.setUsername(username);
        user.setPassword(encoder.encode("123456"));
        user.setNickname(nickname);
        user.setRole(role);
        user.setStatus(St.USER_NORMAL);
        user.setRiskLevel("LOW");
        user.setRating(rating);
        user.setDealCount(deals);
        user.setCreatedAt(createdAt);
        user.setLastLoginAt(createdAt);
        userMapper.insert(user);
        return user;
    }

    private void payout(Long userId, String type, String no, String name) {
        PayoutAccount account = new PayoutAccount();
        account.setUserId(userId);
        account.setAccountType(type);
        account.setAccountNo(no);
        account.setAccountName(name);
        account.setIsDefault(1);
        account.setCreatedAt(System.currentTimeMillis());
        payoutAccountMapper.insert(account);
    }

    private Product product(Long sellerId, String title, String game, String server, String type,
                            Double price, Double rentDay, String level, String rankName,
                            int heroes, int skins, String bind, String ban, String desc,
                            String status, long createdAt) {
        Product product = new Product();
        product.setProductNo(BizId.productNo());
        product.setSellerId(sellerId);
        product.setTitle(title);
        product.setGame(game);
        product.setServer(server);
        product.setType(type);
        product.setPrice(price);
        product.setRentDay(rentDay);
        product.setDepositRate(0.5);
        product.setLevel(level);
        product.setRankName(rankName);
        product.setHeroes(heroes);
        product.setSkins(skins);
        product.setBindInfo(bind);
        product.setBanInfo(ban);
        product.setDescription(desc);
        product.setStatus(status);
        product.setViewCount((int) (Math.random() * 400) + 80);
        product.setTradeCount(0);
        product.setCreatedAt(createdAt);
        product.setUpdatedAt(createdAt);
        product.setPublishedAt(St.PROD_ON_SALE.equals(status) || St.PROD_TRADING.equals(status)
                || St.PROD_SOLD.equals(status) ? createdAt : null);
        productMapper.insert(product);
        return product;
    }

    private void wallet(Long userId, double transiting, double available, double frozen,
                        double withdrawing, double withdrawn, double debt) {
        WalletAccount wallet = new WalletAccount();
        wallet.setUserId(userId);
        wallet.setTransiting(transiting);
        wallet.setAvailable(available);
        wallet.setFrozen(frozen);
        wallet.setWithdrawing(withdrawing);
        wallet.setWithdrawn(withdrawn);
        wallet.setDebt(debt);
        wallet.setUpdatedAt(System.currentTimeMillis());
        walletMapper.insert(wallet);
    }

    private void ledger(Long userId, String orderNo, String type, String dir, double amount, String note) {
        WalletLedger log = new WalletLedger();
        log.setUserId(userId);
        log.setOrderNo(orderNo);
        log.setType(type);
        log.setDirection(dir);
        log.setAmount(MoneyUtil.round(amount));
        log.setNote(note);
        log.setCreatedAt(System.currentTimeMillis());
        ledgerMapper.insert(log);
    }

    private void timeline(Long orderId, String text, boolean happened, long ts) {
        OrderTimeline t = new OrderTimeline();
        t.setOrderId(orderId);
        t.setText(text);
        t.setHappened(happened ? 1 : 0);
        t.setCreatedAt(ts);
        timelineMapper.insert(t);
    }

    private void notice(String title, String content) {
        Notice notice = new Notice();
        notice.setTitle(title);
        notice.setContent(content);
        notice.setActive(1);
        notice.setCreatedAt(System.currentTimeMillis());
        noticeMapper.insert(notice);
    }
}
