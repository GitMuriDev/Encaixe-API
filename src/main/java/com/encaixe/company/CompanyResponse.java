package com.encaixe.company;

// O que a API devolve.
public record CompanyResponse(Long id, String name, String timezone) {

    public static CompanyResponse from(Company company) {
        return new CompanyResponse(company.getId(), company.getName(), company.getTimezone());
    }
}
