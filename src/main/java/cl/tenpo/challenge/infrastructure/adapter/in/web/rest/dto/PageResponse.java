package cl.tenpo.challenge.infrastructure.adapter.in.web.rest.dto;

import cl.tenpo.challenge.domain.history.PageResult;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;
import java.util.function.Function;

/**
 * DTO de respuesta paginada genérica — envuelve el contenido con metadatos de paginación.
 * Evita exponer Spring Data PageImpl al cliente API.
 *
 * @param <T> tipo del contenido de la página
 */
@Schema(description = "Respuesta paginada")
public record PageResponse<T>(

        @Schema(description = "Elementos de la página actual")
        List<T> content,

        @Schema(description = "Número de página actual (base 0)", example = "0")
        int page,

        @Schema(description = "Tamaño de página", example = "20")
        int size,

        @Schema(description = "Total de elementos en la base de datos", example = "42")
        long totalElements,

        @Schema(description = "Total de páginas", example = "3")
        int totalPages,

        @Schema(description = "¿Hay página siguiente?")
        boolean hasNext,

        @Schema(description = "¿Es la última página?")
        boolean last
) {
    /**
     * Factory method — convierte PageResult de dominio a PageResponse de API.
     * El mapper convierte cada elemento T del dominio a R del DTO.
     */
    public static <T, R> PageResponse<R> from(PageResult<T> pageResult, Function<T, R> mapper) {
        return new PageResponse<>(
                pageResult.content().stream().map(mapper).toList(),
                pageResult.page(),
                pageResult.size(),
                pageResult.totalElements(),
                pageResult.totalPages(),
                pageResult.hasNext(),
                pageResult.isLast()
        );
    }
}
