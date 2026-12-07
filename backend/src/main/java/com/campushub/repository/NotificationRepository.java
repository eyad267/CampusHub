package com.campushub.repository;

import com.campushub.model.Notification;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    List<Notification> findTop100ByUserIdOrderByIdDesc(Long userId);

    long countByUserIdAndReadFalse(Long userId);

    @Modifying
    @Query(value = "UPDATE notifications SET is_read = 1 WHERE user_id = :userId AND is_read = 0", nativeQuery = true)
    int markAllRead(@Param("userId") Long userId);

    @Modifying
    @Query(value = "UPDATE notifications SET is_read = 1 WHERE notification_id = :id AND user_id = :userId",
            nativeQuery = true)
    int markRead(@Param("id") Long id, @Param("userId") Long userId);
}
