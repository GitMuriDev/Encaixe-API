package com.encaixe.user;

import com.encaixe.company.Company;
import com.encaixe.company.CompanyRepository;
import com.encaixe.company.CompanyResponse;
import com.encaixe.company.CompanyService;
import com.encaixe.company.CreateCompanyRequest;
import com.encaixe.shared.BusinessRuleException;
import com.encaixe.shared.ResourceNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
public class AppUserService {

    private final AppUserRepository appUserRepository;
    private final CompanyService companyService;
    private final CompanyRepository companyRepository;
    private final PasswordEncoder passwordEncoder;

    public AppUserService(AppUserRepository appUserRepository,
                          CompanyService companyService,
                          CompanyRepository companyRepository,
                          PasswordEncoder passwordEncoder) {
        this.appUserRepository = appUserRepository;
        this.companyService = companyService;
        this.companyRepository = companyRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // Cria a empresa e o dono juntos: ou grava os dois, ou não grava nenhum.
    @Transactional
    public AppUserResponse registerOwner(RegisterOwnerRequest request) {
        // "Ze@Email.com" e "ze@email.com" são a mesma pessoa.
        String email = request.email().toLowerCase(Locale.ROOT);

        if (appUserRepository.existsByEmail(email)) {
            throw new BusinessRuleException("E-mail já cadastrado");
        }

        // Reaproveita o cadastro de empresa, que já valida o fuso horário.
        CompanyResponse createdCompany = companyService.create(
                new CreateCompanyRequest(request.companyName(), request.timezone()));
        Company company = companyRepository.getReferenceById(createdCompany.id());

        String passwordHash = passwordEncoder.encode(request.password());

        AppUser owner = new AppUser(company, request.name(), email, passwordHash, Role.OWNER);
        return AppUserResponse.from(appUserRepository.save(owner));
    }

    @Transactional(readOnly = true)
    public List<AppUserResponse> read() {
        return appUserRepository.findAll().stream().map(AppUserResponse::from).toList();
    }

    @Transactional
    public AppUserResponse update(Long id, UpdateAppUserRequest request) {
        AppUser user = appUserRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado. ID: " + id));

        String email = request.email().toLowerCase(Locale.ROOT);

        // O próprio usuário pode manter o e-mail dele.
        if (appUserRepository.existsByEmailAndIdNot(email, id)) {
            throw new BusinessRuleException("E-mail já cadastrado");
        }

        user.update(request.name(), email);
        return AppUserResponse.from(appUserRepository.save(user));
    }

    // A empresa vem do token do dono, nunca do que foi enviado no JSON.
    @Transactional
    public AppUserResponse createProfessional(Long companyId, CreateProfessionalRequest request) {
        String email = request.email().toLowerCase(Locale.ROOT);

        if (appUserRepository.existsByEmail(email)) {
            throw new BusinessRuleException("E-mail já cadastrado");
        }

        Company company = companyRepository.getReferenceById(companyId);
        String passwordHash = passwordEncoder.encode(request.password());

        AppUser professional = new AppUser(company, request.name(), email, passwordHash, Role.PROFESSIONAL);
        return AppUserResponse.from(appUserRepository.save(professional));
    }

    @Transactional
    public AppUserResponse createCustomer(CreateCustomerRequest request) {
        String email = request.email().toLowerCase(Locale.ROOT);

        if (appUserRepository.existsByEmail(email)) {
            throw new BusinessRuleException("E-mail já cadastrado");
        }

        Company company = companyRepository.findById(request.companyId())
                .orElseThrow(() -> new ResourceNotFoundException("Empresa não encontrada. ID: " + request.companyId()));
        String passwordHash = passwordEncoder.encode(request.password());

        AppUser customer = new AppUser(company, request.name(), email, passwordHash, Role.CUSTOMER);
        return AppUserResponse.from(appUserRepository.save(customer));
    }
}
