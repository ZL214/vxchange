package com.vxchange.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.vxchange.common.BizException;
import com.vxchange.common.MoneyUtil;
import com.vxchange.entity.WalletAccount;
import com.vxchange.entity.WalletLedger;
import com.vxchange.mapper.WalletAccountMapper;
import com.vxchange.mapper.WalletLedgerMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 资金记账中心（硬规则：余额只能在这里改，任何变动必须写一条流水）。
 *
 * 四层余额语义：
 *   transiting 在途  —— 已结算但仍在售后期内，不能提
 *   available  可提  —— 售后期满且无纠纷，可申请提现
 *   frozen     冻结  —— 关联纠纷订单的金额
 *   withdrawing 提现中 —— 已申请、等管理员打款
 *   withdrawn  已提  —— 历史累计
 *   debt       欠款  —— 退款时余额不足的差额，后续结算优先抵扣
 */
@Service
@RequiredArgsConstructor
public class WalletService {

    private final WalletAccountMapper walletMapper;
    private final WalletLedgerMapper ledgerMapper;

    public WalletAccount getOrCreate(Long userId) {
        WalletAccount wallet = walletMapper.selectOne(new LambdaQueryWrapper<WalletAccount>()
                .eq(WalletAccount::getUserId, userId));
        if (wallet == null) {
            wallet = new WalletAccount();
            wallet.setUserId(userId);
            wallet.setTransiting(0.0);
            wallet.setAvailable(0.0);
            wallet.setFrozen(0.0);
            wallet.setWithdrawing(0.0);
            wallet.setWithdrawn(0.0);
            wallet.setDebt(0.0);
            wallet.setUpdatedAt(System.currentTimeMillis());
            walletMapper.insert(wallet);
        }
        return wallet;
    }

    public List<WalletLedger> ledgers(Long userId) {
        return ledgerMapper.selectList(new LambdaQueryWrapper<WalletLedger>()
                .eq(WalletLedger::getUserId, userId)
                .orderByDesc(WalletLedger::getCreatedAt));
    }

    private void save(WalletAccount wallet) {
        wallet.setUpdatedAt(System.currentTimeMillis());
        walletMapper.updateById(wallet);
    }

    private void ledger(Long userId, String orderNo, String type, String direction, double amount, String note) {
        WalletLedger log = new WalletLedger();
        log.setUserId(userId);
        log.setOrderNo(orderNo);
        log.setType(type);
        log.setDirection(direction);
        log.setAmount(MoneyUtil.round(amount));
        log.setNote(note);
        log.setCreatedAt(System.currentTimeMillis());
        ledgerMapper.insert(log);
    }

    /**
     * 订单结算入账：先进「在途」，售后期满才转「可提」。
     * 若存在欠款，优先抵扣欠款。
     */
    @Transactional
    public double settleToTransiting(Long userId, String orderNo, double amount, String note) {
        WalletAccount wallet = getOrCreate(userId);
        double left = MoneyUtil.round(amount);
        if (MoneyUtil.gtZero(wallet.getDebt())) {
            double offset = MoneyUtil.min(wallet.getDebt(), left);
            wallet.setDebt(MoneyUtil.subtract(wallet.getDebt(), offset));
            left = MoneyUtil.subtract(left, offset);
            ledger(userId, orderNo, "DEBT_OFFSET", "OUT", offset,
                    "结算优先抵扣欠款 ¥" + MoneyUtil.round(offset) + "（" + note + "）");
        }
        if (MoneyUtil.gtZero(left)) {
            wallet.setTransiting(MoneyUtil.add(wallet.getTransiting(), left));
            ledger(userId, orderNo, "SETTLE_IN", "IN", left, note);
        }
        save(wallet);
        return left;
    }

    /** 售后期满：在途 → 可提现 */
    @Transactional
    public void releaseToAvailable(Long userId, String orderNo, double amount) {
        WalletAccount wallet = getOrCreate(userId);
        double real = MoneyUtil.min(wallet.getTransiting(), amount);
        if (!MoneyUtil.gtZero(real)) {
            return;
        }
        wallet.setTransiting(MoneyUtil.subtract(wallet.getTransiting(), real));
        wallet.setAvailable(MoneyUtil.add(wallet.getAvailable(), real));
        ledger(userId, orderNo, "RELEASE_TO_AVAILABLE", "IN", real, "售后期满，转入可提现");
        save(wallet);
    }

