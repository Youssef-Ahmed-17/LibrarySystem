package com.library.loan.config;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import feign.RequestInterceptor;
import java.time.Instant;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;

// every call to another service carries a short token with the role SERVICE
@Configuration
public class FeignConfig {

    @Bean
    RequestInterceptor serviceToken(@Value("${jwt.secret}") String secret) {
        JwtEncoder encoder = new NimbusJwtEncoder(
                new ImmutableSecret<>(new SecretKeySpec(secret.getBytes(), "HmacSHA256")));
        return request -> {
            JwtClaimsSet claims = JwtClaimsSet.builder()
                    .subject("loan-service")
                    .claim("role", "SERVICE")
                    .expiresAt(Instant.now().plusSeconds(60))
                    .build();
            String token = encoder.encode(JwtEncoderParameters.from(
                    JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
            request.header("Authorization", "Bearer " + token);
        };
    }
}
