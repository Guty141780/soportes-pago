import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of } from 'rxjs';
import { afterEach, vi } from 'vitest';
import Swal from 'sweetalert2';

import { AdminSoporteService } from '../../core/services/admin-soporte';
import { AdminDashboard } from './admin-dashboard';

const soportesMock = [
  {
    id: 1,
    persona: { id: 1, numeroCelular: '3001234567', nombre: 'Sebastian', apellido: 'Prueba' },
    nombreOriginal: 'example.pdf',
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
  {
    id: 2,
    persona: { id: 2, numeroCelular: '3109876543', nombre: 'Ana', apellido: 'Gomez' },
    nombreOriginal: 'otro.pdf',
    tipoArchivo: 'application/pdf',
    tamanoBytes: 2048,
    valorAbonado: 100000,
    estado: 'APROBADO',
    fechaSubida: '2026-08-10T13:00:00',
    idBoleta: 11,
    numeroBoleta: 'B-002',
    valorBoleta: 100000,
    valorAprobado: 100000,
    valorPendienteRevision: 0,
    saldoRestante: 0,
    estadoPago: 'PAGADA',
  },
  {
    id: 3,
    persona: { id: 1, numeroCelular: '3001234567', nombre: 'Sebastian', apellido: 'Prueba' },
    nombreOriginal: 'segunda.pdf',
    tipoArchivo: 'application/pdf',
    tamanoBytes: 1500,
    valorAbonado: 20000,
    estado: 'PENDIENTE',
    fechaSubida: '2026-08-10T14:00:00',
    idBoleta: 12,
    numeroBoleta: 'B-010',
    valorBoleta: 100000,
    valorAprobado: 0,
    valorPendienteRevision: 20000,
    saldoRestante: 100000,
    estadoPago: 'PENDIENTE',
  },
] as const;

describe('AdminDashboard', () => {
  let component: AdminDashboard;
  let fixture: ComponentFixture<AdminDashboard>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [AdminDashboard],
      providers: [
        provideRouter([]),
        {
          provide: AdminSoporteService,
          useValue: {
            listar: () => of({ success: true, data: soportesMock }),
            listarParaExcel: () => of({ success: true, data: soportesMock }),
          },
        },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(AdminDashboard);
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

  it('loads supports on init', () => {
    expect(component.soportes()).toEqual(soportesMock);
    expect(component.loading()).toBe(false);
  });

  it('filters supports by person or celular', () => {
    component.busqueda.set('ana');

    expect(component.soportesFiltrados().map((soporte) => soporte.id)).toEqual([2]);

    component.busqueda.set('3001234567');

    expect(component.soportesFiltrados().map((soporte) => soporte.id)).toEqual([1, 3]);
  });

  it('finds person with empty last name', () => {
    component.soportes.set([
      {
        persona: { id: 9, numeroCelular: '3114523653', nombre: 'carolina', apellido: '' },
        idBoleta: 20,
        numeroBoleta: '42',
        valorBoleta: 1000000,
        valorAprobado: 0,
        valorPendienteRevision: 0,
        saldoRestante: 1000000,
        estadoPago: 'PENDIENTE',
      },
    ]);
    component.busqueda.set('carolina');

    expect(component.soportesFiltrados()).toHaveLength(1);
    expect(component.soportesFiltrados()[0].numeroBoleta).toBe('42');
  });

  it('filters boletas according to selected person', () => {
    component.busqueda.set('sebastian');

    expect(component.boletasDisponibles()).toEqual(['B-001', 'B-010']);

    component.boletaSeleccionada.set('B-010');

    expect(component.soportesFiltrados().map((soporte) => soporte.id)).toEqual([3]);
  });

  it('clears all filters', () => {
    component.estado.set('PENDIENTE');
    component.busqueda.set('sebastian');
    component.boletaSeleccionada.set('B-010');

    component.limpiarFiltros();

    expect(component.estado()).toBe('');
    expect(component.busqueda()).toBe('');
    expect(component.boletaSeleccionada()).toBe('');
    expect(component.soportesFiltrados().map((soporte) => soporte.id)).toEqual([1, 2, 3]);
  });

  it('does not download excel when exportacion has no rows', () => {
    const swalSpy = vi.spyOn(Swal, 'fire').mockResolvedValue({
      isConfirmed: true,
      isDenied: false,
      isDismissed: false,
    } as any);
    vi.spyOn(TestBed.inject(AdminSoporteService), 'listarParaExcel').mockReturnValue(
      of({ success: true, data: [] }) as any,
    );

    component.descargarExcel();

    expect(swalSpy).toHaveBeenCalled();
    const options = swalSpy.mock.calls[0][0] as { text?: string; icon?: string };
    expect(options.icon).toBe('error');
    expect(options.text).toContain('No hay boletas ni soportes');
  });

  it('paginates table without changing filtered results used by excel', () => {
    component.pageSize.set(1);
    component.pagina.set(2);

    expect(component.soportesFiltrados().map((soporte) => soporte.id)).toEqual([1, 2, 3]);
    expect(component.soportesPaginados().map((soporte) => soporte.id)).toEqual([2]);
    expect(component.totalPaginas()).toBe(3);
    expect(component.rangoVisible()).toEqual({ desde: 2, hasta: 2, total: 3 });
  });

  it('resets page when filters change', () => {
    component.pageSize.set(1);
    component.pagina.set(3);
    component.busqueda.set('sebastian');

    const input = document.createElement('input');
    input.value = 'ana';
    component.cambiarBusqueda({ target: input } as unknown as Event);

    expect(component.pagina()).toBe(1);
    expect(component.soportesPaginados().map((soporte) => soporte.id)).toEqual([2]);
    expect(component.soportesFiltrados().map((soporte) => soporte.id)).toEqual([2]);
  });
});
