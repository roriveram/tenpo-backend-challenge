package cl.tenpo.challenge.domain.history;

import java.util.List;

/**
 * Value Object — resultado paginado genérico del dominio.
 * Evita dependencia del dominio en Spring Data (Page/PageImpl).
 * La capa de aplicación lo convierte a PageResponse (DTO) en los controllers.
 *
 * @param content       lista de elementos en esta página
 * @param totalElements total de elementos en la BD (sin paginar)
 * @param page          número de página actual (base 0)
 * @param size          tamaño de página solicitado
 * @param <T>           tipo del contenido
 */
public record PageResult<T>(List<T> content, long totalElements, int page, int size) {

    /** Calcula el total de páginas dado el tamaño de página. */
    public int totalPages() {
        return size == 0 ? 0 : (int) Math.ceil((double) totalElements / size);
    }

    /** Indica si hay una página siguiente. */
    public boolean hasNext() {
        return page < totalPages() - 1;
    }

    /** Indica si es la última página. */
    public boolean isLast() {
        return !hasNext();
    }
}
