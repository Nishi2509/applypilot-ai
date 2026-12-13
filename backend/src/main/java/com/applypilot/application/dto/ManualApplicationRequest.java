package com.applypilot.application.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ManualApplicationRequest(
    @NotBlank @Pattern(regexp = ".{1,255}") String companyName,
    @NotBlank @Pattern(regexp = ".{1,500}") String position,
    @NotBlank @Pattern(regexp = ".{1,255}") String location,
    @NotBlank @Pattern(regexp = "APPLIED|INTERVIEW|REJECTED|SUCCESS", message = "Status must be APPLIED, INTERVIEW, REJECTED, or SUCCESS") String status,
    @NotBlank @Size(max = 120) String appliedVia,
    @Email @Size(max = 320) String hrEmail,
    @Size(max = 50) String hrPhone
) {}
