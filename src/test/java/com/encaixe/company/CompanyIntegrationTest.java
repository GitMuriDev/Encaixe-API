package com.encaixe.company;

import com.encaixe.TestcontainersConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Teste de INTEGRAÇÃO: rota, validação, service e um PostgreSQL de verdade, criado só para o teste.
// O MockMvc faz o papel do Postman.
// O .with(owner()) simula um dono que já fez login. O porteiro em si é testado no SecurityIntegrationTest.
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class CompanyIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CompanyRepository companyRepository;

    // Cada teste começa com a tabela vazia, para um não atrapalhar o outro.
    @BeforeEach
    void cleanDatabase() {
        companyRepository.deleteAll();
    }

    @Test
    @DisplayName("POST deve cadastrar a empresa, e o GET deve encontrá-la")
    void shouldCreateAndFindCompany() throws Exception {
        String location = mockMvc.perform(post("/companies").with(owner())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Barbearia Central", "timezone": "America/Sao_Paulo"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andReturn().getResponse().getHeader("Location");

        mockMvc.perform(get(location).with(owner()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Barbearia Central"))
                .andExpect(jsonPath("$.timezone").value("America/Sao_Paulo"));
    }

    @Test
    @DisplayName("POST com nome vazio deve devolver 400")
    void shouldRejectBlankName() throws Exception {
        mockMvc.perform(post("/companies").with(owner())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "", "timezone": "America/Sao_Paulo"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors").isNotEmpty());

        assertEquals(0, companyRepository.count());
    }

    @Test
    @DisplayName("POST com fuso horário inválido deve devolver 400")
    void shouldRejectInvalidTimezone() throws Exception {
        mockMvc.perform(post("/companies").with(owner())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Barbearia Central", "timezone": "Banana/Sao_Paulo"}
                                """))
                .andExpect(status().isBadRequest());

        assertEquals(0, companyRepository.count());
    }

    @Test
    @DisplayName("GET de empresa que não existe deve devolver 404")
    void shouldReturnNotFound() throws Exception {
        mockMvc.perform(get("/companies/{id}", 999999).with(owner()))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("GET sem ID deve listar todas as empresas")
    void shouldListCompanies() throws Exception {
        companyRepository.save(new Company("Empresa A", "America/Sao_Paulo"));
        companyRepository.save(new Company("Empresa B", "America/Manaus"));

        mockMvc.perform(get("/companies").with(owner()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    @DisplayName("PUT deve gravar os novos dados no banco")
    void shouldUpdateCompany() throws Exception {
        Long id = companyRepository.save(new Company("Nome antigo", "America/Sao_Paulo")).getId();

        mockMvc.perform(put("/companies/{id}", id).with(owner())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Nome novo", "timezone": "America/Manaus"}
                                """))
                .andExpect(status().isOk());

        // Busca de novo, para provar que foi gravado.
        Company saved = companyRepository.findById(id).orElseThrow();
        assertEquals("Nome novo", saved.getName());
        assertEquals("America/Manaus", saved.getTimezone());
    }

    @Test
    @DisplayName("PUT com fuso horário inválido deve devolver 400 e não alterar nada")
    void shouldNotUpdateWithInvalidTimezone() throws Exception {
        Long id = companyRepository.save(new Company("Nome antigo", "America/Sao_Paulo")).getId();

        mockMvc.perform(put("/companies/{id}", id).with(owner())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Nome novo", "timezone": "Banana/Sao_Paulo"}
                                """))
                .andExpect(status().isBadRequest());

        Company saved = companyRepository.findById(id).orElseThrow();
        assertEquals("Nome antigo", saved.getName());
        assertEquals("America/Sao_Paulo", saved.getTimezone());
    }

    private static JwtRequestPostProcessor owner() {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_OWNER"));
    }
}
