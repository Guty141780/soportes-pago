import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import { environment } from '../../../environments/environment';
import { ApiResponse } from '../models/api-response';
import { AdminSoporte, EstadoSoporte, FilaExcelAdmin } from '../models/soporte';

@Injectable({
  providedIn: 'root',
})
export class AdminSoporteService {
  private readonly baseUrl = `${environment.apiUrl}/admin/soportes`;

  constructor(private readonly http: HttpClient) {}

  listar(estado?: EstadoSoporte | ''): Observable<ApiResponse<FilaExcelAdmin[]>> {
    const params = estado ? new HttpParams().set('estado', estado) : undefined;
    return this.http.get<ApiResponse<FilaExcelAdmin[]>>(this.baseUrl, { params });
  }

  listarParaExcel(): Observable<ApiResponse<FilaExcelAdmin[]>> {
    return this.http.get<ApiResponse<FilaExcelAdmin[]>>(`${this.baseUrl}/exportacion`);
  }

  obtener(id: number): Observable<ApiResponse<AdminSoporte>> {
    return this.http.get<ApiResponse<AdminSoporte>>(`${this.baseUrl}/${id}`);
  }

  obtenerArchivo(id: number): Observable<Blob> {
    return this.http.get(`${this.baseUrl}/${id}/archivo`, { responseType: 'blob' });
  }

  aprobar(id: number): Observable<ApiResponse<AdminSoporte>> {
    return this.http.put<ApiResponse<AdminSoporte>>(`${this.baseUrl}/${id}/aprobar`, {});
  }

  rechazar(id: number, motivo: string): Observable<ApiResponse<AdminSoporte>> {
    return this.http.put<ApiResponse<AdminSoporte>>(`${this.baseUrl}/${id}/rechazar`, { motivo });
  }
}
