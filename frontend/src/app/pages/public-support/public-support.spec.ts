import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of } from 'rxjs';
import { afterEach, vi } from 'vitest';
import Swal from 'sweetalert2';

import { SoporteService } from '../../core/services/soporte';
import { PublicSupport } from './public-support';

describe('PublicSupport', () => {
  let component: PublicSupport;
  let fixture: ComponentFixture<PublicSupport>;
  let consultarPorNumeroCelularSpy: ReturnType<typeof vi.fn>;
  let cargarSoporteSpy: ReturnType<typeof vi.fn>;

  beforeEach(async () => {
    consultarPorNumeroCelularSpy = vi.fn().mockReturnValue(
      of({
        success: true,
        data: {
          numeroCelular: '3001234567',
          nombre: 'Ana',
          apellido: 'Perez',
          boletas: [
            {
              id: 10,
              numeroBoleta: 'B-001',
              estado: 'ACTIVA',
              valorBoleta: 100000,
              valorAprobado: 0,
              valorPendienteRevision: 0,
              saldoRestante: 100000,
              estadoPago: 'PENDIENTE',
              soportes: [],
            },
            {
              id: 11,
              numeroBoleta: 'B-002',
              estado: 'ACTIVA',
              valorBoleta: 100000,
              valorAprobado: 0,
              valorPendienteRevision: 0,
              saldoRestante: 100000,
              estadoPago: 'PENDIENTE',
              soportes: [],
            },
          ],
        },
      })
    );
    cargarSoporteSpy = vi.fn().mockReturnValue(
      of({ success: true, message: 'Soporte cargado correctamente.', data: {} })
    );

    await TestBed.configureTestingModule({
      imports: [PublicSupport],
      providers: [
        provideRouter([]),
        {
          provide: SoporteService,
          useValue: {
            consultarPorNumeroCelular: consultarPorNumeroCelularSpy,
            cargarSoporte: cargarSoporteSpy,
          },
        },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(PublicSupport);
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

  it('keeps numeroCelular required for consultation', async () => {
    await component.consultar();

    expect(component.consultaForm.controls.numeroCelular.invalid).toBe(true);
  });

  it('consults supports after swal confirmation', async () => {
    const swalSpy = vi.spyOn(Swal, 'fire').mockResolvedValue({
      isConfirmed: true,
      isDenied: false,
      isDismissed: false,
    } as any);
    component.consultaForm.setValue({ numeroCelular: '3001234567' });

    await component.consultar();

    expect(consultarPorNumeroCelularSpy).toHaveBeenCalledWith('3001234567');
    expect(component.consulta()?.numeroCelular).toBe('3001234567');
    expect(swalSpy.mock.calls.length).toBeGreaterThanOrEqual(2);
    const exito = swalSpy.mock.calls[1][0] as { icon?: string; text?: string };
    expect(exito.icon).toBe('success');
    expect(exito.text).toContain('Consulta realizada');
  });

  it('cancels consultation when swal confirmation is rejected', async () => {
    vi.spyOn(Swal, 'fire').mockResolvedValue({
      isConfirmed: false,
      isDenied: false,
      isDismissed: true,
    } as any);
    component.consultaForm.setValue({ numeroCelular: '3001234567' });

    await component.consultar();

    expect(consultarPorNumeroCelularSpy).not.toHaveBeenCalled();
  });

  it('loads boletas when carga celular is completed', () => {
    component.cargaForm.controls.numeroCelular.setValue('3001234567');
    component.cargarBoletasDesdeCelularCarga();
    fixture.detectChanges();

    expect(consultarPorNumeroCelularSpy).toHaveBeenCalledWith('3001234567');
    expect(component.boletasActivas().map((boleta) => boleta.id)).toEqual([10, 11]);
    expect(component.cargaForm.controls.idBoleta.value).toBe('');
  });

  it('formats valor abonado with thousand separators', () => {
    const input = document.createElement('input');
    input.value = '30000';
    input.selectionStart = 5;
    input.selectionEnd = 5;

    component.formatearValorAbonado({ target: input } as unknown as Event);

    expect(component.cargaForm.controls.valorAbonado.value).toBe('30.000');
  });

  it('uploads support after swal confirmation', async () => {
    vi.spyOn(Swal, 'fire').mockResolvedValue({
      isConfirmed: true,
      isDenied: false,
      isDismissed: false,
    } as any);
    const archivo = new File(['pdf'], 'soporte.pdf', { type: 'application/pdf' });
    component.cargaForm.setValue({
      numeroCelular: '3001234567',
      idBoleta: '10',
      valorAbonado: '30.000',
      archivo,
    });
    component.consulta.set({
      numeroCelular: '3001234567',
      nombre: 'Ana',
      apellido: 'Perez',
      boletas: [
        {
          id: 10,
          numeroBoleta: 'B-001',
          estado: 'ACTIVA',
          valorBoleta: 100000,
          valorAprobado: 0,
          valorPendienteRevision: 0,
          saldoRestante: 100000,
          estadoPago: 'PENDIENTE',
          soportes: [],
        },
      ],
    });

    await component.cargar();

    expect(cargarSoporteSpy).toHaveBeenCalledWith('3001234567', 10, archivo, '30000');
  });

  it('cancels upload when swal confirmation is rejected', async () => {
    vi.spyOn(Swal, 'fire').mockResolvedValue({
      isConfirmed: false,
      isDenied: false,
      isDismissed: true,
    } as any);
    const archivo = new File(['pdf'], 'soporte.pdf', { type: 'application/pdf' });
    component.cargaForm.setValue({
      numeroCelular: '3001234567',
      idBoleta: '10',
      valorAbonado: '30.000',
      archivo,
    });

    await component.cargar();

    expect(cargarSoporteSpy).not.toHaveBeenCalled();
  });
});
