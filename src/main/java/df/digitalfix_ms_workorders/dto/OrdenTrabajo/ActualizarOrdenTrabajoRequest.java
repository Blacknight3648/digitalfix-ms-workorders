package df.digitalfix_ms_workorders.dto.OrdenTrabajo;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

// Body de PUT /api/ordenes-trabajo/{id}. El cliente (nombre/RUT) no se cambia: si está mal, debe hacerse una nueva OT.
public record ActualizarOrdenTrabajoRequest(

        @Size(max = 1000, message = "Las observaciones no pueden exceder 1000 caracteres")
        String observaciones,

        @Email(message = "El correo del cliente no tiene un formato válido")
        @Size(max = 254, message = "El correo no puede exceder 254 caracteres")
        String emailCliente,

        @Size(max = 150, message = "La dirección no puede exceder 150 caracteres")
        String direccionTexto,

        Long idComuna,

        @Size(max = 20, message = "El teléfono no puede exceder 20 caracteres")
        String telefonoCliente
) {
}
