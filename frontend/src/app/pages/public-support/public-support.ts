import { DatePipe, DecimalPipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, DestroyRef, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import {
  AbstractControl,
  FormBuilder,
  ReactiveFormsModule,
  ValidationErrors,
  Validators,
} from '@angular/forms';
import { debounceTime, distinctUntilChanged } from 'rxjs';
import Swal from 'sweetalert2';

import { SoporteService } from '../../core/services/soporte';
import { ConsultaSoportes } from '../../core/models/soporte';
import { StatusBadge } from '../../shared/status-badge/status-badge';

const MAX_FILE_SIZE_BYTES = 10 * 1024 * 1024;
const PATRON_NUMERO_CELULAR = /^3[0-9]{9}$/;

function normalizarValorAbonado(value: string): string {
  const limpio = value.trim();
  if (!limpio) {
    return '';
  }
  return limpio.replace(/\./g, '').replace(',', '.');
}

function valorAbonadoValidator(control: AbstractControl): ValidationErrors | null {
  const value = (control.value ?? '').toString().trim();
  if (!value) {
    return null;
  }

  const normalizado = normalizarValorAbonado(value);
  if (!normalizado || !/^[0-9]+([.][0-9]{1,2})?$/.test(normalizado) || Number(normalizado) <= 0) {
    return { valorAbonado: true };
  }

  return null;
}

@Component({
  selector: 'app-public-support',
  imports: [DatePipe, DecimalPipe, ReactiveFormsModule, StatusBadge],
  templateUrl: './public-support.html',
  styleUrl: './public-support.scss',
})
export class PublicSupport {
  private readonly formBuilder = inject(FormBuilder);
  private readonly soporteService = inject(SoporteService);
  private readonly destroyRef = inject(DestroyRef);

  readonly consultaForm = this.formBuilder.nonNullable.group({
    numeroCelular: ['', [Validators.required, Validators.pattern(PATRON_NUMERO_CELULAR)]],
  });

  readonly cargaForm = this.formBuilder.nonNullable.group({
    numeroCelular: ['', [Validators.required, Validators.pattern(PATRON_NUMERO_CELULAR)]],
    idBoleta: ['', Validators.required],
    valorAbonado: ['', [Validators.required, valorAbonadoValidator]],
    archivo: [null as File | null, Validators.required],
  });

  readonly consulta = signal<ConsultaSoportes | null>(null);
  readonly boletas = computed(() => this.consulta()?.boletas ?? []);
  readonly boletasActivas = computed(() => this.boletas().filter((boleta) => boleta.estado === 'ACTIVA'));
  readonly loadingConsulta = signal(false);
  readonly loadingBoletas = signal(false);
  readonly loadingCarga = signal(false);

  private celularBoletasCargado: string | null = null;

  constructor() {
    this.cargaForm.controls.numeroCelular.valueChanges
      .pipe(debounceTime(400), distinctUntilChanged(), takeUntilDestroyed(this.destroyRef))
      .subscribe((numeroCelular) => this.cargarBoletasPorCelular(numeroCelular, false));
  }

  boletaSeleccionadaCarga() {
    const id = Number(this.cargaForm.controls.idBoleta.value);
    if (!Number.isInteger(id) || id <= 0) {
      return null;
    }
    return this.boletasActivas().find((boleta) => boleta.id === id) ?? null;
  }

  async consultar(): Promise<void> {
    if (this.consultaForm.invalid) {
      this.consultaForm.markAllAsTouched();
      return;
    }

    const numeroCelular = this.consultaForm.getRawValue().numeroCelular;
    const confirmacion = await Swal.fire({
      title: 'Confirmar consulta',
      html: `¿Confirmas consultar los soportes del número de celular <strong>${this.escaparHtml(numeroCelular)}</strong>?`,
      icon: 'question',
      showCancelButton: true,
      confirmButtonText: 'Consultar',
      cancelButtonText: 'Cancelar',
      reverseButtons: true,
      focusCancel: true,
    });

    if (!confirmacion.isConfirmed) {
      return;
    }

    this.ejecutarConsulta(numeroCelular);
  }

  private ejecutarConsulta(numeroCelular: string, opciones: { mostrarExito?: boolean } = {}): void {
    const mostrarExito = opciones.mostrarExito !== false;
    this.loadingConsulta.set(true);

    this.soporteService.consultarPorNumeroCelular(numeroCelular).subscribe({
      next: async (response) => {
        this.aplicarConsulta(response.data ?? null);
        this.loadingConsulta.set(false);
        if (!mostrarExito) {
          return;
        }
        const consulta = response.data;
        const cantidadBoletas = consulta?.boletas?.length ?? 0;
        const mensaje =
          response.message ??
          (cantidadBoletas === 0
            ? `Consulta realizada. No hay boletas asociadas al número de celular ${numeroCelular}.`
            : `Consulta realizada. Se encontraron ${cantidadBoletas} boleta(s) para el número de celular ${numeroCelular}.`);
        await this.mostrarExito(mensaje);
      },
      error: (error: HttpErrorResponse) => {
        this.limpiarConsultaSiPersonaNoExiste(error);
        this.loadingConsulta.set(false);
        void this.mostrarError(this.resolveError(error, 'No fue posible consultar los soportes.'));
      },
    });
  }

  cargarBoletasDesdeCelularCarga(): void {
    this.cargarBoletasPorCelular(this.cargaForm.controls.numeroCelular.value, true);
  }

  async cargar(): Promise<void> {
    if (this.cargaForm.invalid) {
      this.cargaForm.markAllAsTouched();
      return;
    }

    const { numeroCelular, idBoleta, archivo, valorAbonado } = this.cargaForm.getRawValue();
    if (!archivo) {
      await this.mostrarError('Selecciona un archivo para cargar.');
      return;
    }

    if (archivo.size > MAX_FILE_SIZE_BYTES) {
      await this.mostrarError('El archivo supera el tamaño máximo permitido de 10 MB.');
      return;
    }

    const valorAbonadoNormalizado = normalizarValorAbonado(valorAbonado);
    if (!valorAbonadoNormalizado) {
      this.cargaForm.controls.valorAbonado.markAsTouched();
      return;
    }

    const boleta = this.boletasActivas().find((item) => item.id === Number(idBoleta));
    const confirmacion = await Swal.fire({
      title: 'Confirmar carga',
      html:
        `¿Confirmas cargar el archivo <strong>${this.escaparHtml(archivo.name)}</strong>` +
        (boleta
          ? ` para la boleta <strong>${this.escaparHtml(boleta.numeroBoleta)}</strong>`
          : '') +
        ` por valor de <strong>${this.escaparHtml(valorAbonado)}</strong>?`,
      icon: 'question',
      showCancelButton: true,
      confirmButtonText: 'Cargar',
      cancelButtonText: 'Cancelar',
      reverseButtons: true,
      focusCancel: true,
    });

    if (!confirmacion.isConfirmed) {
      return;
    }

    this.loadingCarga.set(true);

    this.soporteService.cargarSoporte(numeroCelular, Number(idBoleta), archivo, valorAbonadoNormalizado).subscribe({
      next: async (response) => {
        this.loadingCarga.set(false);
        this.cargaForm.patchValue({ archivo: null, valorAbonado: '' });
        this.celularBoletasCargado = null;
        this.cargarBoletasPorCelular(numeroCelular, true);
        if (this.consultaForm.getRawValue().numeroCelular === numeroCelular) {
          this.ejecutarConsulta(numeroCelular, { mostrarExito: false });
        }
        await this.mostrarExito(response.message ?? 'Soporte cargado correctamente.');
      },
      error: async (error: HttpErrorResponse) => {
        this.limpiarConsultaSiPersonaNoExiste(error);
        this.loadingCarga.set(false);
        await this.mostrarError(this.resolveError(error, 'No fue posible cargar el soporte.'));
      },
    });
  }

  seleccionarArchivo(event: Event): void {
    const input = event.target as HTMLInputElement;
    const archivo = input.files?.[0] ?? null;

    if (archivo && archivo.size > MAX_FILE_SIZE_BYTES) {
      this.cargaForm.patchValue({ archivo: null });
      this.cargaForm.controls.archivo.markAsTouched();
      this.cargaForm.controls.archivo.setErrors({ maxSize: true });
      input.value = '';
      void this.mostrarError('El archivo supera el tamaño máximo permitido de 10 MB.');
      return;
    }

    this.cargaForm.patchValue({ archivo });
    this.cargaForm.controls.archivo.setErrors(null);
    this.cargaForm.controls.archivo.markAsTouched();
    this.cargaForm.controls.archivo.updateValueAndValidity();
  }

  formatearValorAbonado(event: Event): void {
    const input = event.target as HTMLInputElement;
    const selectionStart = input.selectionStart ?? input.value.length;
    const digitosAntesDelCursor = this.contarDigitos(input.value.slice(0, selectionStart));
    const formateado = this.aplicarSeparadoresDeMiles(input.value);

    this.cargaForm.controls.valorAbonado.setValue(formateado, { emitEvent: false });
    this.cargaForm.controls.valorAbonado.markAsDirty();
    this.cargaForm.controls.valorAbonado.updateValueAndValidity({ emitEvent: false });

    queueMicrotask(() => {
      const nuevaPosicion = this.posicionCursorPorDigitos(formateado, digitosAntesDelCursor);
      input.setSelectionRange(nuevaPosicion, nuevaPosicion);
    });
  }

  private aplicarSeparadoresDeMiles(value: string): string {
    const limpio = value.replace(/[^\d,]/g, '');
    if (!limpio) {
      return '';
    }

    const partes = limpio.split(',');
    let enteros = partes[0]?.replace(/\D/g, '') ?? '';
    enteros = enteros.replace(/^0+(?=\d)/, '');

    if (!enteros && partes.length === 1) {
      return '';
    }

    if (!enteros) {
      enteros = '0';
    }

    const enterosConMiles = enteros.replace(/\B(?=(\d{3})+(?!\d))/g, '.');
    if (partes.length === 1) {
      return enterosConMiles;
    }

    const decimales = (partes[1] ?? '').replace(/\D/g, '').slice(0, 2);
    return `${enterosConMiles},${decimales}`;
  }

  private contarDigitos(value: string): number {
    return (value.match(/\d/g) ?? []).length;
  }

  private posicionCursorPorDigitos(value: string, digitosObjetivo: number): number {
    if (digitosObjetivo <= 0) {
      return 0;
    }

    let digitosVistos = 0;
    for (let i = 0; i < value.length; i += 1) {
      if (/\d/.test(value[i])) {
        digitosVistos += 1;
        if (digitosVistos === digitosObjetivo) {
          return i + 1;
        }
      }
    }

    return value.length;
  }

  private cargarBoletasPorCelular(numeroCelular: string, forzar: boolean): void {
    const celularNormalizado = numeroCelular.trim();
    if (!PATRON_NUMERO_CELULAR.test(celularNormalizado)) {
      this.cargaForm.patchValue({ idBoleta: '' }, { emitEvent: false });
      this.celularBoletasCargado = null;
      return;
    }

    if (!forzar && this.celularBoletasCargado === celularNormalizado) {
      return;
    }

    this.loadingBoletas.set(true);
    this.cargaForm.patchValue({ idBoleta: '' }, { emitEvent: false });

    this.soporteService.consultarPorNumeroCelular(celularNormalizado).subscribe({
      next: (response) => {
        this.aplicarConsulta(response.data ?? null);
        this.celularBoletasCargado = celularNormalizado;
        this.loadingBoletas.set(false);
      },
      error: (error: HttpErrorResponse) => {
        this.limpiarConsultaSiPersonaNoExiste(error);
        this.celularBoletasCargado = null;
        this.loadingBoletas.set(false);
        void this.mostrarError(
          this.resolveError(error, 'No fue posible cargar las boletas del número de celular.'),
        );
      },
    });
  }

  private aplicarConsulta(consulta: ConsultaSoportes | null): void {
    this.consulta.set(consulta);
    this.sincronizarCargaConConsulta();
  }

  private resolveError(error: HttpErrorResponse, fallback: string): string {
    return error.error?.error?.message ?? error.error?.message ?? fallback;
  }

  private limpiarConsultaSiPersonaNoExiste(error: HttpErrorResponse): void {
    if (error.error?.error?.code === 'PERSONA_NO_ENCONTRADA') {
      this.consulta.set(null);
      this.cargaForm.patchValue({ idBoleta: '' }, { emitEvent: false });
    }
  }

  private sincronizarCargaConConsulta(): void {
    const consulta = this.consulta();
    if (!consulta) {
      return;
    }

    const boletasActivas = this.boletasActivas();
    this.cargaForm.patchValue(
      {
        numeroCelular: consulta.numeroCelular,
        idBoleta: boletasActivas.length === 1 ? boletasActivas[0].id.toString() : '',
      },
      { emitEvent: false }
    );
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
