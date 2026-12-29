package com.encaixe.shared;

import com.encaixe.TestcontainersConfiguration;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.Duration;
import java.time.Instant;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Testa o PORTEIRO (SecurityConfig): quem entra e quem fica de fora.
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class SecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtEncoder jwtEncoder;

    @Test
    @DisplayName("Sem token deve devolver 401")
    void shouldRejectRequestWithoutToken() throws Exception {
        mockMvc.perform(get("/companies")).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Token inventado deve devolver 401")
    void shouldRejectInventedToken() throws Exception {
        getCompaniesWith("isto.nao.existe").andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Token vencido deve devolver 401")
    void shouldRejectExpiredToken() throws Exception {
        Instant twoHoursAgo = Instant.now().minus(Duration.ofHours(2));

        getCompaniesWith(createToken(jwtEncoder, twoHoursAgo)).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Token assinado com outra chave deve devolver 401")
    void shouldRejectTokenSignedWithAnotherKey() throws Exception {
        JwtEncoder intruder = new JwtConfig("chave-de-um-invasor-que-nao-e-a-do-encaixe").jwtEncoder();

        getCompaniesWith(createToken(intruder, Instant.now())).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Token válido deve passar")
    void shouldAcceptValidToken() throws Exception {
        getCompaniesWith(createToken(jwtEncoder, Instant.now())).andExpect(status().isOk());
    }

    private ResultActions getCompaniesWith(String token) throws Exception {
        return mockMvc.perform(get("/companies").header("Authorization", "Bearer " + token));
    }

    // Token que vale por 1 hora, contada a partir de issuedAt.
    private String createToken(JwtEncoder encoder, Instant issuedAt) {
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject("1")
                .claim("companyId", 1L)
                .claim("role", "OWNER")
                .issuedAt(issuedAt)
                .expiresAt(issuedAt.plus(Duration.ofHours(1)))
                .build();

        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }
}
