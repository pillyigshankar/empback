package com.empback.leavemanagement.dto;

import com.empback.leavemanagement.entity.Role;

public record LoginResponse(String token, String employeeId, String fullName, Role role) {
}
