package com.encaixe.company;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

// Representa uma linha da tabela "company".
@Entity
@Table(name = "company")
public class Company {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, length = 50)
    private String timezone;

    // Exigido pelo JPA. Nosso código usa sempre o construtor de baixo.
    protected Company() {
    }

    public Company(String name, String timezone) {
        this.name = name;
        this.timezone = timezone;
    }

    // Altera os dados de uma empresa que já existe.
    public void update(String name, String timezone) {
        this.name = name;
        this.timezone = timezone;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getTimezone() {
        return timezone;
    }
}