    /**
     * 发起纠纷时冻结订单金额。
     * 判断这笔钱现在在「在途」还是「可提」：看该订单是否已释放过。
     */
    @Transactional
    public void freezeForDispute(Long userId, String orderNo, double amount) {
        WalletAccount wallet = getOrCreate(userId);
        double real = MoneyUtil.round(amount);
        boolean released = ledgerMapper.selectCount(new LambdaQueryWrapper<WalletLedger>()
                .eq(WalletLedger::getUserId, userId)
                .eq(WalletLedger::getOrderNo, orderNo)
                .eq(WalletLedger::getType, "RELEASE_TO_AVAILABLE")) > 0;
        if (released) {
            wallet.setAvailable(MoneyUtil.max(0, MoneyUtil.subtract(wallet.getAvailable(), real)));
        } else {
            wallet.setTransiting(MoneyUtil.max(0, MoneyUtil.subtract(wallet.getTransiting(), real)));
        }
        wallet.setFrozen(MoneyUtil.add(wallet.getFrozen(), real));
        ledger(userId, orderNo, "DISPUTE_FREEZE", "HOLD", real, "买家发起申诉，订单资金冻结");
        save(wallet);
    }

    /**
     * 裁决后解除冻结。
     * remainToSeller 为卖家最终应得（会重新进入在途）；负值记为欠款。
     */
    @Transactional
    public void settleDispute(Long userId, String orderNo, double frozenAmount,
                              double remainToSeller, String verdictNote) {
        WalletAccount wallet = getOrCreate(userId);
        double frozen = MoneyUtil.min(wallet.getFrozen(), frozenAmount);
        wallet.setFrozen(MoneyUtil.subtract(wallet.getFrozen(), frozen));

        if (MoneyUtil.gtZero(remainToSeller)) {
            // 卖家应得部分重新进入售后期
            wallet.setTransiting(MoneyUtil.add(wallet.getTransiting(), remainToSeller));
            ledger(userId, orderNo, "DISPUTE_UNFREEZE", "IN", remainToSeller, verdictNote + "，解冻转入在途");
        } else if (remainToSeller < 0) {
            double debt = Math.abs(MoneyUtil.round(remainToSeller));
            wallet.setDebt(MoneyUtil.add(wallet.getDebt(), debt));
            ledger(userId, orderNo, "REFUND_OFFSET", "OUT", debt, verdictNote + "，余额不足转欠款");
        }
        ledger(userId, orderNo, "DISPUTE_FREEZE_RELEASE", "OUT", frozen, "纠纷结案，冻结解除");
        save(wallet);
    }

    /** 提现申请：可提 → 提现中 */
    @Transactional
    public void applyWithdraw(Long userId, String withdrawNo, double amount) {
        WalletAccount wallet = getOrCreate(userId);
        if (MoneyUtil.gtZero(wallet.getDebt())) {
            throw new BizException("你有 ¥" + MoneyUtil.round(wallet.getDebt()) + " 欠款未抵扣，暂不能提现");
        }
        if (MoneyUtil.lt(wallet.getAvailable(), amount)) {
            throw new BizException("可提现余额不足");
        }
        wallet.setAvailable(MoneyUtil.subtract(wallet.getAvailable(), amount));
        wallet.setWithdrawing(MoneyUtil.add(wallet.getWithdrawing(), amount));
        ledger(userId, withdrawNo, "WITHDRAW_APPLY", "OUT", amount, "提交提现申请，等待平台审核");
        save(wallet);
    }

    /** 提现通过：提现中 → 已提现 */
    @Transactional
    public void approveWithdraw(Long userId, String withdrawNo, double amount) {
        WalletAccount wallet = getOrCreate(userId);
        wallet.setWithdrawing(MoneyUtil.max(0, MoneyUtil.subtract(wallet.getWithdrawing(), amount)));
        wallet.setWithdrawn(MoneyUtil.add(wallet.getWithdrawn(), amount));
        ledger(userId, withdrawNo, "WITHDRAW_DONE", "OUT", amount, "提现已打款");
        save(wallet);
    }

    /** 提现驳回：提现中 → 可提 */
    @Transactional
    public void rejectWithdraw(Long userId, String withdrawNo, double amount) {
        WalletAccount wallet = getOrCreate(userId);
        wallet.setWithdrawing(MoneyUtil.max(0, MoneyUtil.subtract(wallet.getWithdrawing(), amount)));
        wallet.setAvailable(MoneyUtil.add(wallet.getAvailable(), amount));
        ledger(userId, withdrawNo, "WITHDRAW_REJECT", "IN", amount, "提现被驳回，金额退回可提现");
        save(wallet);
    }
}
