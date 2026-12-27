package com.smartparking.notification.web;

import com.smartparking.notification.service.Notification;
import com.smartparking.notification.service.NotificationLog;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {
    private final NotificationLog log;

    public NotificationController(NotificationLog log) {
        this.log = log;
    }

    @GetMapping
    public List<Notification> list(@RequestParam(required = false) String userId) {
        return log.find(userId);
    }
}
