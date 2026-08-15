package com.soportespagos.controller;

import com.soportespagos.dto.ApiResponse;
import com.soportespagos.dto.CargueMasivoResponse;
import com.soportespagos.service.cargue.CargueMasivoService;
import jakarta.servlet.http.HttpServletRequest;
import java.nio.charset.StandardCharsets;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/admin/cargue-masivo")
public class AdminCargueMasivoController {

    private final CargueMasivoService cargueMasivoService;

    public AdminCargueMasivoController(CargueMasivoService cargueMasivoService) {
        this.cargueMasivoService = cargueMasivoService;
    }

    @GetMapping("/plantilla")
    public ResponseEntity<byte[]> descargarPlantilla() {
        byte[] contenido = cargueMasivoService.generarPlantilla();
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("application/vnd.ms-excel"))
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment()
                                .filename("plantilla-personas-boletas.xls", StandardCharsets.UTF_8)
                                .build()
                                .toString()
                )
                .body(contenido);
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<CargueMasivoResponse> cargar(
            @RequestPart("archivo") MultipartFile archivo,
            HttpServletRequest request
    ) {
        CargueMasivoResponse response = cargueMasivoService.cargar(archivo, request);
        return ApiResponse.success("Cargue masivo procesado", response);
    }
}
