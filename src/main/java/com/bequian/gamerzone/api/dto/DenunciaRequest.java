package com.bequian.gamerzone.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

// Motivo de la denuncia: solo se aceptan los valores de la lista cerrada MotivoDenuncia
public record DenunciaRequest(
        @NotBlank(message = "Indica el motivo de la denuncia")
        @Pattern(regexp = "OFENSIVO|ILEGAL|SPAM|OTRO", message = "Motivo de denuncia no válido")
        String motivo) {
}
