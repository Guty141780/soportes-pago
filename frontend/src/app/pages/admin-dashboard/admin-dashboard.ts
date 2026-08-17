import { DatePipe, DecimalPipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import Swal from 'sweetalert2';

import { AdminSoporteService } from '../../core/services/admin-soporte';
import { EstadoSoporte, FilaExcelAdmin } from '../../core/models/soporte';
import { StatusBadge } from '../../shared/status-badge/status-badge';
import { construirExcelPersonaBoleta, descargarExcel as descargarArchivoExcel } from '../../core/utils/excel-export';

const TAMANIOS_PAGINA = [5, 25, 50] as const;

@Component({
  selector: 'app-admin-dashboard',
  imports: [DatePipe, DecimalPipe, RouterLink, StatusBadge],
  templateUrl: './admin-dashboard.html',
  styleUrl: './admin-dashboard.scss',
})
export class AdminDashboard implements OnInit {
  private readonly adminSoporteService = inject(AdminSoporteService);

  readonly tamaniosPagina = TAMANIOS_PAGINA;
  readonly soportes = signal<FilaExcelAdmin[]>([]);
  readonly estado = signal<EstadoSoporte | ''>('');
  readonly busqueda = signal('');
  readonly boletaSeleccionada = signal('');
  readonly pageSize = signal(5);
  readonly pagina = signal(1);
  readonly soportesPorPersona = computed(() => {
    const filtro = this.normalizar(this.busqueda());
    if (!filtro) {
      return this.soportes();
    }

    return this.soportes().filter((soporte) => {
      const persona = soporte.persona;
      const textoPersona = this.normalizar(
        `${persona?.nombre ?? ''} ${persona?.apellido ?? ''} ${persona?.numeroCelular ?? ''}`,
      );
      const textoBoleta = this.normalizar(soporte.numeroBoleta ?? '');
      return textoPersona.includes(filtro) || textoBoleta.includes(filtro);
    });
  });
  readonly boletasDisponibles = computed(() => {
    const numeros = new Set<string>();
    for (const soporte of this.soportesPorPersona()) {
      if (soporte.numeroBoleta) {
        numeros.add(soporte.numeroBoleta);
      }
    }
    return Array.from(numeros).sort((a, b) => a.localeCompare(b, 'es', { numeric: true }));
  });
  readonly soportesFiltrados = computed(() => {
    const boleta = this.boletaSeleccionada();
    if (!boleta) {
      return this.soportesPorPersona();
    }

    return this.soportesPorPersona().filter((soporte) => soporte.numeroBoleta === boleta);
  });
  readonly totalPaginas = computed(() => {
    const total = this.soportesFiltrados().length;
    return Math.max(1, Math.ceil(total / this.pageSize()));
  });
  readonly paginaActual = computed(() => Math.min(this.pagina(), this.totalPaginas()));
  readonly soportesPaginados = computed(() => {
    const size = this.pageSize();
    const inicio = (this.paginaActual() - 1) * size;
    return this.soportesFiltrados().slice(inicio, inicio + size);
  });
  readonly rangoVisible = computed(() => {
    const total = this.soportesFiltrados().length;
    if (total === 0) {
      return { desde: 0, hasta: 0, total: 0 };
    }

    const size = this.pageSize();
    const pagina = this.paginaActual();
    return {
      desde: (pagina - 1) * size + 1,
      hasta: Math.min(pagina * size, total),
      total,
    };
  });
  readonly loading = signal(true);
  readonly exportando = signal(false);

  ngOnInit(): void {
    this.cargar();
  }

  cambiarEstado(event: Event): void {
    const select = event.target as HTMLSelectElement;
    this.estado.set(select.value as EstadoSoporte | '');
    this.resetearPagina();
    this.cargar();
  }

  cambiarBusqueda(event: Event): void {
    const input = event.target as HTMLInputElement;
    this.busqueda.set(input.value);
    this.resetearPagina();
    this.sincronizarBoletaSeleccionada();
  }

  cambiarBoleta(event: Event): void {
    const select = event.target as HTMLSelectElement;
    this.boletaSeleccionada.set(select.value);
    this.resetearPagina();
  }

  cambiarPageSize(event: Event): void {
    const select = event.target as HTMLSelectElement;
    const valor = Number(select.value);
    if (!TAMANIOS_PAGINA.includes(valor as (typeof TAMANIOS_PAGINA)[number])) {
      return;
    }
    this.pageSize.set(valor);
    this.resetearPagina();
  }

  irAPaginaAnterior(): void {
    this.pagina.set(Math.max(1, this.paginaActual() - 1));
  }

  irAPaginaSiguiente(): void {
    this.pagina.set(Math.min(this.totalPaginas(), this.paginaActual() + 1));
  }

  trackFila(soporte: FilaExcelAdmin): string {
    if (soporte.id != null) {
      return `soporte-${soporte.id}`;
    }
    return `boleta-${soporte.idBoleta ?? 'sin-id'}-${soporte.numeroBoleta ?? 'sin-numero'}-${soporte.valorBoleta ?? 'sin-valor'}`;
  }

  limpiarFiltros(): void {
    const habiaFiltroEstado = this.estado() !== '';
    this.estado.set('');
    this.busqueda.set('');
    this.boletaSeleccionada.set('');
    this.resetearPagina();
    if (habiaFiltroEstado) {
      this.cargar();
    }
  }

  descargarExcel(): void {
    if (this.exportando()) {
      return;
    }

    this.exportando.set(true);
    this.adminSoporteService.listarParaExcel().subscribe({
      next: (response) => {
        this.exportando.set(false);
        const filas = response.data ?? [];
        if (filas.length === 0) {
          void this.mostrarError('No hay boletas ni soportes para descargar.');
          return;
        }

        const contenido = construirExcelPersonaBoleta(filas);
        descargarArchivoExcel(contenido, this.nombreArchivoExcel());
        void this.mostrarExito('Archivo Excel generado correctamente.');
      },
      error: (error: HttpErrorResponse) => {
        this.exportando.set(false);
        void this.mostrarError(
          error.error?.error?.message ?? 'No fue posible generar el archivo Excel.',
        );
      },
    });
  }

  private resetearPagina(): void {
    this.pagina.set(1);
  }

  private nombreArchivoExcel(): string {
    const ahora = new Date();
    const stamp = [
      ahora.getFullYear(),
      String(ahora.getMonth() + 1).padStart(2, '0'),
      String(ahora.getDate()).padStart(2, '0'),
      '-',
      String(ahora.getHours()).padStart(2, '0'),
      String(ahora.getMinutes()).padStart(2, '0'),
    ].join('');

    const partes = ['registros'];
    if (this.estado()) {
      partes.push(this.estado().toLowerCase());
    }
    if (this.boletaSeleccionada()) {
      partes.push(this.boletaSeleccionada().replace(/[^\w.-]+/g, '_'));
    }
    if (this.busqueda().trim()) {
      partes.push('filtrado');
    }
    return `${partes.join('-')}-${stamp}.xls`;
  }

  private sincronizarBoletaSeleccionada(): void {
    const boleta = this.boletaSeleccionada();
    if (boleta && !this.boletasDisponibles().includes(boleta)) {
      this.boletaSeleccionada.set('');
    }
  }

  cargar(): void {
    this.loading.set(true);

    this.adminSoporteService.listar(this.estado()).subscribe({
      next: (response) => {
        this.soportes.set(response.data ?? []);
        this.resetearPagina();
        this.loading.set(false);
      },
      error: (error: HttpErrorResponse) => {
        this.loading.set(false);
        void this.mostrarError(
          error.error?.error?.message ?? 'No fue posible cargar los registros.',
        );
      },
    });
  }

  private normalizar(value: string): string {
    return value.trim().toLowerCase();
  }

  private mostrarExito(mensaje: string): Promise<unknown> {
    return Swal.fire({
      icon: 'success',
      title: 'Listo',
      text: mensaje,
      confirmButtonText: 'Aceptar',
    });
  }

  private mostrarError(mensaje: string): Promise<unknown> {
    return Swal.fire({
      icon: 'error',
      title: 'No se pudo completar',
      text: mensaje,
      confirmButtonText: 'Aceptar',
    });
  }
}
