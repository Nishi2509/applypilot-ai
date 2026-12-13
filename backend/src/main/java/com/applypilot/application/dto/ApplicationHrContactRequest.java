package com.applypilot.application.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

public record ApplicationHrContactRequest(@Email @Size(max = 320) String hrEmail, @Size(max = 50) String hrPhone) {}
