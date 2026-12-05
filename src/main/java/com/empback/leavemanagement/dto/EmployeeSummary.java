package com.empback.leavemanagement.dto;

import com.empback.leavemanagement.entity.AccountStatus;

public record EmployeeSummary(
        String employeeId,
        String fullName,
        String email,
        String department,
        AccountStatus accountStatus,
        double totalLeavesQuota,
        double leavesRemaining,
        long pendingCount,
        long approvedCount,
        long declinedCount) {
}
