package com.vxchange.common;

/**
 * 当前登录用户（从 JWT 解析出来的最小信息）。
 */
public record LoginUser(Long id, String username, String nickname, String role) {

    public boolean isAdmin() {
        return "ADMIN".equals(role);
    }
}
