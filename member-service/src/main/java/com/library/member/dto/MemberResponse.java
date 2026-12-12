package com.library.member.dto;

import com.library.member.model.Member;

public record MemberResponse(Long id, String firstName, String lastName, String email,
                             String phone, String address, String role, boolean active) {

    public static MemberResponse from(Member m) {
        return new MemberResponse(m.getId(), m.getFirstName(), m.getLastName(), m.getEmail(),
                m.getPhone(), m.getAddress(), m.getRole().name(), m.isActive());
    }
}
