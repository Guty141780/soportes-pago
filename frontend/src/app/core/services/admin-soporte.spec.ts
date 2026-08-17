import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';

import { environment } from '../../../environments/environment';
import { AdminSoporteService } from './admin-soporte';

describe('AdminSoporteService', () => {
  let service: AdminSoporteService;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(AdminSoporteService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });

  it('lists supports with optional state filter', () => {
    service.listar('PENDIENTE').subscribe();

    const request = httpMock.expectOne(`${environment.apiUrl}/admin/soportes?estado=PENDIENTE`);
    expect(request.request.method).toBe('GET');
    request.flush({ success: true, data: [] });
  });

  it('loads export rows from boletas endpoint', () => {
    service.listarParaExcel().subscribe();

    const request = httpMock.expectOne(`${environment.apiUrl}/admin/soportes/exportacion`);
    expect(request.request.method).toBe('GET');
    request.flush({ success: true, data: [] });
  });

  it('sends rejection reason to backend', () => {
    service.rechazar(10, 'Documento ilegible').subscribe();

    const request = httpMock.expectOne(`${environment.apiUrl}/admin/soportes/10/rechazar`);
    expect(request.request.method).toBe('PUT');
    expect(request.request.body).toEqual({ motivo: 'Documento ilegible' });
    request.flush({ success: true, data: {} });
  });
});
