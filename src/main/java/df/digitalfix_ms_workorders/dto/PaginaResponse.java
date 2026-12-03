package df.digitalfix_ms_workorders.dto;

import org.springframework.data.domain.Page;

import java.util.List;
import java.util.function.Function;

/**
 * Una página de un listado. Se expone este DTO y no {@code Page} de Spring Data: su JSON es un
 * detalle interno de la librería que puede cambiar entre versiones.
 *
 * @param pagina página devuelta, desde 0
 */
public record PaginaResponse<T>(
        List<T> contenido,
        int pagina,
        int tamano,
        long totalElementos,
        int totalPaginas
) {
    public static <E, T> PaginaResponse<T> de(Page<E> page, Function<? super E, ? extends T> convertir) {
        return new PaginaResponse<>(
                page.getContent().stream().<T>map(convertir).toList(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages());
    }
}
