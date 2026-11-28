import { HttpErrorResponse } from '@angular/common/http';
import {
  Component,
  DestroyRef,
  ElementRef,
  inject,
  OnInit,
  signal,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import {
  AbstractControl,
  FormBuilder,
  ReactiveFormsModule,
  ValidationErrors,
  ValidatorFn,
  Validators,
} from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { catchError, EMPTY } from 'rxjs';

import {
  CreateEquipmentRequest,
  EquipmentCategory,
  EquipmentProduct,
  UpdateEquipmentRequest,
} from '../../../core/models/equipment.model';
import { EquipmentService } from '../services/equipment.service';

function toNullableNumber(value: unknown): number | null {
  if (value === null || value === undefined || value === '') {
    return null;
  }
  const num =
    typeof value === 'number' ? value : Number(String(value).trim());
  return Number.isFinite(num) ? num : null;
}

function trimmedRequiredValidator(
  control: AbstractControl,
): ValidationErrors | null {
  const val = control.value;
  if (typeof val !== 'string' || val.trim().length === 0) {
    return { required: true };
  }
  return null;
}

function trimmedMaxLengthValidator(max: number): ValidatorFn {
  return (control: AbstractControl): ValidationErrors | null => {
    const val = control.value;
    if (typeof val === 'string' && val.trim().length > max) {
      return {
        maxlength: { requiredLength: max, actualLength: val.trim().length },
      };
    }
    return null;
  };
}

function integerValidator(
  control: AbstractControl,
): ValidationErrors | null {
  const value = control.value;
  if (value === null || value === undefined || value === '') {
    return null;
  }
  const num = typeof value === 'number' ? value : Number(value);
  if (!Number.isFinite(num) || !Number.isInteger(num)) {
    return { integer: true };
  }
  return null;
}

function playingSurfacePairValidator(
  group: AbstractControl,
): ValidationErrors | null {
  const lengthVal = toNullableNumber(group.get('lengthMm')?.value);
  const widthVal = toNullableNumber(group.get('widthMm')?.value);
  if (
    (lengthVal === null && widthVal !== null) ||
    (lengthVal !== null && widthVal === null)
  ) {
    return { playingSurfaceIncomplete: true };
  }
  return null;
}

function playingSurfaceWithinOuterValidator(
  root: AbstractControl,
): ValidationErrors | null {
  const outerLength = toNullableNumber(root.get('outer.lengthMm')?.value);
  const outerWidth = toNullableNumber(root.get('outer.widthMm')?.value);
  const playingLength = toNullableNumber(
    root.get('playingSurface.lengthMm')?.value,
  );
  const playingWidth = toNullableNumber(
    root.get('playingSurface.widthMm')?.value,
  );

  const errors: ValidationErrors = {};
  if (
    outerLength !== null &&
    playingLength !== null &&
    playingLength > outerLength
  ) {
    errors['playingLengthExceedsOuter'] = true;
  }
  if (
    outerWidth !== null &&
    playingWidth !== null &&
    playingWidth > outerWidth
  ) {
    errors['playingWidthExceedsOuter'] = true;
  }
  return Object.keys(errors).length > 0 ? errors : null;
}

@Component({
  selector: 'app-equipment-form',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './equipment-form.component.html',
  styleUrl: './equipment-form.component.scss',
})
export class EquipmentFormComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly equipmentService = inject(EquipmentService);
  private readonly destroyRef = inject(DestroyRef);
  private readonly elementRef = inject(ElementRef<HTMLElement>);

  readonly equipmentId = signal<string | null>(null);
  readonly isEditMode = signal(false);
  readonly version = signal<number | null>(null);
  readonly categories = signal<EquipmentCategory[]>([]);

  readonly isLoading = signal(false);
  readonly isSubmitting = signal(false);
  readonly isReloading = signal(false);
  readonly submitted = signal(false);

  readonly loadError = signal<string | null>(null);
  readonly formError = signal<string | null>(null);
  readonly unmatchedErrors = signal<string[]>([]);
  readonly conflictError = signal<string | null>(null);
  readonly reloadNotFound = signal(false);

  readonly form = this.fb.nonNullable.group(
    {
      categoryCode: ['', [Validators.required]],
      brand: [
        '',
        [trimmedRequiredValidator, trimmedMaxLengthValidator(100)],
      ],
      name: [
        '',
        [trimmedRequiredValidator, trimmedMaxLengthValidator(150)],
      ],
      outer: this.fb.nonNullable.group({
        lengthMm: this.fb.control<number | null>(null, [
          Validators.required,
          integerValidator,
          Validators.min(300),
          Validators.max(6000),
        ]),
        widthMm: this.fb.control<number | null>(null, [
          Validators.required,
          integerValidator,
          Validators.min(300),
          Validators.max(6000),
        ]),
        heightMm: this.fb.control<number | null>(null, [
          integerValidator,
          Validators.min(1),
          Validators.max(3000),
        ]),
      }),
      playingSurface: this.fb.nonNullable.group(
        {
          lengthMm: this.fb.control<number | null>(null, [
            integerValidator,
            Validators.min(1),
          ]),
          widthMm: this.fb.control<number | null>(null, [
            integerValidator,
            Validators.min(1),
          ]),
        },
        { validators: [playingSurfacePairValidator] },
      ),
      clearances: this.fb.nonNullable.group({
        frontMm: this.fb.control<number | null>(null, [
          Validators.required,
          integerValidator,
          Validators.min(0),
          Validators.max(5000),
        ]),
        backMm: this.fb.control<number | null>(null, [
          Validators.required,
          integerValidator,
          Validators.min(0),
          Validators.max(5000),
        ]),
        leftMm: this.fb.control<number | null>(null, [
          Validators.required,
          integerValidator,
          Validators.min(0),
          Validators.max(5000),
        ]),
        rightMm: this.fb.control<number | null>(null, [
          Validators.required,
          integerValidator,
          Validators.min(0),
          Validators.max(5000),
        ]),
      }),
    },
    { validators: [playingSurfaceWithinOuterValidator] },
  );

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

    const id = this.route.snapshot.paramMap.get('id');
    if (id) {
      this.isEditMode.set(true);
      this.equipmentId.set(id);
      this.fetchEquipment(id, false);
    }
  }

  submit(): void {
    if (this.isSubmitting() || this.isLoading()) {
      return;
    }

    this.submitted.set(true);
    this.formError.set(null);
    this.unmatchedErrors.set([]);
    this.conflictError.set(null);

    if (this.form.invalid) {
      this.form.markAllAsTouched();
      this.focusFirstInvalidControl();
      return;
    }

    const basePayload = this.buildPayload();
    this.isSubmitting.set(true);

    if (this.isEditMode()) {
      const id = this.equipmentId();
      const currentVersion = this.version();
      if (!id || currentVersion === null) {
        this.formError.set('Equipment version information is missing.');
        this.isSubmitting.set(false);
        return;
      }

      const updatePayload: UpdateEquipmentRequest = {
        ...basePayload,
        version: currentVersion,
      };

      this.equipmentService
        .updateEquipment(id, updatePayload)
        .pipe(takeUntilDestroyed(this.destroyRef))
        .subscribe({
          next: (updated) => {
            this.isSubmitting.set(false);
            this.router.navigate(['/equipment', updated.id]);
          },
          error: (error: HttpErrorResponse) => {
            this.isSubmitting.set(false);
            this.handleSubmitError(error);
          },
        });
    } else {
      this.equipmentService
        .createEquipment(basePayload)
        .pipe(takeUntilDestroyed(this.destroyRef))
        .subscribe({
          next: (created) => {
            this.isSubmitting.set(false);
            this.router.navigate(['/equipment', created.id]);
          },
          error: (error: HttpErrorResponse) => {
            this.isSubmitting.set(false);
            this.handleSubmitError(error);
          },
        });
    }
  }

  reloadLatest(): void {
    const id = this.equipmentId();
    if (!id || this.isReloading()) {
      return;
    }
    this.fetchEquipment(id, true);
  }

  cancel(): void {
    const id = this.equipmentId();
    if (this.isEditMode() && id) {
      this.router.navigate(['/equipment', id]);
    } else {
      this.router.navigate(['/equipment']);
    }
  }

  private fetchEquipment(id: string, isReload: boolean): void {
    if (isReload) {
      this.isReloading.set(true);
      this.reloadNotFound.set(false);
    } else {
      this.isLoading.set(true);
      this.loadError.set(null);
    }

    this.equipmentService
      .getEquipmentById(id)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (product: EquipmentProduct) => {
          if (!product.isCustom) {
            this.router.navigate(['/equipment', product.id]);
            return;
          }

          this.patchFormFromProduct(product);
          this.version.set(product.version);
          this.conflictError.set(null);
          this.formError.set(null);
          this.unmatchedErrors.set([]);
          this.form.markAsPristine();
          this.form.markAsUntouched();

          if (isReload) {
            this.isReloading.set(false);
          } else {
            this.isLoading.set(false);
          }
        },
        error: (error: HttpErrorResponse) => {
          const detail = error.error?.detail;
          if (isReload) {
            this.isReloading.set(false);
            if (error.status === 404) {
              this.conflictError.set(null);
              this.reloadNotFound.set(true);
              this.formError.set(
                detail || 'This equipment item no longer exists.',
              );
            } else {
              this.formError.set(
                detail || 'Unable to reload latest equipment details.',
              );
            }
          } else {
            this.isLoading.set(false);
            this.loadError.set(
              error.status === 404
                ? detail || 'This equipment item could not be found.'
                : error.status === 0
                  ? 'Unable to reach the server. Check that the backend is running.'
                  : detail || 'Unable to load equipment details.',
            );
          }
        },
      });
  }

  private patchFormFromProduct(product: EquipmentProduct): void {
    this.form.patchValue({
      categoryCode: product.category.code,
      brand: product.brand,
      name: product.name,
      outer: {
        lengthMm: product.outer.lengthMm,
        widthMm: product.outer.widthMm,
        heightMm: product.outer.heightMm,
      },
      playingSurface: {
        lengthMm: product.playingSurface?.lengthMm ?? null,
        widthMm: product.playingSurface?.widthMm ?? null,
      },
      clearances: {
        frontMm: product.clearances.frontMm,
        backMm: product.clearances.backMm,
        leftMm: product.clearances.leftMm,
        rightMm: product.clearances.rightMm,
      },
    });
  }

  private buildPayload(): CreateEquipmentRequest {
    const raw = this.form.getRawValue();
    const heightMm = toNullableNumber(raw.outer.heightMm);
    const playingLengthMm = toNullableNumber(raw.playingSurface.lengthMm);
    const playingWidthMm = toNullableNumber(raw.playingSurface.widthMm);

    const payload: CreateEquipmentRequest = {
      categoryCode: raw.categoryCode,
      brand: raw.brand.trim(),
      name: raw.name.trim(),
      outer: {
        lengthMm: toNullableNumber(raw.outer.lengthMm)!,
        widthMm: toNullableNumber(raw.outer.widthMm)!,
        ...(heightMm !== null ? { heightMm } : {}),
      },
      clearances: {
        frontMm: toNullableNumber(raw.clearances.frontMm)!,
        backMm: toNullableNumber(raw.clearances.backMm)!,
        leftMm: toNullableNumber(raw.clearances.leftMm)!,
        rightMm: toNullableNumber(raw.clearances.rightMm)!,
      },
    };

    if (playingLengthMm !== null && playingWidthMm !== null) {
      payload.playingSurface = {
        lengthMm: playingLengthMm,
        widthMm: playingWidthMm,
      };
    }

    return payload;
  }

  private handleSubmitError(error: HttpErrorResponse): void {
    const detail: string | undefined = error.error?.detail;

    if (error.status === 409) {
      this.conflictError.set(
        detail || 'This equipment was modified elsewhere.',
      );
      return;
    }

    if (error.status === 400) {
      const fieldErrors = error.error?.errors as
        | Record<string, string>
        | undefined;
      const unmatched: string[] = [];

      if (fieldErrors && Object.keys(fieldErrors).length > 0) {
        for (const [key, message] of Object.entries(fieldErrors)) {
          if (key === 'playingSurface.validPair') {
            this.form.controls.playingSurface.setErrors({
              serverError: message,
            });
            this.form.controls.playingSurface.markAsTouched();
          } else {
            const control = this.form.get(key);
            if (control) {
              control.setErrors({ serverError: message });
              control.markAsTouched();
            } else {
              unmatched.push(`${key}: ${message}`);
            }
          }
        }
        this.unmatchedErrors.set(unmatched);
        this.formError.set(
          detail || 'Please review the highlighted fields.',
        );
      } else {
        this.unmatchedErrors.set([]);
        this.formError.set(
          detail || 'Some information is invalid. Please check the form.',
        );
      }
      return;
    }

    if (error.status === 403) {
      this.formError.set(
        detail || 'Seeded equipment items are read-only and cannot be modified.',
      );
      return;
    }

    if (error.status === 404) {
      this.formError.set(detail || 'This equipment item no longer exists.');
      return;
    }

    if (error.status === 0) {
      this.formError.set(
        'Unable to reach the server. Check that the backend is running.',
      );
      return;
    }

    this.formError.set(
      detail || 'Unable to save equipment. Please try again.',
    );
  }

  private focusFirstInvalidControl(): void {
    const firstInvalid = this.elementRef.nativeElement.querySelector(
      'input.ng-invalid, select.ng-invalid',
    ) as HTMLElement | null;
    firstInvalid?.focus();
  }

  controlError(path: string, label: string): string | null {
    const control = this.form.get(path);
    if (!control || !control.errors || (!control.touched && !this.submitted())) {
      return null;
    }
    if (control.errors['serverError']) {
      return String(control.errors['serverError']);
    }
    if (control.errors['required']) {
      return `${label} is required.`;
    }
    if (control.errors['maxlength']) {
      const req = control.errors['maxlength'].requiredLength;
      return `${label} cannot exceed ${req} characters.`;
    }
    if (control.errors['integer']) {
      return `${label} must be a whole number.`;
    }
    if (control.errors['min'] || control.errors['max']) {
      const min = control.errors['min']?.min;
      const max = control.errors['max']?.max;
      if (min !== undefined && max !== undefined) {
        return `${label} must be between ${min} and ${max}.`;
      }
      if (min !== undefined) {
        return `${label} must be at least ${min}.`;
      }
      if (max !== undefined) {
        return `${label} must be at most ${max}.`;
      }
    }
    return `${label} is invalid.`;
  }
}
