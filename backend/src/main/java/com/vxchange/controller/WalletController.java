package com.vxchange.controller;

import com.vxchange.common.ApiResponse;
import com.vxchange.common.UserContext;
import com.vxchange.dto.AuthDtos;
import com.vxchange.entity.PayoutAccount;
import com.vxchange.entity.WalletAccount;
import com.vxchange.entity.WalletLedger;
import com.vxchange.entity.Withdrawal;
import com.vxchange.service.WalletService;
import com.vxchange.service.WithdrawService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/wallet")
@RequiredArgsConstructor
public class WalletController {

    private final WalletService walletService;
    private final WithdrawService withdrawService;

    @GetMapping
    public ApiResponse<Map<String, Object>> info() {
        Long userId = UserContext.requireUserId();
        WalletAccount wallet = walletService.getOrCreate(userId);
        List<WalletLedger> ledgers = walletService.ledgers(userId);
        List<Withdrawal> withdrawals = withdrawService.myWithdrawals(userId);
        List<PayoutAccount> accounts = withdrawService.accounts(userId);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("wallet", wallet);
        data.put("ledgers", ledgers);
        data.put("withdrawals", withdrawals);
        data.put("accounts", accounts);
        data.put("canWithdraw", wallet.getAvailable());
        return ApiResponse.ok(data);
    }

    @PostMapping("/withdrawals")
    public ApiResponse<Void> withdraw(@RequestBody Map<String, Double> body) {
        withdrawService.apply(UserContext.requireUserId(), body.get("amount"));
        return ApiResponse.ok();
    }

    @PostMapping("/accounts")
    public ApiResponse<Void> addAccount(@RequestBody AuthDtos.PayoutAccountReq req) {
        withdrawService.addAccount(UserContext.requireUserId(), req.accountType(),
                req.accountNo(), req.accountName());
        return ApiResponse.ok();
    }

    @PutMapping("/accounts/{id}/default")
    public ApiResponse<Void> setDefault(@PathVariable Long id) {
        withdrawService.setDefault(UserContext.requireUserId(), id);
        return ApiResponse.ok();
    }

    @DeleteMapping("/accounts/{id}")
    public ApiResponse<Void> removeAccount(@PathVariable Long id) {
        withdrawService.removeAccount(UserContext.requireUserId(), id);
        return ApiResponse.ok();
    }
}
