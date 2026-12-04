package com.vxchange.controller;

import com.vxchange.common.ApiResponse;
import com.vxchange.common.UserContext;
import com.vxchange.dto.AuthDtos;
import com.vxchange.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    public ApiResponse<AuthDtos.LoginResp> register(@Valid @RequestBody AuthDtos.RegisterReq req) {
        return ApiResponse.ok(authService.register(req));
    }

    @PostMapping("/login")
    public ApiResponse<AuthDtos.LoginResp> login(@Valid @RequestBody AuthDtos.LoginReq req) {
        return ApiResponse.ok(authService.login(req));
    }

    @GetMapping("/me")
    public ApiResponse<AuthDtos.UserVO> me() {
        return ApiResponse.ok(authService.me(UserContext.requireUserId()));
    }

    @PutMapping("/profile")
    public ApiResponse<AuthDtos.UserVO> updateProfile(@RequestBody AuthDtos.ProfileReq req) {
        return ApiResponse.ok(authService.updateProfile(UserContext.requireUserId(), req));
    }

    @PutMapping("/password")
    public ApiResponse<Void> changePassword(@RequestBody AuthDtos.PasswordReq req) {
        authService.changePassword(UserContext.requireUserId(), req);
        return ApiResponse.ok();
    }
}
