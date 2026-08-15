import { ComponentFixture, TestBed } from '@angular/core/testing';
import { of } from 'rxjs';
import { afterEach, vi } from 'vitest';
import Swal from 'sweetalert2';

import { AdminCargueMasivoService } from '../../core/services/admin-cargue-masivo';
import { AdminCargueMasivo } from './admin-cargue-masivo';

describe('AdminCargueMasivo', () => {
  let component: AdminCargueMasivo;
  let fixture: ComponentFixture<AdminCargueMasivo>;
  let cargarSpy: ReturnType<typeof vi.fn>;

  beforeEach(async () => {
    cargarSpy = vi.fn().mockReturnValue(
      of({
        success: true,
        data: {
          filasProcesadas: 1,
          personasCreadas: 1,
          personasReutilizadas: 0,
          boletasCreadas: 1,
          filasConError: 0,
          errores: [],
        },
      })
    );

    await TestBed.configureTestingModule({
      imports: [AdminCargueMasivo],
      providers: [
        {
          provide: AdminCargueMasivoService,
          useValue: {
            descargarPlantilla: () => of(new Blob(['xlsx'])),
            cargar: cargarSpy,
          },
        },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(AdminCargueMasivo);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  afterEach(() => {
    vi.restoreAllMocks();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('requires file before upload', async () => {
    const swalSpy = vi.spyOn(Swal, 'fire').mockResolvedValue({
      isConfirmed: true,
      isDenied: false,
      isDismissed: false,
    } as any);

    await component.cargar();

    expect(swalSpy).toHaveBeenCalled();
    expect(cargarSpy).not.toHaveBeenCalled();
  });

  it('rejects unsupported file types with swal', async () => {
    const swalSpy = vi.spyOn(Swal, 'fire').mockResolvedValue({
      isConfirmed: true,
      isDenied: false,
      isDismissed: false,
    } as any);
    const archivo = new File(['contenido'], 'datos.xlsx', {
      type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet',
    });
    component.archivo.set(archivo);

    await component.cargar();

    expect(component.archivo()).toBeNull();
    expect(cargarSpy).not.toHaveBeenCalled();
    expect(swalSpy).toHaveBeenCalled();
    const options = swalSpy.mock.calls[0][0] as { text?: string; icon?: string };
    expect(options.icon).toBe('error');
    expect(options.text).toContain('Tipo de archivo no permitido');
  });

  it('uploads selected file after swal confirmation', async () => {
    const swalSpy = vi.spyOn(Swal, 'fire').mockResolvedValue({
      isConfirmed: true,
      isDenied: false,
      isDismissed: false,
    } as any);
    const archivo = new File(['numero_celular'], 'cargue.csv', { type: 'text/csv' });
    component.archivo.set(archivo);

    await component.cargar();

    expect(swalSpy).toHaveBeenCalled();
    expect(cargarSpy).toHaveBeenCalledWith(archivo);
    expect(component.resultado()?.boletasCreadas).toBe(1);
  });

  it('cancels upload when swal confirmation is rejected', async () => {
    vi.spyOn(Swal, 'fire').mockResolvedValue({
      isConfirmed: false,
      isDenied: false,
      isDismissed: true,
    } as any);
    const archivo = new File(['numero_celular'], 'cargue.csv', { type: 'text/csv' });
    component.archivo.set(archivo);

    await component.cargar();

    expect(cargarSpy).not.toHaveBeenCalled();
  });
});
