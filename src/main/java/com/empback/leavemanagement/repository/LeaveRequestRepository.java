package com.empback.leavemanagement.repository;

import com.empback.leavemanagement.entity.LeaveRequest;
import com.empback.leavemanagement.entity.LeaveStatus;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;

public interface LeaveRequestRepository extends JpaRepository<LeaveRequest, Long> {
    List<LeaveRequest> findByUserIdOrderByCreatedAtDesc(Long userId);
    List<LeaveRequest> findAllByOrderByCreatedAtDesc();
    List<LeaveRequest> findByStatusOrderByCreatedAtDesc(LeaveStatus status);
    long countByStatus(LeaveStatus status);
    long countByUserIdAndStatus(Long userId, LeaveStatus status);
    List<LeaveRequest> findByUserIdAndStatusAndStartDateBetween(
            Long userId, LeaveStatus status, LocalDate start, LocalDate end);

    @Query("""
            select (count(l) > 0) from LeaveRequest l
            where l.user.id = :userId and l.status in :statuses
              and l.startDate <= :endDate and l.endDate >= :startDate
            """)
    boolean existsOverlappingRequest(@Param("userId") Long userId,
            @Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate,
            @Param("statuses") List<LeaveStatus> statuses);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select l from LeaveRequest l where l.id = :id")
    Optional<LeaveRequest> findByIdForUpdate(@Param("id") Long id);
}
