package com.applypilot.application.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ApplicationPlatformRequest(@NotBlank @Size(max = 120) String appliedVia) {}
