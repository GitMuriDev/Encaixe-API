package com.encaixe.user;

import com.encaixe.company.Company;
import com.encaixe.company.CompanyRepository;
import com.encaixe.company.CompanyService;
import com.encaixe.shared.BusinessRuleException;
import com.encaixe.shared.ResourceNotFoundException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

// Teste UNITÁRIO: regras do update, sem banco.
@ExtendWith(MockitoExtension.class)
class AppUserServiceTest {

    @Mock
    private AppUserRepository appUserRepository;

    @Mock
    private CompanyService companyService;

    @Mock
    private CompanyRepository companyRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private AppUserService appUserService;

    @Test
    @DisplayName("Deve atualizar nome e e-mail, com o e-mail em minúsculas")
    void update_withValidData_shouldReturnUpdatedUser() {
        AppUser user = newOwner();
        when(appUserRepository.findById(1L)).thenReturn(Optional.of(user));
        when(appUserRepository.existsByEmailAndIdNot("novo@email.com", 1L)).thenReturn(false);
        when(appUserRepository.save(user)).thenReturn(user);

        AppUserResponse response = appUserService.update(1L, new UpdateAppUserRequest("José", "Novo@Email.com"));

        assertEquals("José", response.name());
        assertEquals("novo@email.com", response.email());
    }

    @Test
    @DisplayName("Não deve atualizar para um e-mail que já é de outra pessoa")
    void update_withEmailInUse_shouldThrow() {
        AppUser user = newOwner();
        when(appUserRepository.findById(1L)).thenReturn(Optional.of(user));
        when(appUserRepository.existsByEmailAndIdNot("bia@email.com", 1L)).thenReturn(true);

        assertThrows(BusinessRuleException.class,
                () -> appUserService.update(1L, new UpdateAppUserRequest("Zé", "bia@email.com")));

        assertEquals("ze@email.com", user.getEmail());
    }

    @Test
    @DisplayName("Não deve atualizar usuário que não existe")
    void update_withUnknownId_shouldThrow() {
        when(appUserRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> appUserService.update(99L, new UpdateAppUserRequest("Zé", "ze@email.com")));
    }

    private AppUser newOwner() {
        Company company = new Company("Barbearia", "America/Sao_Paulo");
        return new AppUser(company, "Zé", "ze@email.com", "hash", Role.OWNER);
    }
}
