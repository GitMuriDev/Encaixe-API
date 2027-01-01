package com.encaixe.user;

import com.encaixe.TestcontainersConfiguration;
import com.encaixe.company.Company;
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

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class CreateCustomerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AppUserRepository appUserRepository;

    @Autowired
    private CompanyRepository companyRepository;

    private Long companyId;

    @BeforeEach
    void setUp() {
        cleanDatabase();
        companyId = companyRepository.save(new Company("Barbearia", "America/Sao_Paulo")).getId();
    }

    @AfterEach
    void cleanDatabase() {
        appUserRepository.deleteAll();
        companyRepository.deleteAll();
    }

    @Test
    @DisplayName("Cliente se cadastra na empresa escolhida e consegue entrar")
    void shouldRegisterCustomer() throws Exception {
        register(companyId, "ana@email.com")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("CUSTOMER"))
                .andExpect(jsonPath("$.companyId").value(companyId));

        login("ana@email.com");
    }

    @Test
    @DisplayName("Papel enviado no JSON deve ser ignorado")
    void shouldIgnoreRoleFromJson() throws Exception {
        send("/auth/register/customer", """
                {"companyId": %d, "name": "Ana", "email": "ana@email.com",
                 "password": "senha1234", "role": "OWNER"}
                """.formatted(companyId))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("CUSTOMER"));
    }

    @Test
    @DisplayName("Empresa que não existe deve devolver 404")
    void shouldRejectUnknownCompany() throws Exception {
        register(999999L, "ana@email.com").andExpect(status().isNotFound());

        assertEquals(0, appUserRepository.count());
    }

    @Test
    @DisplayName("E-mail repetido deve devolver 400")
    void shouldRejectDuplicatedEmail() throws Exception {
        register(companyId, "ana@email.com").andExpect(status().isCreated());
        register(companyId, "ANA@email.com").andExpect(status().isBadRequest());

        assertEquals(1, appUserRepository.count());
    }

    @Test
    @DisplayName("Dados inválidos devem devolver 400")
    void shouldRejectInvalidData() throws Exception {
        send("/auth/register/customer", """
                {"name": "", "email": "errado", "password": "123"}
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.length()").value(4));
    }

    @Test
    @DisplayName("Cliente não pode cadastrar profissional: 403")
    void shouldForbidCustomerFromCreatingProfessional() throws Exception {
        register(companyId, "ana@email.com").andExpect(status().isCreated());

        mockMvc.perform(post("/users/professionals")
                        .header("Authorization", "Bearer " + login("ana@email.com"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Leo", "email": "leo@email.com", "password": "senha1234"}
                                """))
                .andExpect(status().isForbidden());
    }

    private ResultActions register(Long company, String email) throws Exception {
        return send("/auth/register/customer", """
                {"companyId": %d, "name": "Ana", "email": "%s", "password": "senha1234"}
                """.formatted(company, email));
    }

    private String login(String email) throws Exception {
        String body = send("/auth/login", """
                {"email": "%s", "password": "senha1234"}
                """.formatted(email))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.token");
    }

    private ResultActions send(String url, String json) throws Exception {
        return mockMvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(json));
    }
}