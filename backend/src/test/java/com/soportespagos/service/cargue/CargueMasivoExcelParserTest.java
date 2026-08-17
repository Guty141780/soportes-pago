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
    void parseaCsvConApellidoVacioSinCorrerColumnas() {
        String csv = "numero_celular,nombre,apellido,numero_boleta,valor_boleta\n"
                + "3114523653,carolina,,42,1000000\n";
        MockMultipartFile archivo = new MockMultipartFile(
                "archivo",
                "cargue.csv",
                "text/csv",
                csv.getBytes(StandardCharsets.UTF_8)
        );

        List<CargueMasivoFila> filas = parser.parse(archivo);

        assertThat(filas).hasSize(1);
        assertThat(filas.get(0).numeroCelular()).isEqualTo("3114523653");
        assertThat(filas.get(0).nombre()).isEqualTo("carolina");
        assertThat(filas.get(0).apellido()).isEmpty();
        assertThat(filas.get(0).numeroBoleta()).isEqualTo("42");
        assertThat(filas.get(0).valorBoleta()).isEqualTo("1000000");
    }

    @Test
    void parseaExcelConApellidoVacioRespetandoIndiceDeCelda() {
        String xml = String.join("",
                "<?xml version=\"1.0\"?>",
                "<?mso-application progid=\"Excel.Sheet\"?>",
                "<Workbook xmlns=\"urn:schemas-microsoft-com:office:spreadsheet\"",
                " xmlns:ss=\"urn:schemas-microsoft-com:office:spreadsheet\">",
                "<Worksheet ss:Name=\"cargue\"><Table>",
                "<Row>",
                "<Cell><Data ss:Type=\"String\">numero_celular</Data></Cell>",
                "<Cell><Data ss:Type=\"String\">nombre</Data></Cell>",
                "<Cell><Data ss:Type=\"String\">apellido</Data></Cell>",
                "<Cell><Data ss:Type=\"String\">numero_boleta</Data></Cell>",
                "<Cell><Data ss:Type=\"String\">valor_boleta</Data></Cell>",
                "</Row>",
                "<Row>",
                "<Cell><Data ss:Type=\"String\">3114523653</Data></Cell>",
                "<Cell><Data ss:Type=\"String\">carolina</Data></Cell>",
                "<Cell ss:Index=\"4\"><Data ss:Type=\"Number\">42</Data></Cell>",
                "<Cell ss:Index=\"5\"><Data ss:Type=\"Number\">1000000</Data></Cell>",
                "</Row>",
                "</Table></Worksheet></Workbook>"
        );
        MockMultipartFile archivo = new MockMultipartFile(
                "archivo",
                "cargue.xls",
                "application/vnd.ms-excel",
                xml.getBytes(StandardCharsets.UTF_8)
        );

        List<CargueMasivoFila> filas = parser.parse(archivo);

        assertThat(filas).hasSize(1);
        assertThat(filas.get(0).numeroCelular()).isEqualTo("3114523653");
        assertThat(filas.get(0).nombre()).isEqualTo("carolina");
        assertThat(filas.get(0).apellido()).isEmpty();
        assertThat(filas.get(0).numeroBoleta()).isEqualTo("42");
        assertThat(filas.get(0).valorBoleta()).isEqualTo("1000000");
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
