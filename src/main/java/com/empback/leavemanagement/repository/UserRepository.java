package com.empback.leavemanagement.repository;

import com.empback.leavemanagement.entity.AccountStatus;
import com.empback.leavemanagement.entity.Role;
import com.empback.leavemanagement.entity.User;
import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmployeeId(String employeeId);
    boolean existsByEmployeeId(String employeeId);
    boolean existsByEmail(String email);
    List<User> findByRoleAndAccountStatusNotOrderByFullNameAsc(Role role, AccountStatus status);
    long countByRole(Role role);
    long countByRoleAndAccountStatus(Role role, AccountStatus status);
    long countByRoleAndAccountStatusNot(Role role, AccountStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from User u where u.id = :id")
    Optional<User> findByIdForUpdate(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from User u where u.employeeId = :employeeId")
    Optional<User> findByEmployeeIdForUpdate(@Param("employeeId") String employeeId);
}
