package com.vxchange.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.vxchange.common.*;
import com.vxchange.entity.PayoutAccount;
import com.vxchange.entity.WalletAccount;
import com.vxchange.entity.Withdrawal;
import com.vxchange.mapper.PayoutAccountMapper;
import com.vxchange.mapper.WithdrawalMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class WithdrawService {

    private final WithdrawalMapper withdrawalMapper;
    private final PayoutAccountMapper payoutAccountMapper;
    private final WalletService walletService;
    private final SysConfigService configService;
    private final NotifyService notifyService;
    private final DisputeService disputeService;

    private static final Map<String, String> TYPE_NAME = Map.of(
            "ALIPAY", "支付宝", "WECHAT", "微信", "BANK", "银行卡");

    /* ==================== 收款账户 ==================== */

    public List<PayoutAccount> accounts(Long userId) {
        return payoutAccountMapper.selectList(new LambdaQueryWrapper<PayoutAccount>()
                .eq(PayoutAccount::getUserId, userId)
                .orderByDesc(PayoutAccount::getIsDefault)
                .orderByDesc(PayoutAccount::getId));
    }

    @Transactional
    public void addAccount(Long userId, String type, String no, String name) {
        if (no == null || no.isBlank() || name == null || name.isBlank()) {
            throw new BizException("请填写完整的收款账户信息");
        }
        long now = System.currentTimeMillis();
        boolean first = accounts(userId).isEmpty();
        if (first) {
            PayoutAccount account = new PayoutAccount();
            account.setUserId(userId);
            account.setAccountType(type == null ? "ALIPAY" : type);
            account.setAccountNo(no.trim());
            account.setAccountName(name.trim());
            account.setIsDefault(1);
            account.setCreatedAt(now);
            payoutAccountMapper.insert(account);
        } else {
            PayoutAccount account = new PayoutAccount();
            account.setUserId(userId);
            account.setAccountType(type == null ? "ALIPAY" : type);
            account.setAccountNo(no.trim());
            account.setAccountName(name.trim());
            account.setIsDefault(0);
            account.setCreatedAt(now);
            payoutAccountMapper.insert(account);
        }
    }

    @Transactional
    public void setDefault(Long userId, Long accountId) {
        List<PayoutAccount> list = accounts(userId);
        for (PayoutAccount account : list) {
            account.setIsDefault(account.getId().equals(accountId) ? 1 : 0);
            payoutAccountMapper.updateById(account);
        }
    }

    @Transactional
    public void removeAccount(Long userId, Long accountId) {
        PayoutAccount account = payoutAccountMapper.selectById(accountId);
        if (account == null || !account.getUserId().equals(userId)) {
            throw new BizException(403, "无权删除该账户");
        }
        payoutAccountMapper.deleteById(accountId);
    }

    private String snapshot(Long userId) {
        List<PayoutAccount> list = accounts(userId);
        if (list.isEmpty()) {
            throw new BizException("请先在钱包里添加收款账户");
        }
        PayoutAccount account = list.get(0);
        String no = account.getAccountNo();
        String shown;
        if (no.contains("@")) {
            shown = no;
        } else {
            String tail = no.length() <= 4 ? no : no.substring(no.length() - 4);
            shown = "尾号 " + tail;
        }
        return TYPE_NAME.getOrDefault(account.getAccountType(), account.getAccountType())
                + " · " + shown + " · " + account.getAccountName();
    }

    /* ==================== 提现 ==================== */

    @Transactional
    public void apply(Long sellerId, Double amount) {
        if (amount == null || !MoneyUtil.gtZero(amount)) {
            throw new BizException("请输入提现金额");
        }
        double min = configService.getDouble(SysConfigService.WITHDRAW_MIN);
        if (amount < min) {
            throw new BizException("单笔提现不能少于 ¥" + MoneyUtil.round(min));
        }
        WalletAccount wallet = walletService.getOrCreate(sellerId);
        if (MoneyUtil.lt(wallet.getAvailable(), amount)) {
            throw new BizException("可提现余额不足");
        }
        String account = snapshot(sellerId);
        String no = BizId.withdrawNo();
        Withdrawal withdrawal = new Withdrawal();
        withdrawal.setWithdrawNo(no);
        withdrawal.setSellerId(sellerId);
        withdrawal.setAmount(MoneyUtil.round(amount));
        withdrawal.setStatus(St.WD_PENDING);
        withdrawal.setAccountSnapshot(account);
        withdrawal.setCreatedAt(System.currentTimeMillis());
        withdrawalMapper.insert(withdrawal);

        walletService.applyWithdraw(sellerId, no, amount);
        notifyService.pushAdmins("有新的提现申请", "提现单 " + no + " 金额 ¥"
                + MoneyUtil.round(amount) + "，等待审核。", "/admin/withdraw");
    }

    public List<Withdrawal> myWithdrawals(Long sellerId) {
        return withdrawalMapper.selectList(new LambdaQueryWrapper<Withdrawal>()
                .eq(Withdrawal::getSellerId, sellerId)
                .orderByDesc(Withdrawal::getCreatedAt));
    }

    public List<Withdrawal> adminList(String status) {
        LambdaQueryWrapper<Withdrawal> wrapper = new LambdaQueryWrapper<Withdrawal>()
                .orderByDesc(Withdrawal::getCreatedAt);
        if (status != null && !status.isBlank() && !"ALL".equals(status)) {
            wrapper.eq(Withdrawal::getStatus, status);
        }
        return withdrawalMapper.selectList(wrapper);
    }

    @Transactional
    public void approve(Long adminId, Long id) {
        Withdrawal withdrawal = requirePending(id);
        withdrawal.setStatus(St.WD_DONE);
        withdrawal.setHandledAt(System.currentTimeMillis());
        withdrawal.setOperatorId(adminId);
        withdrawalMapper.updateById(withdrawal);
        walletService.approveWithdraw(withdrawal.getSellerId(), withdrawal.getWithdrawNo(), withdrawal.getAmount());
        disputeService.adminLog(adminId, "WITHDRAW_APPROVE", "WITHDRAWAL", withdrawal.getWithdrawNo(),
                "通过提现 ¥" + MoneyUtil.round(withdrawal.getAmount()));
        notifyService.push(withdrawal.getSellerId(), "提现已到账",
                "提现单 " + withdrawal.getWithdrawNo() + " 已打款 ¥" + MoneyUtil.round(withdrawal.getAmount()) + "。",
                "/seller/wallet");
    }

    @Transactional
    public void reject(Long adminId, Long id, String note) {
        Withdrawal withdrawal = requirePending(id);
        withdrawal.setStatus(St.WD_REJECTED);
        withdrawal.setHandledAt(System.currentTimeMillis());
        withdrawal.setHandleNote(note);
        withdrawal.setOperatorId(adminId);
        withdrawalMapper.updateById(withdrawal);
        walletService.rejectWithdraw(withdrawal.getSellerId(), withdrawal.getWithdrawNo(), withdrawal.getAmount());
        disputeService.adminLog(adminId, "WITHDRAW_REJECT", "WITHDRAWAL", withdrawal.getWithdrawNo(),
                "驳回提现 ¥" + MoneyUtil.round(withdrawal.getAmount()) + "，原因：" + note);
        notifyService.push(withdrawal.getSellerId(), "提现被驳回",
                "提现单 " + withdrawal.getWithdrawNo() + " 被驳回：" + (note == null ? "信息不完整" : note)
                        + "，金额已退回可提现。", "/seller/wallet");
    }

    private Withdrawal requirePending(Long id) {
        Withdrawal withdrawal = withdrawalMapper.selectById(id);
        if (withdrawal == null) {
            throw new BizException(404, "提现记录不存在");
        }
        if (!St.WD_PENDING.equals(withdrawal.getStatus())) {
            throw new BizException("该提现申请已处理过");
        }
        return withdrawal;
    }
}
