package com.library.member.dto;

public record LoginResponse(String token, Long memberId, String role) {
}
