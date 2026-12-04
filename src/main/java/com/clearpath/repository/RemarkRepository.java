package com.clearpath.repository;

import com.clearpath.entity.Remark;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RemarkRepository extends JpaRepository<Remark, Long> {
    boolean existsByAuthor_Id(Long authorId);
}
