package com.encaixe.user;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AppUserRepository extends JpaRepository<AppUser, Long> {

    boolean existsByEmail(String email);

    // Existe OUTRO usuário (id diferente) com este e-mail?
    boolean existsByEmailAndIdNot(String email, Long id);

    Optional<AppUser> findByEmail(String email);
}
