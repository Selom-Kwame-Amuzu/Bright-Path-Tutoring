package com.brightpath.model;

import java.time.OffsetDateTime;

public record Student(
        int studentId,
        String fullName,
        boolean active,
        OffsetDateTime createdAt
) {
}
