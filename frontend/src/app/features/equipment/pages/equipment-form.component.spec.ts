import { HttpErrorResponse } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import {
  ActivatedRoute,
  convertToParamMap,
  provideRouter,
  Router,
} from '@angular/router';
import { of, Subject, throwError } from 'rxjs';

import {
  EquipmentCategory,
  EquipmentProduct,
} from '../../../core/models/equipment.model';
import { EquipmentService } from '../services/equipment.service';
import { EquipmentFormComponent } from './equipment-form.component';

describe('EquipmentFormComponent', () => {
  let getCategoriesMock: ReturnType<typeof vi.fn>;
  let getEquipmentByIdMock: ReturnType<typeof vi.fn>;
  let createEquipmentMock: ReturnType<typeof vi.fn>;
  let updateEquipmentMock: ReturnType<typeof vi.fn>;
  let navigateMock: ReturnType<typeof vi.fn>;

  const categories: EquipmentCategory[] = [
    { code: 'AMERICAN_POOL', name: 'American Pool', sortOrder: 1 },
    { code: 'ENGLISH_POOL', name: 'English Pool', sortOrder: 3 },
  ];

  const customProduct: EquipmentProduct = {
    id: '33333333-0000-0000-0000-000000000001',
    category: { code: 'ENGLISH_POOL', name: 'English Pool' },
    brand: 'CustomBrand',
    name: 'Custom 7ft',
    isCustom: true,
    outer: { lengthMm: 2120, widthMm: 1205, heightMm: 830 },
    playingSurface: { lengthMm: 1830, widthMm: 915 },
    clearances: { frontMm: 1450, backMm: 1450, leftMm: 1400, rightMm: 1400 },
    version: 2,
  };

  const seededProduct: EquipmentProduct = {
    ...customProduct,
    id: '22222222-0000-0000-0000-000000000004',
    isCustom: false,
  };

  function setupComponent(routeId?: string) {
    TestBed.configureTestingModule({
      imports: [EquipmentFormComponent],
      providers: [
        provideRouter([]),
        {
          provide: EquipmentService,
          useValue: {
            getCategories: getCategoriesMock,
            getEquipmentById: getEquipmentByIdMock,
            createEquipment: createEquipmentMock,
            updateEquipment: updateEquipmentMock,
          },
        },
        {
          provide: ActivatedRoute,
          useValue: {
            snapshot: {
              paramMap: convertToParamMap(routeId ? { id: routeId } : {}),
            },
          },
        },
      ],
    });

    const router = TestBed.inject(Router);
    navigateMock = vi.spyOn(router, 'navigate').mockResolvedValue(true);

    return TestBed.createComponent(EquipmentFormComponent);
  }

  function fillValidCreateForm(component: EquipmentFormComponent): void {
    component.form.patchValue({
      categoryCode: 'ENGLISH_POOL',
      brand: '  Rasson  ',
      name: '  Custom Table  ',
      outer: { lengthMm: 2200, widthMm: 1250, heightMm: 820 },
      playingSurface: { lengthMm: 1830, widthMm: 915 },
      clearances: { frontMm: 1450, backMm: 1450, leftMm: 1400, rightMm: 1400 },
    });
  }

  beforeEach(() => {
    getCategoriesMock = vi.fn().mockReturnValue(of(categories));
    getEquipmentByIdMock = vi.fn().mockReturnValue(of(customProduct));
    createEquipmentMock = vi.fn().mockReturnValue(of(customProduct));
    updateEquipmentMock = vi.fn().mockReturnValue(of({ ...customProduct, version: 3 }));
  });

  it('should start with null required numeric fields, empty category placeholder, and labelled inputs', () => {
    const fixture = setupComponent();
    fixture.detectChanges();

    const comp = fixture.componentInstance;
    expect(comp.form.controls.outer.controls.lengthMm.value).toBeNull();
    expect(comp.form.controls.outer.controls.widthMm.value).toBeNull();
    expect(comp.form.controls.clearances.controls.frontMm.value).toBeNull();

    const compiled = fixture.nativeElement as HTMLElement;
    const categoryOptions = Array.from(
      compiled.querySelectorAll('#eq-category option'),
    );
    expect(categoryOptions[0].getAttribute('value')).toBe('');

    // Verify all inputs have matching <label for> and required/unit markers
    const inputs = Array.from(compiled.querySelectorAll('input, select'));
    for (const input of inputs) {
      const id = input.getAttribute('id');
      expect(id).toBeTruthy();
      const label = compiled.querySelector(`label[for="${id}"]`);
      expect(label).not.toBeNull();
      if (id?.startsWith('eq-outer') || id?.startsWith('eq-playing') || id?.startsWith('eq-clearance')) {
        expect(label?.textContent).toContain('(mm)');
      }
    }
  });

  it('should not disable submit when invalid, and on invalid click mark touched, show errors, and focus first invalid control', () => {
    const fixture = setupComponent();
    fixture.detectChanges();

    const compiled = fixture.nativeElement as HTMLElement;
    const submitBtn = compiled.querySelector(
      'button[type="submit"]',
    ) as HTMLButtonElement;
    expect(submitBtn.disabled).toBe(false);

    const categorySelect = compiled.querySelector(
      '#eq-category',
    ) as HTMLSelectElement;
    const focusSpy = vi.spyOn(categorySelect, 'focus');

    submitBtn.click();
    fixture.detectChanges();

    expect(fixture.componentInstance.form.touched).toBe(true);
    expect(compiled.querySelectorAll('.eq-field-error').length).toBeGreaterThan(0);
    expect(focusSpy).toHaveBeenCalled();
    expect(createEquipmentMock).not.toHaveBeenCalled();
  });

  it('should enforce bounds, integer validation, blank after trim, playing surface pair, and re-validate when outer length lowers', () => {
    const fixture = setupComponent();
    fixture.detectChanges();
    const comp = fixture.componentInstance;

    // Blank after trim
    comp.form.controls.brand.setValue('   ');
    expect(comp.form.controls.brand.hasError('required')).toBe(true);
    comp.form.controls.name.setValue('   ');
    expect(comp.form.controls.name.hasError('required')).toBe(true);

    // Bounds & integer
    comp.form.controls.outer.controls.lengthMm.setValue(299);
    expect(comp.form.controls.outer.controls.lengthMm.hasError('min')).toBe(true);
    comp.form.controls.outer.controls.lengthMm.setValue(6001);
    expect(comp.form.controls.outer.controls.lengthMm.hasError('max')).toBe(true);
    comp.form.controls.outer.controls.lengthMm.setValue(2120.5);
    expect(comp.form.controls.outer.controls.lengthMm.hasError('integer')).toBe(true);

    comp.form.controls.outer.controls.heightMm.setValue(3001);
    expect(comp.form.controls.outer.controls.heightMm.hasError('max')).toBe(true);
    comp.form.controls.clearances.controls.frontMm.setValue(5001);
    expect(comp.form.controls.clearances.controls.frontMm.hasError('max')).toBe(true);

    // Playing surface pair incomplete
    comp.form.controls.playingSurface.controls.lengthMm.setValue(1800);
    comp.form.controls.playingSurface.controls.widthMm.setValue(null);
    expect(
      comp.form.controls.playingSurface.hasError('playingSurfaceIncomplete'),
    ).toBe(true);

    // Set valid playing surface with larger outer, then lower outer length below playing surface
    comp.form.controls.outer.controls.lengthMm.setValue(2500);
    comp.form.controls.outer.controls.widthMm.setValue(1400);
    comp.form.controls.playingSurface.controls.lengthMm.setValue(2000);
    comp.form.controls.playingSurface.controls.widthMm.setValue(1000);
    expect(comp.form.hasError('playingLengthExceedsOuter')).toBe(false);

    comp.form.controls.outer.controls.lengthMm.setValue(1800);
    comp.form.controls.outer.controls.lengthMm.markAsTouched();
    fixture.detectChanges();

    expect(comp.form.hasError('playingLengthExceedsOuter')).toBe(true);
    const compiled = fixture.nativeElement as HTMLElement;
    expect(
      compiled.querySelector('[data-testid="playing-length-exceeds-error"]'),
    ).not.toBeNull();
  });

  it('should omit empty optional fields (never empty string or NaN), omit version on create, and redirect to detail', () => {
    const fixture = setupComponent();
    fixture.detectChanges();
    const comp = fixture.componentInstance;

    fillValidCreateForm(comp);

    // Clear optional height and playing surface inputs via DOM
    const compiled = fixture.nativeElement as HTMLElement;
    const heightInput = compiled.querySelector(
      '#eq-outer-height',
    ) as HTMLInputElement;
    const playLenInput = compiled.querySelector(
      '#eq-playing-length',
    ) as HTMLInputElement;
    const playWidthInput = compiled.querySelector(
      '#eq-playing-width',
    ) as HTMLInputElement;

    heightInput.value = '';
    heightInput.dispatchEvent(new Event('input'));
    playLenInput.value = '';
    playLenInput.dispatchEvent(new Event('input'));
    playWidthInput.value = '';
    playWidthInput.dispatchEvent(new Event('input'));

    expect(comp.form.controls.outer.controls.heightMm.value).toBeNull();
    expect(comp.form.controls.playingSurface.controls.lengthMm.value).toBeNull();

    comp.submit();

    expect(createEquipmentMock).toHaveBeenCalledOnce();
    const sentPayload = createEquipmentMock.mock.calls[0][0];

    expect(sentPayload).toEqual({
      categoryCode: 'ENGLISH_POOL',
      brand: 'Rasson',
      name: 'Custom Table',
      outer: { lengthMm: 2200, widthMm: 1250 },
      clearances: { frontMm: 1450, backMm: 1450, leftMm: 1400, rightMm: 1400 },
    });
    expect('heightMm' in sentPayload.outer).toBe(false);
    expect('playingSurface' in sentPayload).toBe(false);
    expect('version' in sentPayload).toBe(false);
    expect(navigateMock).toHaveBeenCalledWith(['/equipment', customProduct.id]);
  });

  it('should prevent double submit while request is in flight', () => {
    const pending$ = new Subject<EquipmentProduct>();
    createEquipmentMock.mockReturnValue(pending$);

    const fixture = setupComponent();
    fixture.detectChanges();
    const comp = fixture.componentInstance;

    fillValidCreateForm(comp);
    comp.submit();
    fixture.detectChanges();

    const submitBtn = (fixture.nativeElement as HTMLElement).querySelector(
      'button[type="submit"]',
    ) as HTMLButtonElement;
    expect(submitBtn.disabled).toBe(true);

    // Second submit call while in flight must be ignored
    comp.submit();
    expect(createEquipmentMock).toHaveBeenCalledOnce();
  });

  it('should show loading state on edit and redirect seeded item before rendering the form', () => {
    const pending$ = new Subject<EquipmentProduct>();
    getEquipmentByIdMock.mockReturnValue(pending$);

    const fixture = setupComponent(seededProduct.id);
    fixture.detectChanges();

    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.querySelector('.eq-loader')).not.toBeNull();
    expect(compiled.querySelector('form')).toBeNull();

    // Emit seeded product -> redirects to detail, form never rendered
    pending$.next(seededProduct);
    pending$.complete();
    fixture.detectChanges();

    expect(navigateMock).toHaveBeenCalledWith(['/equipment', seededProduct.id]);
    expect(compiled.querySelector('form')).toBeNull();
  });

  it('should load custom item on edit and send loaded version with PUT', () => {
    const fixture = setupComponent(customProduct.id);
    fixture.detectChanges();
    const comp = fixture.componentInstance;

    expect(comp.version()).toBe(2);
    expect(comp.form.controls.name.value).toBe('Custom 7ft');

    comp.form.controls.name.setValue('Custom 7ft Edited');
    comp.submit();

    expect(updateEquipmentMock).toHaveBeenCalledWith(
      customProduct.id,
      expect.objectContaining({
        name: 'Custom 7ft Edited',
        version: 2,
      }),
    );
    expect(navigateMock).toHaveBeenCalledWith(['/equipment', customProduct.id]);
  });

  it('should map 400 field errors including playingSurface.validPair and unmatched keys, or show detail fallback', () => {
    createEquipmentMock.mockReturnValue(
      throwError(
        () =>
          new HttpErrorResponse({
            status: 400,
            error: {
              detail: 'One or more request fields are invalid',
              errors: {
                brand: 'Brand rejected by server',
                'outer.lengthMm': 'Outer length out of range',
                'playingSurface.validPair': 'Pair error from server',
                'extra.unknownField': 'Unexpected constraint failure',
              },
            },
          }),
      ),
    );

    const fixture = setupComponent();
    fixture.detectChanges();
    const comp = fixture.componentInstance;

    fillValidCreateForm(comp);
    comp.submit();
    fixture.detectChanges();

    const compiled = fixture.nativeElement as HTMLElement;
    expect(comp.form.controls.brand.getError('serverError')).toBe(
      'Brand rejected by server',
    );
    expect(
      comp.form.controls.outer.controls.lengthMm.getError('serverError'),
    ).toBe('Outer length out of range');
    expect(
      compiled.querySelector('[data-testid="playing-surface-server-error"]')
        ?.textContent,
    ).toContain('Pair error from server');
    expect(compiled.querySelector('.eq-error-list')?.textContent).toContain(
      'extra.unknownField: Unexpected constraint failure',
    );

    // Fallback to detail when errors map is absent
    createEquipmentMock.mockReturnValue(
      throwError(
        () =>
          new HttpErrorResponse({
            status: 400,
            error: {
              detail: 'Playing length cannot exceed total length',
            },
          }),
      ),
    );

    fillValidCreateForm(comp);
    comp.submit();
    fixture.detectChanges();

    expect(
      compiled.querySelector('[data-testid="form-error"]')?.textContent,
    ).toContain('Playing length cannot exceed total length');
  });

  it('should display 409 banner with warning, reload latest values/version, and handle 404 on reload', () => {
    const fixture = setupComponent(customProduct.id);
    fixture.detectChanges();
    const comp = fixture.componentInstance;

    updateEquipmentMock.mockReturnValue(
      throwError(
        () =>
          new HttpErrorResponse({
            status: 409,
            error: { detail: 'Conflict detected' },
          }),
      ),
    );

    comp.form.controls.name.setValue('Unsaved Local Edit');
    comp.submit();
    fixture.detectChanges();

    const compiled = fixture.nativeElement as HTMLElement;
    const banner = compiled.querySelector('[data-testid="conflict-banner"]');
    expect(banner).not.toBeNull();
    expect(banner?.textContent).toContain('Modified elsewhere');
    expect(banner?.textContent).toContain(
      'Reloading will replace your unsaved edits',
    );

    // Reload returns newer version 5
    const reloadedProduct: EquipmentProduct = {
      ...customProduct,
      name: 'Updated Elsewhere',
      version: 5,
    };
    getEquipmentByIdMock.mockReturnValue(of(reloadedProduct));

    const reloadBtn = banner?.querySelector('button') as HTMLButtonElement;
    reloadBtn.click();
    fixture.detectChanges();

    expect(comp.form.controls.name.value).toBe('Updated Elsewhere');
    expect(comp.version()).toBe(5);
    expect(comp.conflictError()).toBeNull();

    // Test 404 during reload -> shows clear message with link to list
    updateEquipmentMock.mockReturnValue(
      throwError(() => new HttpErrorResponse({ status: 409 })),
    );
    comp.submit();
    fixture.detectChanges();

    getEquipmentByIdMock.mockReturnValue(
      throwError(() => new HttpErrorResponse({ status: 404 })),
    );

    const reloadBtn2 = compiled.querySelector(
      '[data-testid="conflict-banner"] button',
    ) as HTMLButtonElement;
    reloadBtn2.click();
    fixture.detectChanges();

    const errorBanner = compiled.querySelector('[data-testid="form-error"]');
    expect(errorBanner?.textContent).toContain(
      'This equipment item no longer exists.',
    );
    const listLink = errorBanner?.querySelector('a') as HTMLAnchorElement;
    expect(listLink?.getAttribute('href')).toBe('/equipment');
  });
});
