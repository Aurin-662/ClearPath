package com.clearpath.repository;

import com.clearpath.entity.ClearanceRequest;
import com.clearpath.entity.RequestStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ClearanceRequestRepository extends JpaRepository<ClearanceRequest, Long> {
    List<ClearanceRequest> findByStudent_IdOrderBySubmittedAtDescIdDesc(Long studentId);

    boolean existsByStudent_IdAndStatusIn(Long studentId, Collection<RequestStatus> statuses);

    boolean existsByStudent_Id(Long studentId);

    long countByStatus(RequestStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from ClearanceRequest r where r.id = :id")
    Optional<ClearanceRequest> lockById(@Param("id") Long id);
}
