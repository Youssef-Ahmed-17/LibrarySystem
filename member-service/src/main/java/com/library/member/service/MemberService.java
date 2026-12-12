package com.library.member.service;

import com.library.member.dto.*;
import com.library.member.model.*;
import com.library.member.repository.MemberRepository;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import javax.crypto.spec.SecretKeySpec;

@Service
@Transactional
public class MemberService {

    private final MemberRepository repository;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private final JwtEncoder jwtEncoder;

    public MemberService(MemberRepository repository, @Value("${jwt.secret}") String secret) {
        this.repository = repository;
        this.jwtEncoder = new NimbusJwtEncoder(
                new ImmutableSecret<>(new SecretKeySpec(secret.getBytes(), "HmacSHA256")));
    }

    public MemberResponse register(RegisterRequest request) {
        if (repository.existsByEmail(request.email())) {      // OCL: uniqueEmail
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already exists");
        }
        Member member = new Member(request.email(), passwordEncoder.encode(request.password()), Role.MEMBER);
        member.updateProfile(request.firstName(), request.lastName(), request.phone(), request.address());
        return MemberResponse.from(repository.save(member));
    }

    public LoginResponse login(LoginRequest request) {
        Member member = repository.findByEmail(request.email())
                .filter(Member::isActive)
                .filter(m -> passwordEncoder.matches(request.password(), m.getPassword()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Wrong email or password"));

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(member.getId().toString())
                .claim("role", member.getRole().name())
                .expiresAt(Instant.now().plus(2, ChronoUnit.HOURS))
                .build();
        String token = jwtEncoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
        return new LoginResponse(token, member.getId(), member.getRole().name());
    }

    public List<MemberResponse> getAll() {
        return repository.findAll().stream().map(MemberResponse::from).toList();
    }

    public MemberResponse getById(Long id) {
        return MemberResponse.from(find(id));
    }

    public MemberResponse update(Long id, ProfileRequest request) {
        Member member = find(id);
        member.updateProfile(request.firstName(), request.lastName(), request.phone(), request.address());
        return MemberResponse.from(member);   // saved automatically (@Transactional)
    }

    public void deactivate(Long id) {
        Member member = find(id);
        if (!member.isActive()) {             // OCL: isActive
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Member is already inactive");
        }
        member.deactivate();
    }

    private Member find(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Member not found"));
    }
}
