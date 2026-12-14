package com.visualpathit.account.repository;

import java.util.List;

import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.visualpathit.account.model.Notification;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    @Query("select n from Notification n join fetch n.actor where n.recipientId = :userId order by n.id desc")
    List<Notification> latestFor(@Param("userId") Long userId, Limit limit);

    long countByRecipientIdAndReadFalse(Long userId);

    @Modifying
    @Query("update Notification n set n.read = true where n.recipientId = :userId and n.read = false")
    int markAllRead(@Param("userId") Long userId);
}
