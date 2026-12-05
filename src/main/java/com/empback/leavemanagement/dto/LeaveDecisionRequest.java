package com.empback.leavemanagement.dto;

import com.empback.leavemanagement.entity.LeaveStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record LeaveDecisionRequest(
        @NotNull LeaveStatus status,
        @Size(max = 2000) String adminRemark) {
}
