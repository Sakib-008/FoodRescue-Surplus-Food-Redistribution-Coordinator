package com.foodrescue.notification.service;

import com.foodrescue.common.exception.ApiException;
import com.foodrescue.common.response.PageResponse;
import com.foodrescue.notification.dto.NotificationDtos.NotificationResponse;
import com.foodrescue.notification.entity.Notification;
import com.foodrescue.notification.repository.NotificationRepository;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notifications;
    private final Clock clock;

    @Transactional(readOnly = true)
    public PageResponse<NotificationResponse> list(Long userId, int page, int size) {
        var pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100),
                Sort.by(Sort.Direction.DESC, "createdAt", "id"));
        return PageResponse.from(notifications.findByUserId(userId, pageable).map(NotificationResponse::from));
    }

    @Transactional
    public NotificationResponse markRead(Long userId, Long id) {
        Notification n = notifications.findById(id).orElseThrow(() -> ApiException.notFound("Notification"));
        if (!n.getUserId().equals(userId)) {
            throw ApiException.forbidden("This notification belongs to another user");
        }
        n.setReadFlag(true);
        return NotificationResponse.from(notifications.save(n));
    }

    @Transactional
    public int markAllRead(Long userId) {
        return notifications.markAllRead(userId, clock.instant());
    }

    @Transactional(readOnly = true)
    public long unreadCount(Long userId) {
        return notifications.countByUserIdAndReadFlagFalse(userId);
    }
}
