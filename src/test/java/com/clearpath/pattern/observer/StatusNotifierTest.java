package com.clearpath.pattern.observer;

import com.clearpath.entity.RequestStatus;
import com.clearpath.pattern.adapter.ConsoleMailer;
import com.clearpath.pattern.adapter.EmailNotificationAdapter;
import org.junit.jupiter.api.Test;

import static org.mockito.Mockito.*;

class StatusNotifierTest {
    @Test
    void convertsStatusChangeIntoConsoleMail() {
        var mailer = mock(ConsoleMailer.class);
        var observer = new StatusNotifier(new EmailNotificationAdapter(mailer));
        observer.onStatusChange(new RequestSubject.StatusChange(9L, "student@example.test", RequestStatus.APPROVED));
        verify(mailer).deliver(new ConsoleMailer.Mail("student@example.test", "ClearPath status update",
                "Clearance request #9 is APPROVED."));
    }
}
