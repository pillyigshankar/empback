package com.empback.leavemanagement.service;

import com.empback.leavemanagement.dto.AdminStatisticsResponse;
import com.empback.leavemanagement.dto.CreateEmployeeRequest;
import com.empback.leavemanagement.dto.EmployeeSummary;
import com.empback.leavemanagement.dto.LeaveDecisionRequest;
import com.empback.leavemanagement.dto.LeaveResponse;
import com.empback.leavemanagement.entity.AccountStatus;
import com.empback.leavemanagement.entity.LeaveRequest;
import com.empback.leavemanagement.entity.LeaveStatus;
import com.empback.leavemanagement.entity.Role;
import com.empback.leavemanagement.entity.User;
import com.empback.leavemanagement.exception.ApiException;
import com.empback.leavemanagement.repository.LeaveRequestRepository;
import com.empback.leavemanagement.repository.UserRepository;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminService {
    private final UserRepository users;
    private final LeaveRequestRepository leaves;
    private final PasswordEncoder passwordEncoder;

    public AdminService(UserRepository users, LeaveRequestRepository leaves, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.leaves = leaves;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public AdminStatisticsResponse statistics() {
        return new AdminStatisticsResponse(
                users.countByRoleAndAccountStatusNot(Role.ROLE_EMPLOYEE, AccountStatus.DELETED),
                users.countByRoleAndAccountStatus(Role.ROLE_EMPLOYEE, AccountStatus.ACTIVE),
                users.countByRoleAndAccountStatus(Role.ROLE_EMPLOYEE, AccountStatus.ON_HOLD),
                leaves.countByStatus(LeaveStatus.PENDING),
                leaves.countByStatus(LeaveStatus.APPROVED),
                leaves.countByStatus(LeaveStatus.DECLINED));
    }

    @Transactional(readOnly = true)
    public List<EmployeeSummary> employees() {
        return users.findByRoleAndAccountStatusNotOrderByFullNameAsc(Role.ROLE_EMPLOYEE, AccountStatus.DELETED)
                .stream().map(user -> new EmployeeSummary(user.getEmployeeId(), user.getFullName(), user.getEmail(),
                        user.getDepartment(), user.getAccountStatus(), user.getTotalLeavesQuota(),
                        user.getLeavesRemaining(), leaves.countByUserIdAndStatus(user.getId(), LeaveStatus.PENDING),
                        leaves.countByUserIdAndStatus(user.getId(), LeaveStatus.APPROVED),
                        leaves.countByUserIdAndStatus(user.getId(), LeaveStatus.DECLINED)))
                .toList();
    }

    @Transactional
    public EmployeeSummary createEmployee(CreateEmployeeRequest request) {
        if (users.existsByEmployeeId(request.employeeId())) {
            throw new ApiException(HttpStatus.CONFLICT, "employeeId is already in use");
        }
        if (users.existsByEmail(request.email())) {
            throw new ApiException(HttpStatus.CONFLICT, "email is already in use");
        }
        User user = new User();
        user.setEmployeeId(request.employeeId().trim());
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setFullName(request.fullName().trim());
        user.setEmail(request.email().trim().toLowerCase());
        user.setDepartment(request.department().trim());
        user.setRole(Role.ROLE_EMPLOYEE);
        user.setAccountStatus(AccountStatus.ACTIVE);
        user.setTotalLeavesQuota(request.totalLeavesQuota());
        user.setLeavesRemaining(request.totalLeavesQuota());
        User saved = users.save(user);
        return toEmployeeSummary(saved);
    }

    @Transactional
    public EmployeeSummary changeStatus(String employeeId, AccountStatus status) {
        if (status == AccountStatus.DELETED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Use the delete endpoint to remove an employee");
        }
        User user = findEmployee(employeeId);
        user.setAccountStatus(status);
        return toEmployeeSummary(users.save(user));
    }

    @Transactional
    public void deleteEmployee(String employeeId) {
        User user = findEmployee(employeeId);
        user.setAccountStatus(AccountStatus.DELETED);
        users.save(user);
    }

    @Transactional(readOnly = true)
    public List<LeaveResponse> leaves(LeaveStatus status) {
        List<LeaveRequest> result = status == null
                ? leaves.findAllByOrderByCreatedAtDesc()
                : leaves.findByStatusOrderByCreatedAtDesc(status);
        return result.stream().map(this::toLeaveResponse).toList();
    }

    @Transactional
    public LeaveResponse decide(long leaveId, String reviewer, LeaveDecisionRequest decision) {
        if (decision.status() != LeaveStatus.APPROVED && decision.status() != LeaveStatus.DECLINED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Decision status must be APPROVED or DECLINED");
        }
        LeaveRequest leave = leaves.findByIdForUpdate(leaveId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Leave request not found"));
        if (leave.getStatus() != LeaveStatus.PENDING) {
            throw new ApiException(HttpStatus.CONFLICT, "Only pending requests can be reviewed");
        }
        if (decision.status() == LeaveStatus.APPROVED) {
            User employee = users.findByIdForUpdate(leave.getUser().getId())
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Employee not found"));
            BigDecimal remaining = BigDecimal.valueOf(employee.getLeavesRemaining());
            BigDecimal duration = BigDecimal.valueOf(leave.getDurationDays());
            if (remaining.compareTo(duration) < 0) {
                throw new ApiException(HttpStatus.CONFLICT, "Employee has insufficient remaining leave balance");
            }
            employee.setLeavesRemaining(remaining.subtract(duration).doubleValue());
            users.save(employee);
        }
        leave.setStatus(decision.status());
        leave.setAdminRemark(decision.adminRemark());
        leave.setReviewedBy(reviewer);
        return toLeaveResponse(leaves.save(leave));
    }

    private User findEmployee(String employeeId) {
        User user = users.findByEmployeeId(employeeId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Employee not found"));
        if (user.getRole() != Role.ROLE_EMPLOYEE || user.getAccountStatus() == AccountStatus.DELETED) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Employee not found");
        }
        return user;
    }

    private EmployeeSummary toEmployeeSummary(User user) {
        return new EmployeeSummary(user.getEmployeeId(), user.getFullName(), user.getEmail(), user.getDepartment(),
                user.getAccountStatus(), user.getTotalLeavesQuota(), user.getLeavesRemaining(),
                leaves.countByUserIdAndStatus(user.getId(), LeaveStatus.PENDING),
                leaves.countByUserIdAndStatus(user.getId(), LeaveStatus.APPROVED),
                leaves.countByUserIdAndStatus(user.getId(), LeaveStatus.DECLINED));
    }

    private LeaveResponse toLeaveResponse(LeaveRequest request) {
        return new LeaveResponse(request.getId(), request.getUser().getEmployeeId(),
                request.getUser().getFullName(), request.getStartDate(), request.getEndDate(),
                request.getDurationDays(), request.getRequestType(), request.getReason(), request.getStatus(),
                request.getAdminRemark(), request.getReviewedBy(), request.getCreatedAt());
    }
}
