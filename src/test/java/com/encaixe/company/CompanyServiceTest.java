package com.encaixe.company;

import com.encaixe.shared.BusinessRuleException;
import com.encaixe.shared.ResourceNotFoundException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

// Teste UNITÁRIO: só as regras do service. O repository é falso (mock), então não usa banco.
@ExtendWith(MockitoExtension.class)
class CompanyServiceTest {

    @Mock
    private CompanyRepository companyRepository;

    @InjectMocks
    private CompanyService companyService;

    @Test
    @DisplayName("Não deve cadastrar empresa com fuso horário inválido")
    void create_withInvalidTimezone_shouldThrow() {
        CreateCompanyRequest request = new CreateCompanyRequest("Barbearia", "Banana/Sao_Paulo");

        assertThrows(BusinessRuleException.class, () -> companyService.create(request));

        // Garante que nada chegou perto do banco.
        verifyNoInteractions(companyRepository);
    }

    @Test
    @DisplayName("Não deve atualizar empresa com fuso horário inválido")
    void update_withInvalidTimezone_shouldThrow() {
        CreateCompanyRequest request = new CreateCompanyRequest("Barbearia", "Banana/Sao_Paulo");

        assertThrows(BusinessRuleException.class, () -> companyService.update(1L, request));

        verifyNoInteractions(companyRepository);
    }

    @Test
    @DisplayName("Não deve atualizar empresa que não existe")
    void update_withUnknownId_shouldThrow() {
        CreateCompanyRequest request = new CreateCompanyRequest("Barbearia", "America/Sao_Paulo");
        when(companyRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> companyService.update(99L, request));
    }

    @Test
    @DisplayName("Deve atualizar nome e fuso horário")
    void update_withValidData_shouldReturnUpdatedCompany() {
        // Arrange (preparar)
        Company company = new Company("Nome antigo", "America/Sao_Paulo");
        CreateCompanyRequest request = new CreateCompanyRequest("Nome novo", "America/Manaus");
        when(companyRepository.findById(1L)).thenReturn(Optional.of(company));
        when(companyRepository.save(company)).thenReturn(company);

        // Act (executar)
        CompanyResponse response = companyService.update(1L, request);

        // Assert (conferir)
        assertEquals("Nome novo", response.name());
        assertEquals("America/Manaus", response.timezone());
    }
}
