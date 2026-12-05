package com.clearpath.pattern.adapter;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class ConsoleMailer {
    public record Mail(String to, String subject, String body) {}

    public void deliver(Mail mail) {
        log.info("Clearance email to {} [{}] {}", mail.to(), mail.subject(), mail.body());
    }
}
