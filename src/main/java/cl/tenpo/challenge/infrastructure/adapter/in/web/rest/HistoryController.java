package cl.tenpo.challenge.infrastructure.adapter.in.web.rest;

import cl.tenpo.challenge.domain.history.PageQuery;
import cl.tenpo.challenge.domain.history.port.in.QueryHistoryUseCase;
import cl.tenpo.challenge.infrastructure.adapter.in.web.rest.dto.CallRecordResponse;
import cl.tenpo.challenge.infrastructure.adapter.in.web.rest.dto.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

/**
 * Adaptador de entrada — expone el endpoint de historial paginado (CH-F3).
 */
@RestController
@RequestMapping("/api/v1/history")
@Tag(name = "Historial", description = "Consulta paginada del historial de llamadas al API")
public class HistoryController {

    private final QueryHistoryUseCase queryHistoryUseCase;

    public HistoryController(QueryHistoryUseCase queryHistoryUseCase) {
        this.queryHistoryUseCase = queryHistoryUseCase;
    }

    @GetMapping
    @Operation(
            summary = "Consultar historial de llamadas",
            description = "Retorna la lista paginada de todas las llamadas realizadas al API, " +
                    "ordenadas por fecha descendente (más reciente primero)."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Historial obtenido exitosamente"),
            @ApiResponse(responseCode = "400", description = "Parámetros de paginación inválidos"),
            @ApiResponse(responseCode = "429", description = "Límite de 3 RPM excedido")
    })
    public Mono<ResponseEntity<PageResponse<CallRecordResponse>>> getHistory(
            @Parameter(description = "Número de página (base 0)", example = "0")
            @RequestParam(defaultValue = "0") int page,

            @Parameter(description = "Tamaño de página (máx 100)", example = "20")
            @RequestParam(defaultValue = "20") int size,

            @Parameter(description = "Campo de ordenación", example = "occurredAt")
            @RequestParam(defaultValue = "occurredAt") String sortBy,

            @Parameter(description = "Orden descendente")
            @RequestParam(defaultValue = "true") boolean sortDesc
    ) {
        PageQuery query = new PageQuery(page, size, sortBy, sortDesc);
        return queryHistoryUseCase.query(query)
                .map(pageResult -> PageResponse.from(pageResult, CallRecordResponse::from))
                .map(ResponseEntity::ok);
    }
}
