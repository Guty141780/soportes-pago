export type EstadoSoporte = 'PENDIENTE' | 'APROBADO' | 'RECHAZADO';
export type EstadoPago = 'PENDIENTE' | 'PAGADA';
export type EstadoBoleta = 'ACTIVA' | 'INACTIVA';

export interface Soporte {
  id: number;
  idBoleta?: number | null;
  numeroBoleta?: string | null;
  nombreOriginal: string;
  tipoArchivo: string;
  tamanoBytes: number;
  valorAbonado: number;
  estado: EstadoSoporte;
  motivoRechazo?: string;
  fechaSubida: string;
  fechaRevision?: string;
}

export interface PersonaResumen {
  id: number;
  numeroCelular: string;
  nombre: string;
  apellido: string;
}

export interface AdministradorResumen {
  id: number;
  usuario: string;
}

export interface AdminSoporte extends Soporte {
  persona: PersonaResumen;
  administradorRevision?: AdministradorResumen;
  valorBoleta?: number | null;
  valorAprobado?: number | null;
  valorPendienteRevision?: number | null;
  saldoRestante?: number | null;
  estadoPago?: EstadoPago | null;
}

export interface BoletaResumen {
  id: number;
  numeroBoleta: string;
  estado: EstadoBoleta;
  valorBoleta: number;
  valorAprobado: number;
  valorPendienteRevision: number;
  saldoRestante: number;
  estadoPago: EstadoPago;
  soportes: Soporte[];
}

export interface ConsultaSoportes {
  numeroCelular: string;
  nombre: string;
  apellido: string;
  boletas: BoletaResumen[];
}
