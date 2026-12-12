package com.library.member.config;

import com.library.member.model.*;
import com.library.member.repository.MemberRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

// creates one ADMIN and one LIBRARIAN on the first run
@Configuration
public class DataSeeder {

    @Bean
    CommandLineRunner seed(MemberRepository repository) {
        return args -> {
            add(repository, "admin@library.com", "admin12345", Role.ADMIN);
            add(repository, "librarian@library.com", "librarian123", Role.LIBRARIAN);
        };
    }

    private void add(MemberRepository repository, String email, String password, Role role) {
        if (!repository.existsByEmail(email)) {
            Member member = new Member(email, new BCryptPasswordEncoder().encode(password), role);
            member.updateProfile(role.name(), "User", "01000000000", "Library");
            repository.save(member);
        }
    }
}
