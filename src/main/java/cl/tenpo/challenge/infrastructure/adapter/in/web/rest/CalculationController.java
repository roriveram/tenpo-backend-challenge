package cl.tenpo.challenge.infrastructure.adapter.in.web.rest;

import cl.tenpo.challenge.domain.calculation.port.in.CalculateUseCase;
import cl.tenpo.challenge.infrastructure.adapter.in.web.rest.dto.CalculationRequest;
import cl.tenpo.challenge.infrastructure.adapter.in.web.rest.dto.CalculationResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

/**
 * Adaptador de entrada — expone el endpoint de cálculo dinámico (CH-F1).
 * Sólo transforma HTTP request/response; la lógica está en CalculateUseCase.
 */
@RestController
@RequestMapping("/api/v1/calculations")
@Tag(name = "Cálculo", description = "Endpoint para cálculo con porcentaje dinámico")
public class CalculationController {

    private final CalculateUseCase calculateUseCase;

    public CalculationController(CalculateUseCase calculateUseCase) {
        this.calculateUseCase = calculateUseCase;
    }

    @PostMapping
    @Operation(
            summary = "Calcular (num1 + num2) + porcentaje dinámico",
            description = "Suma num1 y num2, luego aplica un porcentaje obtenido de un servicio externo. " +
                    "Si el servicio externo falla, se reintenta hasta 3 veces y luego se usa el último valor cacheado."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Cálculo exitoso"),
            @ApiResponse(responseCode = "400", description = "Parámetros inválidos",
                    content = @Content(schema = @Schema(implementation = Object.class))),
            @ApiResponse(responseCode = "429", description = "Límite de 3 RPM excedido",
                    content = @Content(schema = @Schema(implementation = Object.class))),
            @ApiResponse(responseCode = "503", description = "Servicio de porcentaje no disponible",
                    content = @Content(schema = @Schema(implementation = Object.class)))
    })
    public Mono<ResponseEntity<CalculationResponse>> calculate(
            @Valid @RequestBody CalculationRequest request) {
        return calculateUseCase.calculate(request.num1(), request.num2())
                .map(CalculationResponse::from)
                .map(ResponseEntity::ok);
    }
}
