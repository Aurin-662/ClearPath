package com.clearpath.dto;

import com.clearpath.entity.RequestStatus;
import com.clearpath.entity.StepStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public final class ApprovalDtos {
    private ApprovalDtos() {}

    public record Approve(@Size(max = 1000) String remark) {}

    public record Reject(@NotBlank @Size(max = 1000) String remark) {}

    public record Pending(Long id, Long requestId, String studentName, String rollNo, String reason,
                          String departmentCode, int stepOrder, Instant submittedAt) {}

    public record Decision(Long id, Long requestId, StepStatus stepStatus, RequestStatus requestStatus, Instant actedAt) {}
}
