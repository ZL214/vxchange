package com.vxchange.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.vxchange.common.St;
import com.vxchange.entity.Notification;
import com.vxchange.entity.User;
import com.vxchange.mapper.NotificationMapper;
import com.vxchange.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 站内消息：5 个关键节点（审核结果、订单支付、已交付、纠纷、提现）。
 */
@Service
@RequiredArgsConstructor
public class NotifyService {

    private final NotificationMapper notificationMapper;
    private final UserMapper userMapper;

    public void push(Long userId, String title, String content, String link) {
        if (userId == null) {
            return;
        }
        Notification n = new Notification();
        n.setUserId(userId);
        n.setTitle(title);
        n.setContent(content);
        n.setLink(link);
        n.setReadFlag(0);
        n.setCreatedAt(System.currentTimeMillis());
        notificationMapper.insert(n);
    }

    public void pushAdmins(String title, String content, String link) {
        List<User> admins = userMapper.selectList(new LambdaQueryWrapper<User>()
                .eq(User::getRole, St.ROLE_ADMIN));
        admins.forEach(admin -> push(admin.getId(), title, content, link));
    }

    public List<Notification> list(Long userId, boolean onlyUnread) {
        LambdaQueryWrapper<Notification> wrapper = new LambdaQueryWrapper<Notification>()
                .eq(Notification::getUserId, userId)
                .orderByDesc(Notification::getCreatedAt)
                .last("limit 50");
        if (onlyUnread) {
            wrapper.eq(Notification::getReadFlag, 0);
        }
        return notificationMapper.selectList(wrapper);
    }

    public long unreadCount(Long userId) {
        return notificationMapper.selectCount(new LambdaQueryWrapper<Notification>()
                .eq(Notification::getUserId, userId)
                .eq(Notification::getReadFlag, 0));
    }

    public void markRead(Long userId, Long id) {
        Notification n = notificationMapper.selectById(id);
        if (n == null || !n.getUserId().equals(userId)) {
            return;
        }
        n.setReadFlag(1);
        notificationMapper.updateById(n);
    }

    public void markAllRead(Long userId) {
        List<Notification> list = list(userId, true);
        list.forEach(n -> {
            n.setReadFlag(1);
            notificationMapper.updateById(n);
        });
    }
}
