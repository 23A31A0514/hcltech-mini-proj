package com.queueless.repository;

import com.queueless.entity.TokenCounter;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.util.Optional;

public interface TokenCounterRepository extends JpaRepository<TokenCounter, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT tc FROM TokenCounter tc WHERE tc.service.id = :serviceId AND tc.counterDate = :date")
    Optional<TokenCounter> findByServiceIdAndCounterDateForUpdate(@Param("serviceId") Long serviceId,
                                                                  @Param("date") LocalDate date);
}
