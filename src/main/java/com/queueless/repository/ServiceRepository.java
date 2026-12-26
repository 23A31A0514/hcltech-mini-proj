package com.queueless.repository;

import com.queueless.entity.CollegeService;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ServiceRepository extends JpaRepository<CollegeService, Long> {
    List<CollegeService> findByActiveTrueOrderByNameAsc();

    List<CollegeService> findAllByOrderByCreatedAtAsc();

    boolean existsByNameIgnoreCase(String name);

    boolean existsByCodeIgnoreCase(String code);

    Optional<CollegeService> findByNameIgnoreCase(String name);
}
