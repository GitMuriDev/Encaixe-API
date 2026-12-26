package com.encaixe.company;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// O que o cliente envia. Não tem id, porque quem gera é o banco.
public record CreateCompanyRequest(

        @NotBlank(message = "O nome é obrigatório")
        @Size(max = 100, message = "O nome deve ter no máximo 100 caracteres")
        String name,

        @NotBlank(message = "O fuso horário é obrigatório")
        @Size(max = 50, message = "O fuso horário deve ter no máximo 50 caracteres")
        String timezone
) {
}
