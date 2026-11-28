import { HttpErrorResponse } from '@angular/common/http';
import { Component, DestroyRef, inject, OnInit, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import {
  catchError,
  debounceTime,
  distinctUntilChanged,
  EMPTY,
  Subject,
  switchMap,
} from 'rxjs';

import {
  EquipmentCategory,
  EquipmentPage,
  EquipmentProduct,
} from '../../../core/models/equipment.model';
import { EquipmentService } from '../services/equipment.service';

export type EquipmentSourceFilter = 'ALL' | 'CUSTOM' | 'SEEDED';

@Component({
  selector: 'app-equipment-list',
  standalone: true,
  imports: [RouterLink],
  templateUrl: './equipment-list.component.html',
  styleUrl: './equipment-list.component.scss',
})
export class EquipmentListComponent implements OnInit {
  private readonly equipmentService = inject(EquipmentService);
  private readonly destroyRef = inject(DestroyRef);

  private readonly searchInput$ = new Subject<string>();
  private readonly loadTrigger$ = new Subject<void>();

  readonly equipment = signal<EquipmentProduct[]>([]);
  readonly categories = signal<EquipmentCategory[]>([]);
  readonly isLoading = signal(false);
  readonly errorMessage = signal<string | null>(null);

  readonly searchInputValue = signal('');
  readonly searchTerm = signal('');
  readonly selectedCategory = signal('');
  readonly sourceFilter = signal<EquipmentSourceFilter>('ALL');

  readonly page = signal(0);
  readonly pageSize = 12;
  readonly totalElements = signal(0);
  readonly totalPages = signal(0);

  ngOnInit(): void {
    this.equipmentService
      .getCategories()
      .pipe(
        catchError(() => EMPTY),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe((categories) => {
        this.categories.set(categories);
      });

    this.searchInput$
      .pipe(
        debounceTime(300),
        distinctUntilChanged(),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe((term) => {
        this.searchTerm.set(term);
        this.page.set(0);
        this.loadTrigger$.next();
      });

    this.loadTrigger$
      .pipe(
        switchMap(() => {
          this.isLoading.set(true);
          this.errorMessage.set(null);

          const isCustomParam =
            this.sourceFilter() === 'CUSTOM'
              ? true
              : this.sourceFilter() === 'SEEDED'
                ? false
                : undefined;

          return this.equipmentService
            .getEquipment({
              categoryCode: this.selectedCategory() || undefined,
              search: this.searchTerm().trim() || undefined,
              isCustom: isCustomParam,
              page: this.page(),
              size: this.pageSize,
              sortBy: 'NAME',
              direction: 'ASC',
            })
            .pipe(
              catchError((error: HttpErrorResponse) => {
                const detail = error.error?.detail;
                this.errorMessage.set(
                  error.status === 0
                    ? 'Unable to reach the server. Check that the backend is running.'
                    : detail || 'Unable to load equipment. Please try again.',
                );
                this.isLoading.set(false);
                return EMPTY;
              }),
            );
        }),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe((result: EquipmentPage) => {
        this.equipment.set(result.items);
        this.totalElements.set(result.totalElements);
        this.totalPages.set(result.totalPages);
        this.isLoading.set(false);
      });

    this.loadEquipment();
  }

  loadEquipment(): void {
    this.loadTrigger$.next();
  }

  onSearchInput(event: Event): void {
    const value = (event.target as HTMLInputElement).value;
    this.searchInputValue.set(value);
    this.searchInput$.next(value);
  }

  onCategoryChange(event: Event): void {
    this.selectedCategory.set((event.target as HTMLSelectElement).value);
    this.page.set(0);
    this.loadEquipment();
  }

  onSourceChange(source: EquipmentSourceFilter): void {
    this.sourceFilter.set(source);
    this.page.set(0);
    this.loadEquipment();
  }

  clearFilters(): void {
    this.searchInputValue.set('');
    this.searchTerm.set('');
    this.selectedCategory.set('');
    this.sourceFilter.set('ALL');
    this.page.set(0);
    this.loadEquipment();
  }

  previousPage(): void {
    if (this.page() > 0) {
      this.page.update((current) => current - 1);
      this.loadEquipment();
    }
  }

  nextPage(): void {
    if (this.page() + 1 < this.totalPages()) {
      this.page.update((current) => current + 1);
      this.loadEquipment();
    }
  }

  formatDimension(value: number | null | undefined): string {
    return value === null || value === undefined ? '—' : `${value} mm`;
  }
}
