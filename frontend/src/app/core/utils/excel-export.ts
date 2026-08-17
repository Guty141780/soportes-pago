import { FilaExcelAdmin } from '../models/soporte';

export interface ResumenPersonaBoleta {
  numeroCelular: string;
  nombre: string;
  apellido: string;
  numeroBoleta: string;
  valorBoleta: number | null;
  valorAprobado: number | null;
  valorPendienteRevision: number | null;
  saldoRestante: number | null;
  estadoPago: string;
  totalValorAbonadoFiltro: number;
  soportesPendientes: number;
  soportesAprobados: number;
  soportesRechazados: number;
}

export function agruparResumenPorPersonaBoleta(soportes: FilaExcelAdmin[]): ResumenPersonaBoleta[] {
  const grupos = new Map<string, { soporte: FilaExcelAdmin; items: FilaExcelAdmin[] }>();

  for (const soporte of soportes) {
    const clave = [
      soporte.persona.id,
      soporte.idBoleta ?? 'sin-boleta',
      soporte.numeroBoleta ?? 'SIN_BOLETA',
    ].join('|');

    const existente = grupos.get(clave);
    if (existente) {
      existente.items.push(soporte);
    } else {
      grupos.set(clave, { soporte, items: [soporte] });
    }
  }

  return Array.from(grupos.values())
    .map(({ soporte, items }) => ({
      numeroCelular: soporte.persona.numeroCelular,
      nombre: soporte.persona.nombre,
      apellido: soporte.persona.apellido,
      numeroBoleta: soporte.numeroBoleta ?? 'Pendiente de asociación',
      valorBoleta: soporte.valorBoleta ?? null,
      valorAprobado: soporte.valorAprobado ?? null,
      valorPendienteRevision: soporte.valorPendienteRevision ?? null,
      saldoRestante: soporte.saldoRestante ?? null,
      estadoPago: soporte.estadoPago ?? '-',
      totalValorAbonadoFiltro: items.reduce((total, item) => total + Number(item.valorAbonado ?? 0), 0),
      soportesPendientes: items.filter((item) => item.estado === 'PENDIENTE').length,
      soportesAprobados: items.filter((item) => item.estado === 'APROBADO').length,
      soportesRechazados: items.filter((item) => item.estado === 'RECHAZADO').length,
    }))
    .sort((a, b) => {
      const porCelular = a.numeroCelular.localeCompare(b.numeroCelular, 'es', { numeric: true });
      if (porCelular !== 0) {
        return porCelular;
      }
      return a.numeroBoleta.localeCompare(b.numeroBoleta, 'es', { numeric: true });
    });
}

export function construirExcelPersonaBoleta(soportes: FilaExcelAdmin[]): string {
  const resumen = agruparResumenPorPersonaBoleta(soportes);

  const filasResumen = [
    [
      'Celular',
      'Nombre',
      'Apellido',
      'Boleta',
      'Valor boleta',
      'Valor aprobado',
      'Pendiente revisión',
      'Saldo restante',
      'Estado pago',
      'Total abonado (filtro)',
      'Pendientes',
      'Aprobados',
      'Rechazados',
    ],
    ...resumen.map((fila) => [
      fila.numeroCelular,
      fila.nombre,
      fila.apellido,
      fila.numeroBoleta,
      formatoNumero(fila.valorBoleta),
      formatoNumero(fila.valorAprobado),
      formatoNumero(fila.valorPendienteRevision),
      formatoNumero(fila.saldoRestante),
      fila.estadoPago,
      formatoNumero(fila.totalValorAbonadoFiltro),
      String(fila.soportesPendientes),
      String(fila.soportesAprobados),
      String(fila.soportesRechazados),
    ]),
  ];

  const filasDetalle = [
    [
      'ID soporte',
      'Celular',
      'Nombre',
      'Apellido',
      'Boleta',
      'Archivo',
      'Valor abonado',
      'Estado soporte',
      'Valor boleta',
      'Valor aprobado',
      'Pendiente revisión',
      'Saldo restante',
      'Estado pago',
      'Fecha carga',
      'Fecha revisión',
      'Motivo rechazo',
    ],
    ...soportes.map((soporte) => [
      soporte.id == null ? '' : String(soporte.id),
      soporte.persona.numeroCelular,
      soporte.persona.nombre,
      soporte.persona.apellido,
      soporte.numeroBoleta ?? 'Pendiente de asociación',
      soporte.nombreOriginal ?? '',
      formatoNumero(soporte.valorAbonado ?? null),
      soporte.estado ?? '',
      formatoNumero(soporte.valorBoleta ?? null),
      formatoNumero(soporte.valorAprobado ?? null),
      formatoNumero(soporte.valorPendienteRevision ?? null),
      formatoNumero(soporte.saldoRestante ?? null),
      soporte.estadoPago ?? '-',
      soporte.fechaSubida ?? '',
      soporte.fechaRevision ?? '',
      soporte.motivoRechazo ?? '',
    ]),
  ];

  return [
    `<?xml version="1.0"?>`,
    `<?mso-application progid="Excel.Sheet"?>`,
    `<Workbook xmlns="urn:schemas-microsoft-com:office:spreadsheet"`,
    ` xmlns:o="urn:schemas-microsoft-com:office:office"`,
    ` xmlns:x="urn:schemas-microsoft-com:office:excel"`,
    ` xmlns:ss="urn:schemas-microsoft-com:office:spreadsheet"`,
    ` xmlns:html="http://www.w3.org/TR/REC-html40">`,
    construirHoja('Resumen persona-boleta', filasResumen),
    construirHoja('Detalle soportes', filasDetalle),
    `</Workbook>`,
  ].join('');
}

export function descargarExcel(contenidoXml: string, nombreArchivo: string): void {
  const blob = new Blob([contenidoXml], {
    type: 'application/vnd.ms-excel;charset=utf-8;',
  });
  const url = URL.createObjectURL(blob);
  const enlace = document.createElement('a');
  enlace.href = url;
  enlace.download = nombreArchivo.endsWith('.xls') ? nombreArchivo : `${nombreArchivo}.xls`;
  document.body.appendChild(enlace);
  enlace.click();
  document.body.removeChild(enlace);
  URL.revokeObjectURL(url);
}

function construirHoja(nombre: string, filas: string[][]): string {
  const filasXml = filas
    .map(
      (fila) =>
        `<Row>${fila
          .map((celda) => `<Cell><Data ss:Type="${tipoCelda(celda)}">${escaparXml(celda)}</Data></Cell>`)
          .join('')}</Row>`
    )
    .join('');

  return `<Worksheet ss:Name="${escaparXml(nombre)}"><Table>${filasXml}</Table></Worksheet>`;
}

function tipoCelda(valor: string): 'Number' | 'String' {
  if (valor === '' || !/^-?\d+(\.\d+)?$/.test(valor)) {
    return 'String';
  }
  if (/^-?0\d/.test(valor)) {
    return 'String';
  }
  return 'Number';
}

function formatoNumero(valor: number | null): string {
  if (valor === null || Number.isNaN(Number(valor))) {
    return '';
  }
  return Number(valor).toFixed(2);
}

function escaparXml(valor: string): string {
  return valor
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&apos;');
}
