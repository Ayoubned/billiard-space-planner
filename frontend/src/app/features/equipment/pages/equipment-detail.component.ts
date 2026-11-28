import { HttpErrorResponse } from '@angular/common/http';
import { Component, DestroyRef, inject, OnInit, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';

import { EquipmentProduct } from '../../../core/models/equipment.model';
import { ConfirmService } from '../services/confirm.service';
import { EquipmentService } from '../services/equipment.service';

@Component({
  selector: 'app-equipment-detail',
  standalone: true,
  imports: [RouterLink],
  templateUrl: './equipment-detail.component.html',
  styleUrl: './equipment-detail.component.scss',
})
export class EquipmentDetailComponent implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly equipmentService = inject(EquipmentService);
  private readonly confirmService = inject(ConfirmService);
  private readonly destroyRef = inject(DestroyRef);

  readonly equipment = signal<EquipmentProduct | null>(null);
  readonly isLoading = signal(true);
  readonly errorMessage = signal<string | null>(null);
  readonly isDeleting = signal(false);
  readonly deleteError = signal<string | null>(null);

  ngOnInit(): void {
    const id = this.route.snapshot.paramMap.get('id');

    if (!id) {
      this.errorMessage.set('Invalid equipment identifier.');
      this.isLoading.set(false);
      return;
    }

    this.loadEquipment(id);
  }

  loadEquipment(id: string): void {
    this.isLoading.set(true);
    this.errorMessage.set(null);

    this.equipmentService
      .getEquipmentById(id)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (product) => {
          this.equipment.set(product);
          this.isLoading.set(false);
        },
        error: (error: HttpErrorResponse) => {
          this.errorMessage.set(this.mapErrorMessage(error, 'load'));
          this.isLoading.set(false);
        },
      });
  }

  onDelete(): void {
    const item = this.equipment();
    if (!item || !item.isCustom || this.isDeleting()) {
      return;
    }

    const confirmed = this.confirmService.confirm(
      `Delete "${item.brand} ${item.name}"? This action cannot be undone.`,
    );
    if (!confirmed) {
      return;
    }

    this.isDeleting.set(true);
    this.deleteError.set(null);

    this.equipmentService
      .deleteEquipment(item.id)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: () => {
          this.router.navigate(['/equipment']);
        },
        error: (error: HttpErrorResponse) => {
          this.deleteError.set(this.mapErrorMessage(error, 'delete'));
          this.isDeleting.set(false);
        },
      });
  }

  formatDimension(value: number | null | undefined): string {
    return value === null || value === undefined ? '—' : `${value} mm`;
  }

  private mapErrorMessage(
    error: HttpErrorResponse,
    action: 'load' | 'delete',
  ): string {
    const detail = error.error?.detail;
    if (error.status === 0) {
      return 'Unable to reach the server. Check that the backend is running.';
    }
    if (error.status === 404) {
      return detail || 'This equipment item could not be found.';
    }
    if (error.status === 403) {
      return detail || 'Seeded equipment items are read-only and cannot be deleted.';
    }
    return detail || (action === 'delete'
      ? 'Unable to delete this equipment item. Please try again.'
      : 'Unable to load equipment details. Please try again.');
  }
}
