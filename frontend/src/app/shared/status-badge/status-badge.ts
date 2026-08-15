import { Component, input } from '@angular/core';

import { EstadoSoporte } from '../../core/models/soporte';

@Component({
  selector: 'app-status-badge',
  imports: [],
  templateUrl: './status-badge.html',
  styleUrl: './status-badge.scss',
})
export class StatusBadge {
  readonly estado = input.required<EstadoSoporte>();
}
