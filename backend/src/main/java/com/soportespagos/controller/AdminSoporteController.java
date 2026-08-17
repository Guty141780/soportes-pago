package com.soportespagos.controller;

import com.soportespagos.dto.AdminSoporteResponse;
import com.soportespagos.dto.ApiResponse;
import com.soportespagos.dto.RechazarSoporteRequest;
import com.soportespagos.entity.EstadoSoporte;
import com.soportespagos.service.AdminSoporteService;
import com.soportespagos.storage.StoredResource;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/soportes")
public class AdminSoporteController {

    private final AdminSoporteService adminSoporteService;

    public AdminSoporteController(AdminSoporteService adminSoporteService) {
        this.adminSoporteService = adminSoporteService;
    }

    @GetMapping
    public ApiResponse<List<AdminSoporteResponse>> listar(@RequestParam(required = false) EstadoSoporte estado) {
        return ApiResponse.success(adminSoporteService.listar(estado));
    }

    @GetMapping("/exportacion")
    public ApiResponse<List<AdminSoporteResponse>> exportarExcel() {
        return ApiResponse.success(adminSoporteService.listarParaExcel());
    }

    @GetMapping("/{id}")
    public ApiResponse<AdminSoporteResponse> obtener(@PathVariable Long id) {
        return ApiResponse.success(adminSoporteService.obtener(id));
    }

    @GetMapping("/{id}/archivo")
    public ResponseEntity<Resource> verArchivo(@PathVariable Long id) {
        StoredResource storedResource = adminSoporteService.obtenerArchivo(id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(storedResource.contentType()))
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.inline()
                                .filename(storedResource.filename(), StandardCharsets.UTF_8)
                                .build()
                                .toString()
                )
                .body(storedResource.resource());
    }

    @PutMapping("/{id}/aprobar")
    public ApiResponse<AdminSoporteResponse> aprobar(@PathVariable Long id, HttpServletRequest request) {
        return ApiResponse.success("Soporte aprobado correctamente", adminSoporteService.aprobar(id, request));
    }

    @PutMapping("/{id}/rechazar")
    public ApiResponse<AdminSoporteResponse> rechazar(
            @PathVariable Long id,
            @Valid @RequestBody RechazarSoporteRequest requestBody,
            HttpServletRequest request
    ) {
        return ApiResponse.success("Soporte rechazado correctamente", adminSoporteService.rechazar(id, requestBody, request));
    }
}
