package com.clearpath.dto;

import com.clearpath.entity.RequestStatus;
import com.clearpath.entity.StepStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

public final class ClearanceDtos {
    private ClearanceDtos() {}

    public record Input(@NotBlank @Size(max = 1000) String reason, @Positive Long departmentId) {
        public Input(String reason) {
            this(reason, null);
        }
    }

    public record View(Long id, Long studentId, RequestStatus status, String reason, Instant submittedAt,
                       Instant completedAt, List<StepView> steps) {}

    public record StepView(Long id, String departmentCode, String departmentName, int stepOrder,
                           StepStatus status, Long officerId, Instant actedAt, List<RemarkView> remarks) {}

    public record RemarkView(Long authorId, String message, Instant createdAt) {}
}
