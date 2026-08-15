package com.soportespagos.controller;

import com.soportespagos.dto.ApiResponse;
import com.soportespagos.dto.ConsultaSoportesResponse;
import com.soportespagos.dto.SoporteResponse;
import com.soportespagos.service.SoporteService;
import jakarta.validation.constraints.DecimalMin;
import java.math.BigDecimal;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@Validated
@RequestMapping("/api/soportes")
public class SoporteController {

    private final SoporteService soporteService;

    public SoporteController(SoporteService soporteService) {
        this.soporteService = soporteService;
    }

    @GetMapping("/{numeroCelular}")
    public ApiResponse<ConsultaSoportesResponse> consultarPorNumeroCelular(@PathVariable String numeroCelular) {
        return ApiResponse.success(soporteService.consultarPorNumeroCelular(numeroCelular));
    }

    @PostMapping(value = "/{numeroCelular}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<SoporteResponse>> cargarSoporte(
            @PathVariable String numeroCelular,
            @RequestParam("idBoleta") Long idBoleta,
            @RequestParam("valorAbonado") @DecimalMin(value = "0.00", inclusive = false) BigDecimal valorAbonado,
            @RequestPart("archivo") MultipartFile archivo
    ) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success(
                        "Soporte cargado correctamente",
                        soporteService.cargarSoporte(numeroCelular, idBoleta, archivo, valorAbonado)
                ));
    }
}
