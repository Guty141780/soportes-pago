import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { environment } from '../../../environments/environment';
import { ApiResponse } from '../models/api-response';
import { ConsultaSoportes, Soporte } from '../models/soporte';

@Injectable({ providedIn: 'root' })
export class SoporteService {
  private readonly http = inject(HttpClient);

  consultarPorNumeroCelular(numeroCelular: string): Observable<ApiResponse<ConsultaSoportes>> {
    return this.http.get<ApiResponse<ConsultaSoportes>>(
      `${environment.apiUrl}/soportes/${encodeURIComponent(numeroCelular)}`
    );
  }

  cargarSoporte(
    numeroCelular: string,
    idBoleta: number,
    archivo: File,
    valorAbonado: string
  ): Observable<ApiResponse<Soporte>> {
    const formData = new FormData();
    formData.append('idBoleta', String(idBoleta));
    formData.append('valorAbonado', valorAbonado);
    formData.append('archivo', archivo);
    return this.http.post<ApiResponse<Soporte>>(
      `${environment.apiUrl}/soportes/${encodeURIComponent(numeroCelular)}`,
      formData
    );
  }
}
