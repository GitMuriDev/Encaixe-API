package com.encaixe.company;

import org.springframework.data.jpa.repository.JpaRepository;

// O Spring cria a implementação: save, findById, findAll...
public interface CompanyRepository extends JpaRepository<Company, Long> {
}
