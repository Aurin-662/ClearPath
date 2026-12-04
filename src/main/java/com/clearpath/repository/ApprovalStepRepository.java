package com.clearpath.repository;

import com.clearpath.entity.ApprovalStep;
import com.clearpath.entity.RequestStatus;
import com.clearpath.entity.StepStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ApprovalStepRepository extends JpaRepository<ApprovalStep, Long> {
    boolean existsByDepartment_Id(Long departmentId);

    boolean existsByOfficer_Id(Long officerId);

    @Query("select s.request.id from ApprovalStep s where s.id = :id")
    Optional<Long> findRequestId(@Param("id") Long id);

    @Query("""
            select s from ApprovalStep s
            where s.department.id = :departmentId and s.status = :pending
              and s.request.status in :activeStatuses
              and not exists (
                 select earlier.id from ApprovalStep earlier
                 where earlier.request = s.request and earlier.stepOrder < s.stepOrder
                   and earlier.status <> :approved
              )
            order by s.request.submittedAt, s.id
            """)
    List<ApprovalStep> findActionable(@Param("departmentId") Long departmentId,
            @Param("pending") StepStatus pending, @Param("approved") StepStatus approved,
            @Param("activeStatuses") Collection<RequestStatus> activeStatuses);
}
