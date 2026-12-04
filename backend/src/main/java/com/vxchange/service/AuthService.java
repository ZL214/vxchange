package com.vxchange.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.vxchange.common.BizException;
import com.vxchange.common.JwtUtil;
import com.vxchange.dto.AuthDtos;
import com.vxchange.entity.User;
import com.vxchange.entity.WalletAccount;
import com.vxchange.mapper.UserMapper;
import com.vxchange.mapper.WalletAccountMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserMapper userMapper;
    private final WalletAccountMapper walletAccountMapper;
    private final JwtUtil jwtUtil;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    @Transactional
    public AuthDtos.LoginResp register(AuthDtos.RegisterReq req) {
        Long exists = userMapper.selectCount(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, req.username()));
        if (exists != null && exists > 0) {
            throw new BizException("该账号已被注册，换一个试试");
        }
        long now = System.currentTimeMillis();
        User user = new User();
        user.setUsername(req.username());
        user.setPassword(encoder.encode(req.password()));
        user.setNickname(req.nickname());
        user.setPhone(req.phone());
        user.setRole("USER");
        user.setStatus("NORMAL");
        user.setRiskLevel("LOW");
        user.setRating(5.0);
        user.setDealCount(0);
        user.setCreatedAt(now);
        user.setLastLoginAt(now);
        userMapper.insert(user);

        WalletAccount wallet = new WalletAccount();
        wallet.setUserId(user.getId());
        wallet.setTransiting(0.0);
        wallet.setAvailable(0.0);
        wallet.setFrozen(0.0);
        wallet.setWithdrawing(0.0);
        wallet.setWithdrawn(0.0);
        wallet.setDebt(0.0);
        wallet.setUpdatedAt(now);
        walletAccountMapper.insert(wallet);

        String token = jwtUtil.generate(user.getId(), user.getUsername(), user.getNickname(), user.getRole());
        return new AuthDtos.LoginResp(token, toVO(user));
    }

    public AuthDtos.LoginResp login(AuthDtos.LoginReq req) {
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, req.username()));
        if (user == null || !encoder.matches(req.password(), user.getPassword())) {
            throw new BizException("账号或密码不对");
        }
        if ("BANNED".equals(user.getStatus())) {
            throw new BizException("该账号已被封禁，请联系平台客服");
        }
        long now = System.currentTimeMillis();
        User update = new User();
        update.setId(user.getId());
        update.setLastLoginAt(now);
        userMapper.updateById(update);
        user.setLastLoginAt(now);
        String token = jwtUtil.generate(user.getId(), user.getUsername(), user.getNickname(), user.getRole());
        return new AuthDtos.LoginResp(token, toVO(user));
    }

    public User getById(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BizException(404, "用户不存在");
        }
        return user;
    }

    public AuthDtos.UserVO me(Long userId) {
        return toVO(getById(userId));
    }

    public AuthDtos.UserVO updateProfile(Long userId, AuthDtos.ProfileReq req) {
        User update = new User();
        update.setId(userId);
        update.setNickname(req.nickname());
        update.setAvatar(req.avatar());
        update.setPhone(req.phone());
        update.setEmail(req.email());
        update.setBio(req.bio());
        userMapper.updateById(update);
        return toVO(getById(userId));
    }

    public void changePassword(Long userId, AuthDtos.PasswordReq req) {
        User user = getById(userId);
        if (!encoder.matches(req.oldPassword(), user.getPassword())) {
            throw new BizException("原密码不正确");
        }
        if (req.newPassword() == null || req.newPassword().length() < 6) {
            throw new BizException("新密码至少 6 位");
        }
        User update = new User();
        update.setId(userId);
        update.setPassword(encoder.encode(req.newPassword()));
        userMapper.updateById(update);
    }

    public static AuthDtos.UserVO toVO(User user) {
        return new AuthDtos.UserVO(
                user.getId(), user.getUsername(), user.getNickname(), user.getAvatar(),
                user.getRole(), user.getStatus(), user.getRiskLevel(), user.getRating(),
                user.getDealCount(), user.getPhone(), user.getEmail(), user.getBio(), user.getCreatedAt()
        );
    }
}
