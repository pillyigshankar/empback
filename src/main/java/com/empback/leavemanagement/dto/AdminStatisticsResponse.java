package com.empback.leavemanagement.dto;

public record AdminStatisticsResponse(
        long totalEmployees,
        long activeEmployees,
        long onHoldEmployees,
        long totalPendingRequests,
        long totalApprovedLeaves,
        long totalDeclinedLeaves) {
}
