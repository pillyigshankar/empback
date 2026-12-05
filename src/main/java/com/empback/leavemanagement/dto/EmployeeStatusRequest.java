package com.empback.leavemanagement.dto;

import com.empback.leavemanagement.entity.AccountStatus;
import jakarta.validation.constraints.NotNull;

public record EmployeeStatusRequest(@NotNull AccountStatus status) {
}
