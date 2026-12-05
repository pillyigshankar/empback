package com.empback.leavemanagement.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.empback.leavemanagement.dto.LeaveDecisionRequest;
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
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

class AdminServiceTest {
    private UserRepository users;
    private LeaveRequestRepository leaves;
    private AdminService service;
    private User employee;
    private LeaveRequest leave;

    @BeforeEach
    void setUp() {
        users = org.mockito.Mockito.mock(UserRepository.class);
        leaves = org.mockito.Mockito.mock(LeaveRequestRepository.class);
        service = new AdminService(users, leaves, org.mockito.Mockito.mock(PasswordEncoder.class));
        employee = new User();
        ReflectionTestUtils.setField(employee, "id", 7L);
        employee.setEmployeeId("emp-7");
        employee.setFullName("Employee Seven");
        employee.setRole(Role.ROLE_EMPLOYEE);
        employee.setAccountStatus(AccountStatus.ACTIVE);
        employee.setLeavesRemaining(6.0);
        employee.setTotalLeavesQuota(24.0);

        leave = new LeaveRequest();
        ReflectionTestUtils.setField(leave, "id", 31L);
        leave.setUser(employee);
        leave.setStartDate(LocalDate.of(2026, 12, 8));
        leave.setEndDate(LocalDate.of(2026, 12, 9));
        leave.setDurationDays(2.0);
        leave.setRequestType(RequestType.LEAVE);
        leave.setReason("Family event");
        leave.setStatus(LeaveStatus.PENDING);
    }

    @Test
    void approvalDeductsBalanceAndRecordsReviewer() {
        when(leaves.findByIdForUpdate(31L)).thenReturn(Optional.of(leave));
        when(users.findByIdForUpdate(7L)).thenReturn(Optional.of(employee));
        when(users.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(leaves.save(any(LeaveRequest.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var response = service.decide(31L, "admin-1",
                new LeaveDecisionRequest(LeaveStatus.APPROVED, "Approved"));

        assertEquals(4.0, employee.getLeavesRemaining());
        assertEquals(LeaveStatus.APPROVED, response.status());
        assertEquals("admin-1", response.reviewedBy());
        verify(users).save(employee);
    }

    @Test
    void cannotReviewRequestTwice() {
        leave.setStatus(LeaveStatus.APPROVED);
        when(leaves.findByIdForUpdate(31L)).thenReturn(Optional.of(leave));

        ApiException exception = assertThrows(ApiException.class, () -> service.decide(31L, "admin-1",
                new LeaveDecisionRequest(LeaveStatus.DECLINED, "Changed decision")));

        assertEquals(HttpStatus.CONFLICT, exception.getStatus());
    }

    @Test
    void decimalDeductionsDoNotRejectAValidSubsequentApproval() {
        employee.setLeavesRemaining(0.3);
        LeaveRequest first = request(41L, 0.1);
        LeaveRequest second = request(42L, 0.2);
        when(leaves.findByIdForUpdate(41L)).thenReturn(Optional.of(first));
        when(leaves.findByIdForUpdate(42L)).thenReturn(Optional.of(second));
        when(users.findByIdForUpdate(7L)).thenReturn(Optional.of(employee));
        when(users.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(leaves.save(any(LeaveRequest.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.decide(41L, "admin-1", new LeaveDecisionRequest(LeaveStatus.APPROVED, null));
        var response = service.decide(42L, "admin-1", new LeaveDecisionRequest(LeaveStatus.APPROVED, null));

        assertEquals(0.0, employee.getLeavesRemaining());
        assertEquals(LeaveStatus.APPROVED, response.status());
    }

    private LeaveRequest request(long id, double duration) {
        LeaveRequest request = new LeaveRequest();
        ReflectionTestUtils.setField(request, "id", id);
        request.setUser(employee);
        request.setStartDate(LocalDate.of(2026, 12, 8));
        request.setEndDate(LocalDate.of(2026, 12, 8));
        request.setDurationDays(duration);
        request.setRequestType(RequestType.PERMISSION);
        request.setReason("Appointment");
        request.setStatus(LeaveStatus.PENDING);
        return request;
    }
}
