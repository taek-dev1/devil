package com.example.devil.auth.dto;

public record AuthMeResponse(
        boolean authenticated,
        Long memberId,
        String name,
        String profileImageUrl
) {
}