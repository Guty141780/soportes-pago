package com.soportespagos.service.cargue;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.soportespagos.exception.ArchivoInvalidoException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

class CargueMasivoExcelParserTest {

    private final CargueMasivoExcelParser parser = new CargueMasivoExcelParser();

    @Test
    void parseaCsvConEncabezadosValidos() {
        String csv = "numero_celular,nombre,apellido,numero_boleta,valor_boleta\n3001234567,Ana,Perez,B-001,100000\n";
        MockMultipartFile archivo = new MockMultipartFile(
                "archivo",
                "cargue.csv",
                "text/csv",
                csv.getBytes(StandardCharsets.UTF_8)
        );

        List<CargueMasivoFila> filas = parser.parse(archivo);

        assertThat(filas).hasSize(1);
        assertThat(filas.get(0).numeroCelular()).isEqualTo("3001234567");
        assertThat(filas.get(0).numeroBoleta()).isEqualTo("B-001");
        assertThat(filas.get(0).valorBoleta()).isEqualTo("100000");
    }

    @Test
    void rechazaArchivoSinDatos() {
        String csv = "numero_celular,nombre,apellido,numero_boleta,valor_boleta\n";
        MockMultipartFile archivo = new MockMultipartFile(
                "archivo",
                "cargue.csv",
                "text/csv",
                csv.getBytes(StandardCharsets.UTF_8)
        );

        assertThatThrownBy(() -> parser.parse(archivo))
                .isInstanceOf(ArchivoInvalidoException.class);
    }
}
