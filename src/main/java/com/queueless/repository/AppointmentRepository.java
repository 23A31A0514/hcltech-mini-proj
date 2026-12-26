package com.queueless.repository;

import com.queueless.entity.Appointment;
import com.queueless.entity.AppointmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    List<Appointment> findByUserIdOrderByBookingDateDescTokenSequenceDesc(Long userId);

    List<Appointment> findByServiceIdAndBookingDateOrderByTokenSequenceAsc(Long serviceId, LocalDate bookingDate);

    List<Appointment> findByServiceIdAndBookingDateAndStatusOrderByTokenSequenceAsc(
            Long serviceId, LocalDate bookingDate, AppointmentStatus status);

    Optional<Appointment> findFirstByServiceIdAndBookingDateAndStatusOrderByTokenSequenceAsc(
            Long serviceId, LocalDate bookingDate, AppointmentStatus status);

    boolean existsByUserIdAndServiceIdAndBookingDateAndStatusIn(
            Long userId, Long serviceId, LocalDate bookingDate, Collection<AppointmentStatus> statuses);

    long countByServiceIdAndBookingDateAndStatusNot(Long serviceId, LocalDate bookingDate, AppointmentStatus excluded);

    long countByServiceId(Long serviceId);

    long countByUserId(Long userId);

    long countByUserIdAndStatus(Long userId, AppointmentStatus status);

    long countByUserIdAndStatusIn(Long userId, Collection<AppointmentStatus> statuses);

    long countByBookingDate(LocalDate bookingDate);

    long countByBookingDateAndStatus(LocalDate bookingDate, AppointmentStatus status);

    long countByStatus(AppointmentStatus status);

    long countByStatusIn(Collection<AppointmentStatus> statuses);

    @Query("""
            SELECT COUNT(a) FROM Appointment a
            WHERE a.service.id = :serviceId
              AND a.bookingDate = :bookingDate
              AND a.status = com.queueless.entity.AppointmentStatus.WAITING
              AND a.tokenSequence < :tokenSequence
            """)
    long countPeopleAhead(@Param("serviceId") Long serviceId,
                          @Param("bookingDate") LocalDate bookingDate,
                          @Param("tokenSequence") Integer tokenSequence);

    @Query("""
            SELECT a FROM Appointment a
            WHERE (:serviceId IS NULL OR a.service.id = :serviceId)
              AND (:bookingDate IS NULL OR a.bookingDate = :bookingDate)
              AND (:status IS NULL OR a.status = :status)
              AND (:search IS NULL OR :search = ''
                   OR LOWER(a.tokenNumber) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(a.user.fullName) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(COALESCE(a.user.studentId, '')) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(a.user.email) LIKE LOWER(CONCAT('%', :search, '%')))
            ORDER BY a.bookingDate DESC, a.createdAt DESC, a.tokenSequence DESC
            """)
    List<Appointment> searchAppointments(@Param("serviceId") Long serviceId,
                                         @Param("bookingDate") LocalDate bookingDate,
                                         @Param("status") AppointmentStatus status,
                                         @Param("search") String search);

    @Query("""
            SELECT a.bookingDate, COUNT(a) FROM Appointment a
            WHERE a.bookingDate >= :startDate AND a.bookingDate <= :endDate
            GROUP BY a.bookingDate
            ORDER BY a.bookingDate ASC
            """)
    List<Object[]> countDailyBetween(@Param("startDate") LocalDate startDate,
                                     @Param("endDate") LocalDate endDate);

    @Query("""
            SELECT a.service.id, a.service.name, a.service.code, COUNT(a) FROM Appointment a
            GROUP BY a.service.id, a.service.name, a.service.code
            ORDER BY COUNT(a) DESC
            """)
    List<Object[]> countByServiceDistribution();
}
