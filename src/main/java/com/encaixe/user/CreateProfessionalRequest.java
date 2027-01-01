package com.encaixe.user;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// O que o dono envia para cadastrar um profissional.
// Não tem "role" nem "companyId": o papel é fixo e a empresa vem do token.
public record CreateProfessionalRequest(

        @NotBlank(message = "O nome é obrigatório")
        @Size(max = 100, message = "O nome deve ter no máximo 100 caracteres")
        String name,

        @NotBlank(message = "O e-mail é obrigatório")
        @Email(message = "O e-mail é inválido")
        @Size(max = 255, message = "O e-mail deve ter no máximo 255 caracteres")
        String email,

        // 72 é o limite do BCrypt.
        @NotBlank(message = "A senha é obrigatória")
        @Size(min = 8, max = 72, message = "A senha deve ter entre 8 e 72 caracteres")
        String password
) {

    // O toString padrão do record mostraria a senha no log.
    @Override
    public String toString() {
        return "CreateProfessionalRequest[email=" + email + "]";
    }
}
