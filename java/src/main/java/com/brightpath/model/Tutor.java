package com.brightpath.model;

public record Tutor(
        int tutorId,
        String fullName,
        String email,
        boolean active
) {
}
