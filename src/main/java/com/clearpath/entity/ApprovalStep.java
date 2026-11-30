package com.clearpath.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "approval_steps", uniqueConstraints = @UniqueConstraint(columnNames = {"request_id", "step_order"}))
@Getter
@Setter
public class ApprovalStep {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private ClearanceRequest request;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Department department;

    @Column(nullable = false)
    private int stepOrder;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StepStatus status = StepStatus.PENDING;

    @ManyToOne(fetch = FetchType.LAZY)
    private User officer;

    private Instant actedAt;

    @OneToMany(mappedBy = "approvalStep", cascade = CascadeType.ALL)
    @OrderBy("createdAt ASC")
    private List<Remark> remarks = new ArrayList<>();
}
