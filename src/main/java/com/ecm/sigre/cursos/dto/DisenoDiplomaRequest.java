package com.ecm.sigre.cursos.dto;

import com.ecm.sigre.cursos.model.DisenoDiploma;
import jakarta.validation.constraints.NotNull;

/** Diseno que elige la administracion para los diplomas de un curso. */
public record DisenoDiplomaRequest(
        @NotNull(message = "El diseno del diploma es obligatorio") DisenoDiploma disenoDiploma) {
}
