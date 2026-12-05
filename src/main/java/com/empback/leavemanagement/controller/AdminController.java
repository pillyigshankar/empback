package com.empback.leavemanagement.controller;

import com.empback.leavemanagement.dto.AdminStatisticsResponse;
import com.empback.leavemanagement.dto.CreateEmployeeRequest;
import com.empback.leavemanagement.dto.EmployeeStatusRequest;
import com.empback.leavemanagement.dto.EmployeeSummary;
import com.empback.leavemanagement.dto.LeaveDecisionRequest;
import com.empback.leavemanagement.dto.LeaveResponse;
import com.empback.leavemanagement.entity.LeaveStatus;
import com.empback.leavemanagement.service.AdminService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
public class AdminController {
    private final AdminService adminService;

    public AdminController(AdminService adminService) { this.adminService = adminService; }

    @GetMapping("/statistics")
    public AdminStatisticsResponse statistics() { return adminService.statistics(); }

    @GetMapping("/employees")
    public List<EmployeeSummary> employees() { return adminService.employees(); }

    @PostMapping("/employees")
    @ResponseStatus(HttpStatus.CREATED)
    public EmployeeSummary createEmployee(@Valid @RequestBody CreateEmployeeRequest request) {
        return adminService.createEmployee(request);
    }

    @PatchMapping("/employees/{employeeId}/status")
    public EmployeeSummary changeStatus(@PathVariable String employeeId,
            @Valid @RequestBody EmployeeStatusRequest request) {
        return adminService.changeStatus(employeeId, request.status());
    }

    @DeleteMapping("/employees/{employeeId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteEmployee(@PathVariable String employeeId) {
        adminService.deleteEmployee(employeeId);
    }

    @GetMapping("/leaves")
    public List<LeaveResponse> leaves(@RequestParam(required = false) LeaveStatus status) {
        return adminService.leaves(status);
    }

    @PatchMapping("/leaves/{leaveId}/decision")
    public LeaveResponse decide(@AuthenticationPrincipal Jwt jwt, @PathVariable long leaveId,
            @Valid @RequestBody LeaveDecisionRequest request) {
        return adminService.decide(leaveId, jwt.getSubject(), request);
    }
}
