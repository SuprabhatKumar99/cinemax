package com.cinemax.auth_service.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateStaffRequest(
    @NotBlank @Size(min = 2, max = 50)
    String name,

    @Size(min = 10, max = 15)
    String phone,

    Boolean enabled
) {}
