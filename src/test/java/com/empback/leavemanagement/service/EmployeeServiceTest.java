package com.empback.leavemanagement.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.empback.leavemanagement.dto.LeaveSubmissionRequest;
import com.empback.leavemanagement.entity.AccountStatus;
import com.empback.leavemanagement.entity.LeaveRequest;
import com.empback.leavemanagement.entity.LeaveStatus;
import com.empback.leavemanagement.entity.RequestType;
import com.empback.leavemanagement.entity.Role;
import com.empback.leavemanagement.entity.User;
import com.empback.leavemanagement.exception.ApiException;
import com.empback.leavemanagement.repository.LeaveRequestRepository;
import com.empback.leavemanagement.repository.UserRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

class EmployeeServiceTest {
    private UserRepository users;
    private LeaveRequestRepository leaves;
    private EmployeeService service;
    private User employee;

    @BeforeEach
    void setUp() {
        users = org.mockito.Mockito.mock(UserRepository.class);
        leaves = org.mockito.Mockito.mock(LeaveRequestRepository.class);
        service = new EmployeeService(users, leaves);
        employee = new User();
        ReflectionTestUtils.setField(employee, "id", 12L);
        employee.setEmployeeId("emp-12");
        employee.setFullName("Employee Twelve");
        employee.setRole(Role.ROLE_EMPLOYEE);
        employee.setAccountStatus(AccountStatus.ACTIVE);
        employee.setLeavesRemaining(8.0);
        employee.setTotalLeavesQuota(24.0);
        when(users.findByEmployeeId("emp-12")).thenReturn(Optional.of(employee));
        when(users.findByEmployeeIdForUpdate("emp-12")).thenReturn(Optional.of(employee));
    }

    @Test
    void submitsValidatedRequestAsPending() {
        LeaveSubmissionRequest request = new LeaveSubmissionRequest(LocalDate.of(2026, 12, 8),
                LocalDate.of(2026, 12, 9), 2.0, RequestType.LEAVE, "Family event");
        when(leaves.existsOverlappingRequest(eq(12L), any(), any(), any())).thenReturn(false);
        when(leaves.save(any(LeaveRequest.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var response = service.submit("emp-12", request);

        assertEquals(LeaveStatus.PENDING, response.status());
        assertEquals("emp-12", response.employeeId());
        verify(leaves).save(any(LeaveRequest.class));
    }

    @Test
    void rejectsRequestWhenDatesOverlapPendingOrApprovedLeave() {
        LeaveSubmissionRequest request = new LeaveSubmissionRequest(LocalDate.of(2026, 12, 8),
                LocalDate.of(2026, 12, 9), 2.0, RequestType.LEAVE, "Family event");
        when(leaves.existsOverlappingRequest(eq(12L), any(), any(), any())).thenReturn(true);

        ApiException exception = assertThrows(ApiException.class, () -> service.submit("emp-12", request));

        assertEquals(HttpStatus.CONFLICT, exception.getStatus());
    }

    @Test
    void rejectsRequestBeyondRemainingBalance() {
        LeaveSubmissionRequest request = new LeaveSubmissionRequest(LocalDate.of(2026, 12, 8),
                LocalDate.of(2026, 12, 9), 9.0, RequestType.LEAVE, "Family event");

        ApiException exception = assertThrows(ApiException.class, () -> service.submit("emp-12", request));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatus());
    }

    @Test
    void rejectsDurationLongerThanTheInclusiveDateRange() {
        LeaveSubmissionRequest request = new LeaveSubmissionRequest(LocalDate.of(2026, 12, 8),
                LocalDate.of(2026, 12, 8), 1.5, RequestType.LEAVE, "Family event");

        ApiException exception = assertThrows(ApiException.class, () -> service.submit("emp-12", request));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatus());
    }
}
