package com.encaixe.user;

// O que a API devolve. Nunca inclui a senha nem o hash.
public record AppUserResponse(Long id, String name, String email, Role role, Long companyId) {

    public static AppUserResponse from(AppUser user) {
        return new AppUserResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getRole(),
                user.getCompany().getId()
        );
    }

}
