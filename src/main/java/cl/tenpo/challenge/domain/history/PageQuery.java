package cl.tenpo.challenge.domain.history;

/**
 * Value Object — parámetros de paginación para consulta del historial (CH-F3).
 * Encapsula page, size y sort para pasarlos entre capas sin depender de Spring Data.
 *
 * @param page   número de página (base 0)
 * @param size   cantidad de elementos por página
 * @param sortBy campo por el que se ordena (ej: "occurredAt")
 * @param sortDesc true = orden descendente (más reciente primero)
 */
public record PageQuery(int page, int size, String sortBy, boolean sortDesc) {

    /** Valores por defecto: página 0, 20 elementos, ordenado por fecha descendente. */
    public static final int DEFAULT_SIZE = 20;
    public static final int MAX_SIZE = 100;
    public static final String DEFAULT_SORT = "occurredAt";

    public PageQuery {
        if (page < 0) throw new IllegalArgumentException("La página no puede ser negativa");
        if (size < 1 || size > MAX_SIZE) {
            throw new IllegalArgumentException("El tamaño debe estar entre 1 y " + MAX_SIZE);
        }
        if (sortBy == null || sortBy.isBlank()) {
            sortBy = DEFAULT_SORT;
        }
    }

    public int offset() {
        return page * size;
    }
}
