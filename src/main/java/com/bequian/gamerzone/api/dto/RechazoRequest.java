package com.bequian.gamerzone.api.dto;

import jakarta.validation.constraints.Size;

// Motivo opcional con el que el moderador rechaza un comentario (lo verá el autor)
public record RechazoRequest(@Size(max = 200, message = "El motivo no puede superar 200 caracteres") String motivo) {
}
