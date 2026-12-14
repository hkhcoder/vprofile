package com.visualpathit.account.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.visualpathit.account.messaging.SocialEvent;
import com.visualpathit.account.model.Notification;
import com.visualpathit.account.model.User;
import com.visualpathit.account.repository.NotificationRepository;
import com.visualpathit.account.repository.PostRepository;
import com.visualpathit.account.repository.UserRepository;
import com.visualpathit.account.view.NotificationView;

@Service
public class NotificationService {

    private static final int PAGE = 50;

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PostRepository postRepository;

    /** Stores the notification for an event (called by the RabbitMQ listener). */
    @Transactional
    public void create(final SocialEvent event) {
        User actor = userRepository.findById(event.getActorId());
        if (actor == null || userRepository.findById(event.getRecipientId()) == null) {
            return; // user deleted meanwhile
        }
        if (event.getPostId() != null && !postRepository.existsById(event.getPostId())) {
            return; // post deleted meanwhile
        }
        Notification n = new Notification();
        n.setRecipientId(event.getRecipientId());
        n.setActor(actor);
        n.setType(event.getType());
        n.setPostId(event.getPostId());
        notificationRepository.save(n);
    }

    @Transactional(readOnly = true)
    public long unreadCount(final long userId) {
        return notificationRepository.countByRecipientIdAndReadFalse(userId);
    }

    /** Latest notifications, then marks them all as read. */
    @Transactional
    public List<NotificationView> latestAndMarkRead(final long userId) {
        List<NotificationView> list = notificationRepository.latestFor(userId, Limit.of(PAGE))
                .stream().map(NotificationView::new).toList();
        notificationRepository.markAllRead(userId);
        return list;
    }
}
