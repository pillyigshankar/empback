package com.empback.leavemanagement.service;

import com.empback.leavemanagement.dto.EmployeeDashboardResponse;
import com.empback.leavemanagement.dto.HeatmapEntry;
import com.empback.leavemanagement.dto.LeaveResponse;
import com.empback.leavemanagement.dto.LeaveSubmissionRequest;
import com.empback.leavemanagement.dto.MonthlyBreakdown;
import com.empback.leavemanagement.entity.AccountStatus;
import com.empback.leavemanagement.entity.LeaveRequest;
import com.empback.leavemanagement.entity.LeaveStatus;
import com.empback.leavemanagement.entity.RequestType;
import com.empback.leavemanagement.entity.Role;
import com.empback.leavemanagement.entity.User;
import com.empback.leavemanagement.exception.ApiException;
import com.empback.leavemanagement.repository.LeaveRequestRepository;
import com.empback.leavemanagement.repository.UserRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EmployeeService {
    private final UserRepository users;
    private final LeaveRequestRepository leaves;

    public EmployeeService(UserRepository users, LeaveRequestRepository leaves) {
        this.users = users;
        this.leaves = leaves;
    }

    @Transactional(readOnly = true)
    public EmployeeDashboardResponse dashboard(String employeeId, int year, int month) {
        YearMonth requestedMonth = validMonth(year, month);
        User user = findActiveEmployee(employeeId);
        List<LeaveRequest> requests = leaves.findByUserIdOrderByCreatedAtDesc(user.getId());
        List<MonthlyBreakdown> breakdown = new ArrayList<>();
        for (int monthNumber = 1; monthNumber <= 12; monthNumber++) {
            YearMonth target = YearMonth.of(year, monthNumber);
            double approved = requests.stream()
                    .filter(request -> request.getStatus() == LeaveStatus.APPROVED)
                    .mapToDouble(request -> durationInMonth(request, target))
                    .sum();
            breakdown.add(new MonthlyBreakdown(monthNumber, approved));
        }
        double thisMonth = requests.stream()
                .filter(request -> request.getStatus() == LeaveStatus.APPROVED)
                .mapToDouble(request -> durationInMonth(request, requestedMonth))
                .sum();
        return new EmployeeDashboardResponse(user.getTotalLeavesQuota(), user.getLeavesRemaining(), thisMonth,
                leaves.countByUserIdAndStatus(user.getId(), LeaveStatus.PENDING),
                leaves.countByUserIdAndStatus(user.getId(), LeaveStatus.APPROVED),
                leaves.countByUserIdAndStatus(user.getId(), LeaveStatus.DECLINED), breakdown);
    }

    @Transactional(readOnly = true)
    public List<HeatmapEntry> heatmap(String employeeId, int year, int month) {
        YearMonth requestedMonth = validMonth(year, month);
        User user = findActiveEmployee(employeeId);
        LocalDate monthStart = requestedMonth.atDay(1);
        LocalDate monthEnd = requestedMonth.atEndOfMonth();
        List<HeatmapEntry> entries = new ArrayList<>();
        for (LeaveRequest request : leaves.findByUserIdOrderByCreatedAtDesc(user.getId())) {
            LocalDate first = request.getStartDate().isAfter(monthStart) ? request.getStartDate() : monthStart;
            LocalDate last = request.getEndDate().isBefore(monthEnd) ? request.getEndDate() : monthEnd;
            if (first.isAfter(last)) {
                continue;
            }
            double dailyDuration = request.getDurationDays()
                    / (ChronoUnit.DAYS.between(request.getStartDate(), request.getEndDate()) + 1);
            for (LocalDate day = first; !day.isAfter(last); day = day.plusDays(1)) {
                entries.add(new HeatmapEntry(day, dailyDuration, request.getStatus(), request.getRequestType()));
            }
        }
        return entries;
    }

    @Transactional
    public LeaveResponse submit(String employeeId, LeaveSubmissionRequest request) {
        User user = findActiveEmployeeForUpdate(employeeId);
        if (request.endDate().isBefore(request.startDate())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "endDate must be on or after startDate");
        }
        long dateRangeDays = ChronoUnit.DAYS.between(request.startDate(), request.endDate()) + 1;
        if (request.durationDays() > dateRangeDays) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "durationDays cannot exceed the inclusive date range");
        }
        if (BigDecimal.valueOf(request.durationDays())
                .compareTo(BigDecimal.valueOf(user.getLeavesRemaining())) > 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "durationDays exceeds the remaining leave balance");
        }
        if (leaves.existsOverlappingRequest(user.getId(), request.startDate(), request.endDate(),
                List.of(LeaveStatus.PENDING, LeaveStatus.APPROVED))) {
            throw new ApiException(HttpStatus.CONFLICT, "The requested dates overlap a pending or approved request");
        }
        LeaveRequest leave = new LeaveRequest();
        leave.setUser(user);
        leave.setStartDate(request.startDate());
        leave.setEndDate(request.endDate());
        leave.setDurationDays(request.durationDays());
        leave.setRequestType(request.requestType());
        leave.setReason(request.reason().trim());
        leave.setStatus(LeaveStatus.PENDING);
        return toResponse(leaves.save(leave));
    }

    @Transactional(readOnly = true)
    public List<LeaveResponse> getLeaves(String employeeId) {
        User user = findActiveEmployee(employeeId);
        return leaves.findByUserIdOrderByCreatedAtDesc(user.getId()).stream().map(this::toResponse).toList();
    }

    private User findActiveEmployee(String employeeId) {
        User user = users.findByEmployeeId(employeeId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Employee not found"));
        return validateActiveEmployee(user);
    }

    private User findActiveEmployeeForUpdate(String employeeId) {
        User user = users.findByEmployeeIdForUpdate(employeeId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Employee not found"));
        return validateActiveEmployee(user);
    }

    private User validateActiveEmployee(User user) {
        if (user.getRole() != Role.ROLE_EMPLOYEE || user.getAccountStatus() != AccountStatus.ACTIVE) {
            throw new ApiException(HttpStatus.FORBIDDEN, "This account cannot access employee services");
        }
        return user;
    }

    private YearMonth validMonth(int year, int month) {
        try {
            return YearMonth.of(year, month);
        } catch (RuntimeException exception) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "year or month is invalid");
        }
    }

    private double durationInMonth(LeaveRequest request, YearMonth month) {
        LocalDate monthStart = month.atDay(1);
        LocalDate monthEnd = month.atEndOfMonth();
        LocalDate first = request.getStartDate().isAfter(monthStart) ? request.getStartDate() : monthStart;
        LocalDate last = request.getEndDate().isBefore(monthEnd) ? request.getEndDate() : monthEnd;
        if (first.isAfter(last)) {
            return 0;
        }
        long totalDays = ChronoUnit.DAYS.between(request.getStartDate(), request.getEndDate()) + 1L;
        long daysInMonth = ChronoUnit.DAYS.between(first, last) + 1L;
        return request.getDurationDays() * daysInMonth / totalDays;
    }

    private LeaveResponse toResponse(LeaveRequest request) {
        return new LeaveResponse(request.getId(), request.getUser().getEmployeeId(),
                request.getUser().getFullName(), request.getStartDate(), request.getEndDate(),
                request.getDurationDays(), request.getRequestType(), request.getReason(), request.getStatus(),
                request.getAdminRemark(), request.getReviewedBy(), request.getCreatedAt());
    }
}
