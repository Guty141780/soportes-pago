import { describe, expect, it } from 'vitest';

import { AdminSoporte, FilaExcelAdmin } from '../models/soporte';
import { agruparResumenPorPersonaBoleta, construirExcelPersonaBoleta } from './excel-export';

const soportesMock: AdminSoporte[] = [
  {
    id: 1,
    persona: { id: 1, numeroCelular: '3001234567', nombre: 'Sebastian', apellido: 'Prueba' },
    nombreOriginal: 'example.pdf',
    tipoArchivo: 'application/pdf',
    tamanoBytes: 1024,
    valorAbonado: 30000,
    estado: 'PENDIENTE',
    fechaSubida: '2026-08-10T12:00:00',
    idBoleta: 10,
    numeroBoleta: 'B-001',
    valorBoleta: 100000,
    valorAprobado: 0,
    valorPendienteRevision: 30000,
    saldoRestante: 100000,
    estadoPago: 'PENDIENTE',
  },
  {
    id: 3,
    persona: { id: 1, numeroCelular: '3001234567', nombre: 'Sebastian', apellido: 'Prueba' },
    nombreOriginal: 'segunda.pdf',
    tipoArchivo: 'application/pdf',
    tamanoBytes: 1500,
    valorAbonado: 20000,
    estado: 'APROBADO',
    fechaSubida: '2026-08-10T14:00:00',
    idBoleta: 10,
    numeroBoleta: 'B-001',
    valorBoleta: 100000,
    valorAprobado: 20000,
    valorPendienteRevision: 30000,
    saldoRestante: 80000,
    estadoPago: 'PENDIENTE',
  },
  {
    id: 2,
    persona: { id: 2, numeroCelular: '3109876543', nombre: 'Ana', apellido: 'Gomez' },
    nombreOriginal: 'otro.pdf',
    tipoArchivo: 'application/pdf',
    tamanoBytes: 2048,
    valorAbonado: 100000,
    estado: 'APROBADO',
    fechaSubida: '2026-08-10T13:00:00',
    idBoleta: 11,
    numeroBoleta: 'B-002',
    valorBoleta: 100000,
    valorAprobado: 100000,
    valorPendienteRevision: 0,
    saldoRestante: 0,
    estadoPago: 'PAGADA',
  },
];

describe('excel-export', () => {
  it('groups total information by person and boleta', () => {
    const resumen = agruparResumenPorPersonaBoleta(soportesMock);

    expect(resumen).toHaveLength(2);
    expect(resumen[0]).toMatchObject({
      numeroCelular: '3001234567',
      numeroBoleta: 'B-001',
      totalValorAbonadoFiltro: 50000,
      soportesPendientes: 1,
      soportesAprobados: 1,
    });
    expect(resumen[1]).toMatchObject({
      numeroCelular: '3109876543',
      numeroBoleta: 'B-002',
      totalValorAbonadoFiltro: 100000,
    });
  });

  it('builds excel workbook with resumen and detalle sheets', () => {
    const excel = construirExcelPersonaBoleta(soportesMock);

    expect(excel).toContain('Resumen persona-boleta');
    expect(excel).toContain('Detalle soportes');
    expect(excel).toContain('3001234567');
    expect(excel).toContain('B-001');
    expect(excel).toContain('example.pdf');
    expect(excel).not.toContain('Soportes (filtro)');
  });

  it('includes boletas without supports in resumen and detalle', () => {
    const boletaSinSoporte: FilaExcelAdmin = {
      persona: { id: 3, numeroCelular: '3201112233', nombre: 'Luis', apellido: '' },
      idBoleta: 20,
      numeroBoleta: 'B-003',
      valorBoleta: 500000,
      valorAprobado: 0,
      valorPendienteRevision: 0,
      saldoRestante: 500000,
      estadoPago: 'PENDIENTE',
    };

    const resumen = agruparResumenPorPersonaBoleta([...soportesMock, boletaSinSoporte]);
    expect(resumen.map((fila) => fila.numeroBoleta)).toContain('B-003');

    const excel = construirExcelPersonaBoleta([...soportesMock, boletaSinSoporte]);
    expect(excel).toContain('B-003');
    expect(excel).toContain('3201112233');
  });

  it('exports boleta numbers with leading zeros as text', () => {
    const excel = construirExcelPersonaBoleta([
      {
        persona: { id: 4, numeroCelular: '3001112233', nombre: 'Ana', apellido: 'Perez' },
        idBoleta: 21,
        numeroBoleta: '00',
        valorBoleta: 100000,
        valorAprobado: 0,
        valorPendienteRevision: 0,
        saldoRestante: 100000,
        estadoPago: 'PENDIENTE',
      },
    ]);

    expect(excel).toContain('>00<');
    expect(excel).toContain('ss:Type="String">00<');
  });
});
