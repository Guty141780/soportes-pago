import { DatePipe, DecimalPipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnDestroy, OnInit, inject, signal } from '@angular/core';
import { DomSanitizer, SafeResourceUrl } from '@angular/platform-browser';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import Swal from 'sweetalert2';

import { AdminSoporteService } from '../../core/services/admin-soporte';
import { AdminSoporte } from '../../core/models/soporte';
import { StatusBadge } from '../../shared/status-badge/status-badge';

@Component({
  selector: 'app-admin-detail',
  imports: [DatePipe, DecimalPipe, ReactiveFormsModule, RouterLink, StatusBadge],
  templateUrl: './admin-detail.html',
  styleUrl: './admin-detail.scss',
})
export class AdminDetail implements OnInit, OnDestroy {
  private readonly adminSoporteService = inject(AdminSoporteService);
  private readonly formBuilder = inject(FormBuilder);
  private readonly route = inject(ActivatedRoute);
  private readonly sanitizer = inject(DomSanitizer);
  private objectUrl: string | null = null;

  readonly soporte = signal<AdminSoporte | null>(null);
  readonly archivoUrl = signal<SafeResourceUrl | null>(null);
  readonly loading = signal(false);
  readonly loadingArchivo = signal(false);
  readonly saving = signal(false);

  readonly rechazoForm = this.formBuilder.nonNullable.group({
    motivo: ['', [Validators.required, Validators.maxLength(500)]],
  });

  ngOnInit(): void {
    this.cargarDetalle();
  }

  ngOnDestroy(): void {
    this.limpiarArchivoUrl();
  }

  cargarDetalle(): void {
    const id = this.obtenerId();
    if (id === null) {
      return;
    }

    this.loading.set(true);

    this.adminSoporteService.obtener(id).subscribe({
      next: (response) => {
        this.actualizarSoporte(response.data ?? null);
        this.loading.set(false);
      },
      error: (error: HttpErrorResponse) => {
        this.loading.set(false);
        void this.mostrarError(error.error?.error?.message ?? 'No fue posible cargar el detalle.');
      },
    });
  }

  verArchivo(): void {
    const soporte = this.soporte();
    if (!soporte) {
      return;
    }

    this.loadingArchivo.set(true);

    this.adminSoporteService.obtenerArchivo(soporte.id).subscribe({
      next: (blob) => {
        this.limpiarArchivoUrl();
        this.objectUrl = URL.createObjectURL(blob);
        this.archivoUrl.set(this.sanitizer.bypassSecurityTrustResourceUrl(this.objectUrl));
        this.loadingArchivo.set(false);
      },
      error: (error: HttpErrorResponse) => {
        this.loadingArchivo.set(false);
        void this.mostrarError(error.error?.error?.message ?? 'No fue posible abrir el archivo.');
      },
    });
  }

  async aprobar(): Promise<void> {
    const soporte = this.soporte();
    if (!soporte) {
      return;
    }

    if (soporte.estado !== 'PENDIENTE') {
      await this.mostrarError('Solo los registros pendientes pueden aprobarse.');
      return;
    }

    const confirmacion = await Swal.fire({
      title: 'Confirmar aprobación',
      html:
        `¿Confirmas aprobar el soporte de <strong>${this.escaparHtml(soporte.nombreOriginal)}</strong>` +
        (soporte.numeroBoleta
          ? ` (boleta <strong>${this.escaparHtml(soporte.numeroBoleta)}</strong>)`
          : '') +
        '?',
      icon: 'question',
      showCancelButton: true,
      confirmButtonText: 'Aprobar',
      cancelButtonText: 'Cancelar',
      reverseButtons: true,
      focusCancel: true,
    });

    if (!confirmacion.isConfirmed) {
      return;
    }

    this.guardarAccion(
      () => this.adminSoporteService.aprobar(soporte.id),
      'Registro aprobado correctamente.',
    );
  }

  async rechazar(): Promise<void> {
    const soporte = this.soporte();
    if (!soporte) {
      return;
    }

    if (soporte.estado !== 'PENDIENTE') {
      await this.mostrarError('Solo los registros pendientes pueden rechazarse.');
      return;
    }

    if (this.rechazoForm.invalid) {
      this.rechazoForm.markAllAsTouched();
      await this.mostrarError('Indica el motivo de rechazo (máximo 500 caracteres).');
      return;
    }

    const motivo = this.rechazoForm.getRawValue().motivo.trim();
    const confirmacion = await Swal.fire({
      title: 'Confirmar rechazo',
      html:
        `¿Confirmas rechazar el soporte de <strong>${this.escaparHtml(soporte.nombreOriginal)}</strong>?` +
        `<br><br><strong>Motivo:</strong> ${this.escaparHtml(motivo)}`,
      icon: 'warning',
      showCancelButton: true,
      confirmButtonText: 'Rechazar',
      cancelButtonText: 'Cancelar',
      reverseButtons: true,
      focusCancel: true,
      confirmButtonColor: '#c0392b',
    });

    if (!confirmacion.isConfirmed) {
      return;
    }

    this.guardarAccion(
      () => this.adminSoporteService.rechazar(soporte.id, motivo),
      'Registro rechazado correctamente.',
    );
  }

  private guardarAccion(
    accion: () => ReturnType<AdminSoporteService['aprobar']>,
    mensajeFallback: string,
  ): void {
    this.saving.set(true);

    accion().subscribe({
      next: async (response) => {
        this.actualizarSoporte(response.data ?? null);
        this.saving.set(false);
        await this.mostrarExito(response.message ?? mensajeFallback);
      },
      error: async (error: HttpErrorResponse) => {
        this.saving.set(false);
        await this.mostrarError(
          error.error?.error?.message ?? 'No fue posible actualizar el registro.',
        );
      },
    });
  }

  private obtenerId(): number | null {
    const id = Number(this.route.snapshot.paramMap.get('id'));
    if (!Number.isInteger(id) || id <= 0) {
      void this.mostrarError('Identificador inválido.');
      return null;
    }

    return id;
  }

  private actualizarSoporte(soporte: AdminSoporte | null): void {
    this.soporte.set(soporte);
    this.rechazoForm.patchValue({ motivo: soporte?.motivoRechazo ?? '' });
  }

  private limpiarArchivoUrl(): void {
    if (this.objectUrl) {
      URL.revokeObjectURL(this.objectUrl);
      this.objectUrl = null;
      this.archivoUrl.set(null);
    }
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

  private escaparHtml(valor: string): string {
    return valor
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')
      .replace(/'/g, '&#39;');
  }
}
