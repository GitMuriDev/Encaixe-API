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
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Teste de INTEGRAÇÃO: o Zé (dono) cadastra a Bia (profissional).
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class CreateProfessionalIntegrationTest {

    private static final String BIA = """
            {"name": "Bia", "email": "bia@email.com", "password": "senhaDaBia"}
            """;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AppUserService appUserService;

    @Autowired
    private AppUserRepository appUserRepository;

    @Autowired
    private CompanyRepository companyRepository;

    private AppUserResponse owner;
    private String ownerToken;

    @BeforeEach
    void setUp() throws Exception {
        cleanDatabase();
        owner = appUserService.registerOwner(new RegisterOwnerRequest(
                "Barbearia Central", "America/Sao_Paulo", "Jose", "ze@email.com", "senha1234"));
        ownerToken = login("ze@email.com", "senha1234");
    }

    @AfterEach
    void cleanDatabase() {
        appUserRepository.deleteAll();
        companyRepository.deleteAll();
    }

    @Test
    @DisplayName("Dono cadastra profissional na própria empresa, e ela consegue entrar")
    void shouldCreateProfessionalInOwnerCompany() throws Exception {
        createProfessional(ownerToken, BIA)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Bia"))
                .andExpect(jsonPath("$.role").value("PROFESSIONAL"))
                .andExpect(jsonPath("$.companyId").value(owner.companyId()));

        login("bia@email.com", "senhaDaBia");
    }

    @Test
    @DisplayName("Empresa e papel enviados no JSON devem ser ignorados")
    void shouldIgnoreCompanyAndRoleFromJson() throws Exception {
        createProfessional(ownerToken, """
                {"name": "Bia", "email": "bia@email.com", "password": "senhaDaBia",
                 "companyId": 999999, "role": "OWNER"}
                """)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("PROFESSIONAL"))
                .andExpect(jsonPath("$.companyId").value(owner.companyId()));
    }

    @Test
    @DisplayName("Profissional não pode cadastrar outro profissional: 403")
    void shouldForbidProfessionalFromCreatingProfessional() throws Exception {
        createProfessional(ownerToken, BIA).andExpect(status().isCreated());
        String biaToken = login("bia@email.com", "senhaDaBia");

        createProfessional(biaToken, """
                {"name": "Leo", "email": "leo@email.com", "password": "senhaDoLeo"}
                """)
                .andExpect(status().isForbidden());

        assertEquals(2, appUserRepository.count());
    }

    @Test
    @DisplayName("E-mail repetido deve devolver 400")
    void shouldRejectDuplicatedEmail() throws Exception {
        createProfessional(ownerToken, """
                {"name": "Bia", "email": "ZE@email.com", "password": "senhaDaBia"}
                """)
                .andExpect(status().isBadRequest());

        assertEquals(1, appUserRepository.count());
    }

    @Test
    @DisplayName("Nome vazio, e-mail inválido e senha curta devem devolver 400")
    void shouldRejectInvalidData() throws Exception {
        createProfessional(ownerToken, """
                {"name": "", "email": "isso-nao-e-email", "password": "123"}
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.length()").value(3));

        assertEquals(1, appUserRepository.count());
    }

    private ResultActions createProfessional(String token, String json) throws Exception {
        return mockMvc.perform(post("/users/professionals")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));
    }

    private String login(String email, String password) throws Exception {
        String body = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "%s", "password": "%s"}
                                """.formatted(email, password)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.token");
    }
}
