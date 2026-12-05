package com.empback.leavemanagement.dto;

import com.empback.leavemanagement.entity.RequestType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record LeaveSubmissionRequest(
        @NotNull LocalDate startDate,
        @NotNull LocalDate endDate,
        @NotNull @Positive Double durationDays,
        @NotNull RequestType requestType,
        @NotBlank @Size(max = 2000) String reason) {
}
