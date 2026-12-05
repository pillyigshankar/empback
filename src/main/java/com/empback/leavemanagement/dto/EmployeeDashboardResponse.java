package com.empback.leavemanagement.dto;

import java.util.List;

public record EmployeeDashboardResponse(
        double totalLeavesQuota,
        double leavesRemaining,
        double leavesTakenThisMonth,
        long pendingCount,
        long approvedCount,
        long declinedCount,
        List<MonthlyBreakdown> monthlyBreakdown) {
}
