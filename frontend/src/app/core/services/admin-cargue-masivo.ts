import { HttpClient } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import { environment } from '../../../environments/environment';
import { ApiResponse } from '../models/api-response';

export interface CargueMasivoFilaError {
  fila: number;
  numeroCelular?: string;
  numeroBoleta?: string;
  mensaje: string;
}

export interface CargueMasivoResultado {
  filasProcesadas: number;
  personasCreadas: number;
  personasReutilizadas: number;
  boletasCreadas: number;
  filasConError: number;
  errores: CargueMasivoFilaError[];
}

@Injectable({
  providedIn: 'root',
})
export class AdminCargueMasivoService {
  private readonly baseUrl = `${environment.apiUrl}/admin/cargue-masivo`;

  constructor(private readonly http: HttpClient) {}

  descargarPlantilla(): Observable<Blob> {
    return this.http.get(`${this.baseUrl}/plantilla`, { responseType: 'blob' });
  }

  cargar(archivo: File): Observable<ApiResponse<CargueMasivoResultado>> {
    const formData = new FormData();
    formData.append('archivo', archivo);
    return this.http.post<ApiResponse<CargueMasivoResultado>>(this.baseUrl, formData);
  }
}
