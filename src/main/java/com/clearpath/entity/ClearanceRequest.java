package com.clearpath.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "clearance_requests")
@Getter
@Setter
public class ClearanceRequest {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private User student;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RequestStatus status;

    @Column(nullable = false, length = 1000)
    private String reason;

    @Column(nullable = false)
    private Instant submittedAt;

    private Instant completedAt;

    @OneToMany(mappedBy = "request", cascade = CascadeType.ALL)
    @OrderBy("stepOrder ASC")
    private List<ApprovalStep> steps = new ArrayList<>();
}
