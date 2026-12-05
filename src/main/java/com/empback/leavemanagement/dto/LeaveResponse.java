package com.empback.leavemanagement.dto;

import com.empback.leavemanagement.entity.LeaveStatus;
import com.empback.leavemanagement.entity.RequestType;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record LeaveResponse(
        Long id,
        String employeeId,
        String fullName,
        LocalDate startDate,
        LocalDate endDate,
        Double durationDays,
        RequestType requestType,
        String reason,
        LeaveStatus status,
        String adminRemark,
        String reviewedBy,
        LocalDateTime createdAt) {
}
