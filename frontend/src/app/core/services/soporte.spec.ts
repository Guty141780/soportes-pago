import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';

import { environment } from '../../../environments/environment';
import { SoporteService } from './soporte';

describe('SoporteService', () => {
  let service: SoporteService;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(SoporteService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });

  it('consults supports by numero celular', () => {
    service.consultarPorNumeroCelular('3001234567').subscribe();

    const request = httpMock.expectOne(`${environment.apiUrl}/soportes/3001234567`);
    expect(request.request.method).toBe('GET');
    request.flush({
      success: true,
      data: {
        numeroCelular: '3001234567',
        nombre: 'Ana',
        apellido: 'Perez',
        boletas: [],
      },
    });
  });

  it('uploads file using multipart field archivo and idBoleta', () => {
    const file = new File(['contenido'], 'soporte.pdf', { type: 'application/pdf' });

    service.cargarSoporte('3001234567', 10, file, '30000').subscribe();

    const request = httpMock.expectOne(`${environment.apiUrl}/soportes/3001234567`);
    expect(request.request.method).toBe('POST');
    expect(request.request.body instanceof FormData).toBe(true);
    expect((request.request.body as FormData).get('archivo')).toBe(file);
    expect((request.request.body as FormData).get('idBoleta')).toBe('10');
    expect((request.request.body as FormData).get('valorAbonado')).toBe('30000');
    request.flush({ success: true, data: {} });
  });
});
