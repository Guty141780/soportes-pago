import { DecimalPipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import Swal from 'sweetalert2';

import {
  AdminCargueMasivoService,
  CargueMasivoResultado,
} from '../../core/services/admin-cargue-masivo';

const EXTENSIONES_PERMITIDAS = ['.xls', '.csv'];

@Component({
  selector: 'app-admin-cargue-masivo',
  imports: [DecimalPipe],
  templateUrl: './admin-cargue-masivo.html',
  styleUrl: './admin-cargue-masivo.scss',
})
export class AdminCargueMasivo {
  private readonly cargueService = inject(AdminCargueMasivoService);

  readonly archivo = signal<File | null>(null);
  readonly loading = signal(false);
  readonly downloading = signal(false);
  readonly resultado = signal<CargueMasivoResultado | null>(null);

  seleccionarArchivo(event: Event): void {
    const input = event.target as HTMLInputElement;
    const archivo = input.files?.[0] ?? null;

    this.resultado.set(null);

    if (!archivo) {
      this.archivo.set(null);
      void this.mostrarError('Selecciona un archivo .xls o .csv para continuar.');
      return;
    }

    if (!this.esArchivoPermitido(archivo)) {
      this.archivo.set(null);
      input.value = '';
      void this.mostrarError(
        `Tipo de archivo no permitido (${this.extensionDe(archivo) || 'desconocido'}). ` +
          'Solo se aceptan archivos .xls o .csv.'
      );
      return;
    }

    this.archivo.set(archivo);
  }

  descargarPlantilla(): void {
    this.downloading.set(true);

    this.cargueService.descargarPlantilla().subscribe({
      next: (blob) => {
        const url = URL.createObjectURL(blob);
        const enlace = document.createElement('a');
        enlace.href = url;
        enlace.download = 'plantilla-personas-boletas.xls';
        document.body.appendChild(enlace);
        enlace.click();
        document.body.removeChild(enlace);
        URL.revokeObjectURL(url);
        this.downloading.set(false);
        void this.mostrarExito('Plantilla descargada correctamente.');
      },
      error: (error: HttpErrorResponse) => {
        this.downloading.set(false);
        void this.mostrarError(this.resolveError(error, 'No fue posible descargar la plantilla.'));
      },
    });
  }

  async cargar(): Promise<void> {
    const archivo = this.archivo();
    if (!archivo) {
      await this.mostrarError('Selecciona un archivo .xls o .csv para continuar.');
      return;
    }

    if (!this.esArchivoPermitido(archivo)) {
      this.archivo.set(null);
      await this.mostrarError(
        `Tipo de archivo no permitido (${this.extensionDe(archivo) || 'desconocido'}). ` +
          'Solo se aceptan archivos .xls o .csv.'
      );
      return;
    }

    const confirmacion = await Swal.fire({
      title: 'Confirmar cargue',
      html: `¿Confirmas cargar el archivo <strong>${this.escaparHtml(archivo.name)}</strong>?<br><br>` +
        'Se crearán o reutilizarán personas y se registrarán las boletas del archivo.',
      icon: 'question',
      showCancelButton: true,
      confirmButtonText: 'Aceptar',
      cancelButtonText: 'Cancelar',
      reverseButtons: true,
      focusCancel: true,
    });

    if (!confirmacion.isConfirmed) {
      return;
    }

    this.resultado.set(null);
    this.loading.set(true);

    this.cargueService.cargar(archivo).subscribe({
      next: async (response) => {
        const resumen = response.data ?? null;
        this.resultado.set(resumen);
        this.loading.set(false);
        const mensaje = this.construirMensajeExito(response.message, resumen);
        if (resumen && resumen.filasConError > 0) {
          await this.mostrarAdvertencia(mensaje);
        } else {
          await this.mostrarExito(mensaje);
        }
      },
      error: async (error: HttpErrorResponse) => {
        this.resultado.set(null);
        this.loading.set(false);
        await this.mostrarError(
          this.resolveError(
            error,
            'No fue posible procesar el cargue masivo. Verifica el archivo e inténtalo de nuevo.'
          )
        );
      },
    });
  }

  private esArchivoPermitido(archivo: File): boolean {
    const extension = this.extensionDe(archivo);
    return EXTENSIONES_PERMITIDAS.includes(extension);
  }

  private extensionDe(archivo: File): string {
    const nombre = archivo.name.trim().toLowerCase();
    const indice = nombre.lastIndexOf('.');
    if (indice < 0) {
      return '';
    }
    return nombre.slice(indice);
  }

  private construirMensajeExito(
    mensajeApi: string | undefined,
    resumen: CargueMasivoResultado | null
  ): string {
    if (!resumen) {
      return mensajeApi ?? 'Cargue masivo procesado correctamente.';
    }

    if (resumen.filasConError === 0) {
      return (
        `Cargue completado correctamente. ` +
        `${resumen.boletasCreadas} boleta(s) creada(s), ` +
        `${resumen.personasCreadas} persona(s) nueva(s) y ` +
        `${resumen.personasReutilizadas} reutilizada(s).`
      );
    }

    return (
      `Cargue procesado con observaciones. ` +
      `${resumen.boletasCreadas} boleta(s) creada(s) y ` +
      `${resumen.filasConError} fila(s) con error. Revisa el detalle abajo.`
    );
  }

  private resolveError(error: HttpErrorResponse, fallback: string): string {
    const payload = error.error;
    if (payload?.error?.message) {
      return payload.error.message;
    }
    if (typeof payload?.message === 'string' && payload.message.trim()) {
      return payload.message;
    }
    if (typeof payload === 'string' && payload.trim()) {
      return payload;
    }
    if (error.status === 0) {
      return 'No fue posible conectar con el servidor. Revisa que el backend esté en ejecución.';
    }
    if (error.status === 413) {
      return 'El archivo supera el tamaño máximo permitido.';
    }
    if (error.status === 415) {
      return 'Tipo de archivo no soportado. Solo se aceptan archivos .xls o .csv.';
    }
    return fallback;
  }

  private mostrarExito(mensaje: string): Promise<unknown> {
    return Swal.fire({
      icon: 'success',
      title: 'Listo',
      text: mensaje,
      confirmButtonText: 'Aceptar',
    });
  }

  private mostrarAdvertencia(mensaje: string): Promise<unknown> {
    return Swal.fire({
      icon: 'warning',
      title: 'Cargue con observaciones',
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
