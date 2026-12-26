package com.encaixe.company;

import com.encaixe.shared.BusinessRuleException;
import com.encaixe.shared.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.ZoneId;

// Onde ficam as regras de negócio.
@Service
public class CompanyService {

    private final CompanyRepository companyRepository;

    public CompanyService(CompanyRepository companyRepository) {
        this.companyRepository = companyRepository;
    }

    @Transactional
    public CompanyResponse create(CreateCompanyRequest request) {
        validateTimezone(request.timezone());

        Company company = new Company(request.name(), request.timezone());
        return CompanyResponse.from(companyRepository.save(company));
    }

    @Transactional(readOnly = true)
    public CompanyResponse findById(Long id) {
        return companyRepository.findById(id)
                .map(CompanyResponse::from)
                .orElseThrow(() -> new ResourceNotFoundException("Empresa não encontrada. ID: " + id));
    }

    // O Java já conhece todos os fusos válidos, como "America/Sao_Paulo".
    private void validateTimezone(String timezone) {
        if (!ZoneId.getAvailableZoneIds().contains(timezone)) {
            throw new BusinessRuleException("Fuso horário inválido: " + timezone);
        }
    }
}
