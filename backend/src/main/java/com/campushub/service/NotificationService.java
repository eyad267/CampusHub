package com.campushub.service;

import com.campushub.model.Notification;
import com.campushub.model.User;
import com.campushub.repository.NotificationRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationService {

    private final NotificationRepository repository;

    public NotificationService(NotificationRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<Notification> latestFor(User user) {
        return repository.findTop100ByUserIdOrderByIdDesc(user.getId());
    }

    @Transactional(readOnly = true)
    public long unreadCount(User user) {
        return user == null ? 0 : repository.countByUserIdAndReadFalse(user.getId());
    }

    @Transactional
    public void markRead(Long id, User user) {
        repository.markRead(id, user.getId());
    }

    @Transactional
    public void markAllRead(User user) {
        repository.markAllRead(user.getId());
    }
}
