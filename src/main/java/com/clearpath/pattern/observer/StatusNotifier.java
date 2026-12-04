package com.clearpath.pattern.observer;

import com.clearpath.pattern.adapter.NotificationSender;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class StatusNotifier implements RequestObserver {
    private final NotificationSender sender;

    @Override
    public void onStatusChange(RequestSubject.StatusChange event) {
        sender.send(event.email(), "Clearance request #" + event.requestId() + " is " + event.status() + ".");
    }
}
