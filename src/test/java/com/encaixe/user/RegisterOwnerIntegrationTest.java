package com.encaixe.user;

import com.encaixe.TestcontainersConfiguration;
import com.encaixe.company.CompanyRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Teste de INTEGRAÇÃO: cadastro do dono, da rota até o PostgreSQL.
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class RegisterOwnerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AppUserService appUserService;

    @Autowired
    private AppUserRepository appUserRepository;

    @Autowired
    private CompanyRepository companyRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    // Usuários primeiro: a empresa não pode ser apagada enquanto tiver usuário.
    @BeforeEach
    @AfterEach
    void cleanDatabase() {
        appUserRepository.deleteAll();
        companyRepository.deleteAll();
    }

    @Test
    @DisplayName("Deve cadastrar empresa e dono juntos, sem devolver a senha")
    void shouldRegisterOwnerAndCompany() throws Exception {
        register("America/Sao_Paulo", "ze@email.com", "senha1234")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("OWNER"))
                .andExpect(jsonPath("$.companyId").isNumber())
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist());

        assertEquals(1, companyRepository.count());
        assertEquals(1, appUserRepository.count());
    }

    @Test
    @DisplayName("Deve gravar o hash, nunca a senha digitada")
    void shouldStoreOnlyThePasswordHash() throws Exception {
        register("America/Sao_Paulo", "ze@email.com", "senha1234")
                .andExpect(status().isCreated());

        AppUser saved = appUserRepository.findAll().getFirst();
        assertNotEquals("senha1234", saved.getPasswordHash());
        assertTrue(passwordEncoder.matches("senha1234", saved.getPasswordHash()));
    }

    @Test
    @DisplayName("Não deve aceitar e-mail repetido, mesmo mudando maiúsculas")
    void shouldRejectDuplicatedEmail() throws Exception {
        register("America/Sao_Paulo", "ze@email.com", "senha1234")
                .andExpect(status().isCreated());

        register("America/Sao_Paulo", "ZE@Email.com", "outraSenha")
                .andExpect(status().isBadRequest());

        assertEquals(1, companyRepository.count());
        assertEquals(1, appUserRepository.count());
    }

    @Test
    @DisplayName("Não deve aceitar senha curta")
    void shouldRejectShortPassword() throws Exception {
        register("America/Sao_Paulo", "ze@email.com", "123")
                .andExpect(status().isBadRequest());

        assertEquals(0, companyRepository.count());
    }

    @Test
    @DisplayName("Não deve aceitar fuso horário inválido")
    void shouldRejectInvalidTimezone() throws Exception {
        register("Banana/Sao_Paulo", "ze@email.com", "senha1234")
                .andExpect(status().isBadRequest());

        assertEquals(0, appUserRepository.count());
    }

    @Test
    @DisplayName("Se o usuário falhar, a empresa criada antes deve ser desfeita")
    void shouldRollbackCompanyWhenUserFails() {
        // Chamando o service direto, o @Valid não roda. O nome nulo só falha ao gravar o usuário.
        RegisterOwnerRequest request = new RegisterOwnerRequest(
                "Barbearia", "America/Sao_Paulo", null, "ze@email.com", "senha1234");

        assertThrows(DataIntegrityViolationException.class, () -> appUserService.registerOwner(request));

        assertEquals(0, companyRepository.count());
    }

    private ResultActions register(String timezone, String email, String password) throws Exception {
        return mockMvc.perform(post("/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "companyName": "Barbearia Central",
                          "timezone": "%s",
                          "name": "Jose",
                          "email": "%s",
                          "password": "%s"
                        }
                        """.formatted(timezone, email, password)));
    }
}
