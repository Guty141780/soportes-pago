import { ComponentFixture, TestBed } from '@angular/core/testing';
import { convertToParamMap, ActivatedRoute } from '@angular/router';
import { of } from 'rxjs';
import { afterEach, vi } from 'vitest';
import Swal from 'sweetalert2';

import { AdminSoporteService } from '../../core/services/admin-soporte';
import { AdminDetail } from './admin-detail';

describe('AdminDetail', () => {
  let component: AdminDetail;
  let fixture: ComponentFixture<AdminDetail>;
  let aprobarSpy: ReturnType<typeof vi.fn>;
  let rechazarSpy: ReturnType<typeof vi.fn>;

  beforeEach(async () => {
    aprobarSpy = vi.fn().mockReturnValue(
      of({
        success: true,
        message: 'Registro aprobado correctamente.',
        data: {
          id: 1,
          persona: { id: 1, numeroCelular: '3001234567', nombre: 'Ana', apellido: 'Perez' },
          nombreOriginal: 'soporte.pdf',
          tipoArchivo: 'application/pdf',
          tamanoBytes: 1024,
          valorAbonado: 30000,
          estado: 'APROBADO',
          fechaSubida: '2026-08-10T12:00:00',
          idBoleta: 10,
          numeroBoleta: 'B-001',
          valorBoleta: 100000,
          valorAprobado: 30000,
          valorPendienteRevision: 0,
          saldoRestante: 70000,
          estadoPago: 'PARCIAL',
        },
      })
    );
    rechazarSpy = vi.fn().mockReturnValue(
      of({
        success: true,
        message: 'Registro rechazado correctamente.',
        data: {
          id: 1,
          persona: { id: 1, numeroCelular: '3001234567', nombre: 'Ana', apellido: 'Perez' },
          nombreOriginal: 'soporte.pdf',
          tipoArchivo: 'application/pdf',
          tamanoBytes: 1024,
          valorAbonado: 30000,
          estado: 'RECHAZADO',
          motivoRechazo: 'Documento ilegible',
          fechaSubida: '2026-08-10T12:00:00',
          idBoleta: 10,
          numeroBoleta: 'B-001',
          valorBoleta: 100000,
          valorAprobado: 0,
          valorPendienteRevision: 0,
          saldoRestante: 100000,
          estadoPago: 'PENDIENTE',
        },
      })
    );

    await TestBed.configureTestingModule({
      imports: [AdminDetail],
      providers: [
        {
          provide: ActivatedRoute,
          useValue: {
            snapshot: {
              paramMap: convertToParamMap({ id: '1' }),
            },
          },
        },
        {
          provide: AdminSoporteService,
          useValue: {
            obtener: () =>
              of({
                success: true,
                data: {
                  id: 1,
                  persona: { id: 1, numeroCelular: '3001234567', nombre: 'Ana', apellido: 'Perez' },
                  nombreOriginal: 'soporte.pdf',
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
              }),
            obtenerArchivo: () => of(new Blob(['pdf'], { type: 'application/pdf' })),
            aprobar: aprobarSpy,
            rechazar: rechazarSpy,
          },
        },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(AdminDetail);
    component = fixture.componentInstance;
    fixture.detectChanges();
    await fixture.whenStable();
  });

  afterEach(() => {
    vi.restoreAllMocks();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('loads support detail from route id', () => {
    expect(component.soporte()?.id).toBe(1);
    expect(component.soporte()?.numeroBoleta).toBe('B-001');
  });

  it('approves support after swal confirmation', async () => {
    vi.spyOn(Swal, 'fire').mockResolvedValue({
      isConfirmed: true,
      isDenied: false,
      isDismissed: false,
    } as any);

    await component.aprobar();

    expect(aprobarSpy).toHaveBeenCalledWith(1);
    expect(component.soporte()?.estado).toBe('APROBADO');
  });

  it('cancels approval when swal confirmation is rejected', async () => {
    vi.spyOn(Swal, 'fire').mockResolvedValue({
      isConfirmed: false,
      isDenied: false,
      isDismissed: true,
    } as any);

    await component.aprobar();

    expect(aprobarSpy).not.toHaveBeenCalled();
  });

  it('rejects support after swal confirmation', async () => {
    vi.spyOn(Swal, 'fire').mockResolvedValue({
      isConfirmed: true,
      isDenied: false,
      isDismissed: false,
    } as any);
    component.rechazoForm.setValue({ motivo: 'Documento ilegible' });

    await component.rechazar();

    expect(rechazarSpy).toHaveBeenCalledWith(1, 'Documento ilegible');
    expect(component.soporte()?.estado).toBe('RECHAZADO');
  });
});
