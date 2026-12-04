package com.vxchange.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class AuthDtos {

    public record RegisterReq(
            @NotBlank(message = "请填写账号")
            @Pattern(regexp = "^[a-zA-Z0-9_]{4,20}$", message = "账号需为 4-20 位字母、数字或下划线")
            String username,
            @NotBlank(message = "请填写密码")
            @Size(min = 6, max = 32, message = "密码长度需为 6-32 位")
            String password,
            @NotBlank(message = "请填写昵称")
            @Size(max = 20, message = "昵称最多 20 个字")
            String nickname,
            String phone
    ) {
    }

    public record LoginReq(
            @NotBlank(message = "请填写账号") String username,
            @NotBlank(message = "请填写密码") String password
    ) {
    }

    public record ProfileReq(String nickname, String avatar, String phone, String email, String bio) {
    }

    public record PasswordReq(String oldPassword, String newPassword) {
    }

    public record PayoutAccountReq(String accountType, String accountNo, String accountName) {
    }

    public record LoginResp(String token, UserVO user) {
    }

    public record UserVO(Long id, String username, String nickname, String avatar, String role,
                         String status, String riskLevel, Double rating, Integer dealCount,
                         String phone, String email, String bio, Long createdAt) {
    }
}
