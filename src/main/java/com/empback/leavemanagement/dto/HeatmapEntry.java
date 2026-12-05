package com.empback.leavemanagement.dto;

import com.empback.leavemanagement.entity.LeaveStatus;
import com.empback.leavemanagement.entity.RequestType;
import java.time.LocalDate;

public record HeatmapEntry(LocalDate date, double durationDays, LeaveStatus status, RequestType requestType) {
}
