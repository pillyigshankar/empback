package com.empback.leavemanagement.controller;

import com.empback.leavemanagement.dto.EmployeeDashboardResponse;
import com.empback.leavemanagement.dto.HeatmapEntry;
import com.empback.leavemanagement.dto.LeaveResponse;
import com.empback.leavemanagement.dto.LeaveSubmissionRequest;
import com.empback.leavemanagement.service.EmployeeService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/employee")
public class EmployeeController {
    private final EmployeeService employeeService;

    public EmployeeController(EmployeeService employeeService) { this.employeeService = employeeService; }

    @GetMapping("/dashboard")
    public EmployeeDashboardResponse dashboard(@AuthenticationPrincipal Jwt jwt,
            @RequestParam int year, @RequestParam int month) {
        return employeeService.dashboard(jwt.getSubject(), year, month);
    }

    @GetMapping("/heatmap")
    public List<HeatmapEntry> heatmap(@AuthenticationPrincipal Jwt jwt,
            @RequestParam int year, @RequestParam int month) {
        return employeeService.heatmap(jwt.getSubject(), year, month);
    }

    @PostMapping("/leaves")
    public LeaveResponse submit(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody LeaveSubmissionRequest request) {
        return employeeService.submit(jwt.getSubject(), request);
    }

    @GetMapping("/leaves")
    public List<LeaveResponse> leaves(@AuthenticationPrincipal Jwt jwt) {
        return employeeService.getLeaves(jwt.getSubject());
    }
}
