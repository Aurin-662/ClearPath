package com.clearpath.pattern.adapter;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class EmailNotificationAdapter implements NotificationSender {
    private final ConsoleMailer mailer;

    @Override
    public void send(String recipient, String message) {
        mailer.deliver(new ConsoleMailer.Mail(recipient, "ClearPath status update", message));
    }
}
