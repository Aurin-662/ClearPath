package com.clearpath.pattern.observer;

import com.clearpath.entity.RequestStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class RequestSubject {
    public record StatusChange(Long requestId, String email, RequestStatus status) {}

    private final ApplicationEventPublisher events;
    private final List<RequestObserver> observers;

    public void publish(Long requestId, String email, RequestStatus status) {
        events.publishEvent(new StatusChange(requestId, email, status));
    }

    // Notify only after the status is committed. A failed listener must not hide a saved decision.
    @TransactionalEventListener
    public void notifyObservers(StatusChange event) {
        for (RequestObserver observer : observers) {
            try {
                observer.onStatusChange(event);
            } catch (RuntimeException ex) {
                log.warn("Notification failed for request {}", event.requestId(), ex);
            }
        }
    }
}
