package com.interview.notification.web;

import com.interview.platform.common.api.ApiResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class NotificationOpsController {

    @GetMapping("/api/notifications/ping")
    public ApiResponse<String> ping() {
        return ApiResponse.ok("Notification service is alive", "pong");
    }
}
