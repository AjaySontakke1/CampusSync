package com.campussync.event;

public record PasswordSetupEmailEvent(
        String email,
        String token
) {
}
