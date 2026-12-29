package com.encaixe.user;

import com.encaixe.TestcontainersConfiguration;
import com.encaixe.company.CompanyRepository;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Teste de INTEGRAÇÃO: login, da rota até o PostgreSQL, conferindo o token gerado.
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class LoginIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AppUserService appUserService;

    @Autowired
    private AppUserRepository appUserRepository;

    @Autowired
    private CompanyRepository companyRepository;

    @Autowired
    private JwtDecoder jwtDecoder;

    private AppUserResponse owner;

    @BeforeEach
    void setUp() {
        cleanDatabase();
        owner = appUserService.registerOwner(new RegisterOwnerRequest(
                "Barbearia Central", "America/Sao_Paulo", "Jose", "ze@email.com", "senha1234"));
    }

    @AfterEach
    void cleanDatabase() {
        appUserRepository.deleteAll();
        companyRepository.deleteAll();
    }

    @Test
    @DisplayName("Login certo deve devolver um token com os dados do usuário")
    void shouldReturnTokenWithUserData() throws Exception {
        Jwt jwt = jwtDecoder.decode(loginAndGetToken());

        Number companyId = jwt.getClaim("companyId");
        assertEquals(owner.id().toString(), jwt.getSubject());
        assertEquals(owner.companyId(), companyId.longValue());
        assertEquals("OWNER", jwt.getClaimAsString("role"));
        assertEquals(Duration.ofHours(1), Duration.between(jwt.getIssuedAt(), jwt.getExpiresAt()));
    }

    @Test
    @DisplayName("O token do login deve abrir as rotas protegidas")
    void shouldAccessProtectedRouteWithLoginToken() throws Exception {
        String token = loginAndGetToken();

        mockMvc.perform(get("/companies").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Login deve aceitar o e-mail com maiúsculas")
    void shouldIgnoreEmailCase() throws Exception {
        login("ZE@Email.com", "senha1234").andExpect(status().isOk());
    }

    @Test
    @DisplayName("Senha errada deve devolver 401")
    void shouldRejectWrongPassword() throws Exception {
        login("ze@email.com", "senhaErrada")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("E-mail ou senha inválidos"));
    }

    @Test
    @DisplayName("E-mail que não existe deve dar a mesma resposta da senha errada")
    void shouldNotRevealThatEmailDoesNotExist() throws Exception {
        login("ninguem@email.com", "senha1234")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("E-mail ou senha inválidos"));
    }

    @Test
    @DisplayName("Login sem senha deve devolver 400")
    void shouldRejectBlankPassword() throws Exception {
        login("ze@email.com", "").andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Token alterado deve ser recusado")
    void shouldRejectTamperedToken() throws Exception {
        String[] parts = loginAndGetToken().split("\\.");

        // Abre a parte dos dados e troca o papel, como um invasor faria.
        String data = new String(Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8);
        String changed = data.replace("OWNER", "CUSTOMER");
        assertNotEquals(data, changed);

        String fakeData = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(changed.getBytes(StandardCharsets.UTF_8));
        String fakeToken = parts[0] + "." + fakeData + "." + parts[2];

        assertThrows(JwtException.class, () -> jwtDecoder.decode(fakeToken));
    }

    private String loginAndGetToken() throws Exception {
        String body = login("ze@email.com", "senha1234")
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.token");
    }

    private ResultActions login(String email, String password) throws Exception {
        return mockMvc.perform(post("/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email": "%s", "password": "%s"}
                        """.formatted(email, password)));
    }
}
