import { HttpErrorResponse } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import {
  ActivatedRoute,
  convertToParamMap,
  provideRouter,
  Router,
} from '@angular/router';
import { of, Subject, throwError } from 'rxjs';

import { EquipmentProduct } from '../../../core/models/equipment.model';
import { ConfirmService } from '../services/confirm.service';
import { EquipmentService } from '../services/equipment.service';
import { EquipmentDetailComponent } from './equipment-detail.component';

describe('EquipmentDetailComponent', () => {
  let getEquipmentByIdMock: ReturnType<typeof vi.fn>;
  let deleteEquipmentMock: ReturnType<typeof vi.fn>;
  let confirmMock: ReturnType<typeof vi.fn>;
  let navigateMock: ReturnType<typeof vi.fn>;

  const customItem: EquipmentProduct = {
    id: '33333333-0000-0000-0000-000000000001',
    category: { code: 'ENGLISH_POOL', name: 'English Pool' },
    brand: 'CustomBrand',
    name: 'Custom 7ft',
    isCustom: true,
    outer: { lengthMm: 2120, widthMm: 1205, heightMm: 830 },
    playingSurface: { lengthMm: 1830, widthMm: 915 },
    clearances: { frontMm: 1450, backMm: 1450, leftMm: 1400, rightMm: 1400 },
    version: 0,
  };

  const seededBabyfoot: EquipmentProduct = {
    id: '22222222-0000-0000-0000-000000000007',
    category: { code: 'BABYFOOT', name: 'Babyfoot' },
    brand: 'Bonzini',
    name: 'B90',
    isCustom: false,
    outer: { lengthMm: 1500, widthMm: 1000, heightMm: null },
    playingSurface: null,
    clearances: { frontMm: 500, backMm: 500, leftMm: 800, rightMm: 800 },
    version: 0,
  };

  function createComponent(itemId: string) {
    TestBed.configureTestingModule({
      imports: [EquipmentDetailComponent],
      providers: [
        provideRouter([]),
        {
          provide: EquipmentService,
          useValue: {
            getEquipmentById: getEquipmentByIdMock,
            deleteEquipment: deleteEquipmentMock,
          },
        },
        {
          provide: ConfirmService,
          useValue: {
            confirm: confirmMock,
          },
        },
        {
          provide: ActivatedRoute,
          useValue: {
            snapshot: {
              paramMap: convertToParamMap({ id: itemId }),
            },
          },
        },
      ],
    });

    const router = TestBed.inject(Router);
    navigateMock = vi.spyOn(router, 'navigate').mockResolvedValue(true);

    return TestBed.createComponent(EquipmentDetailComponent);
  }

  beforeEach(() => {
    getEquipmentByIdMock = vi.fn().mockReturnValue(of(customItem));
    deleteEquipmentMock = vi.fn().mockReturnValue(of(void 0));
    confirmMock = vi.fn().mockReturnValue(true);
  });

  it('should display loading state initially', () => {
    const pending$ = new Subject<EquipmentProduct>();
    getEquipmentByIdMock.mockReturnValue(pending$);

    const fixture = createComponent(customItem.id);
    fixture.detectChanges();

    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.querySelector('.eq-loader')).not.toBeNull();
    expect(compiled.textContent).toContain('Loading equipment details...');
  });

  it('should display all fields, clearances labels, and Edit/Delete actions for custom item', () => {
    const fixture = createComponent(customItem.id);
    fixture.detectChanges();

    const compiled = fixture.nativeElement as HTMLElement;

    expect(compiled.textContent).toContain('CustomBrand Custom 7ft');
    expect(compiled.textContent).toContain('2120 mm');
    expect(compiled.textContent).toContain('1205 mm');
    expect(compiled.textContent).toContain('830 mm');
    expect(
      compiled.querySelector('[data-testid="playing-surface-section"]'),
    ).not.toBeNull();
    expect(compiled.textContent).toContain('1830 mm');
    expect(compiled.textContent).toContain('915 mm');

    expect(compiled.textContent).toContain('Short ends (front/back)');
    expect(compiled.textContent).toContain('Long sides (left/right)');
    expect(compiled.textContent).toContain('1450 mm');
    expect(compiled.textContent).toContain('1400 mm');

    const editLink = compiled.querySelector('.eq-actions a');
    expect(editLink).not.toBeNull();
    expect(editLink?.textContent?.trim()).toBe('Edit');
    expect(editLink?.getAttribute('href')).toBe(
      `/equipment/${customItem.id}/edit`,
    );

    const deleteButton = compiled.querySelector('.eq-actions button');
    expect(deleteButton).not.toBeNull();
    expect(deleteButton?.textContent?.trim()).toBe('Delete');
  });

  it('should render dash for null height, hide playing surface when null, and hide Edit/Delete for seeded item', () => {
    getEquipmentByIdMock.mockReturnValue(of(seededBabyfoot));

    const fixture = createComponent(seededBabyfoot.id);
    fixture.detectChanges();

    const compiled = fixture.nativeElement as HTMLElement;

    expect(compiled.textContent).toContain('Bonzini B90');
    expect(compiled.textContent).toContain('1500 mm');
    expect(compiled.textContent).toContain('1000 mm');
    expect(compiled.textContent).toContain('—');
    expect(
      compiled.querySelector('[data-testid="playing-surface-section"]'),
    ).toBeNull();
    expect(compiled.querySelector('.eq-actions')).toBeNull();
    expect(compiled.textContent).not.toContain('Edit');
    expect(compiled.textContent).not.toContain('Delete');
  });

  it('should not delete when user cancels confirmation', () => {
    confirmMock.mockReturnValue(false);

    const fixture = createComponent(customItem.id);
    fixture.detectChanges();

    const compiled = fixture.nativeElement as HTMLElement;
    const deleteBtn = compiled.querySelector(
      '.eq-actions button',
    ) as HTMLButtonElement;
    deleteBtn.click();

    expect(confirmMock).toHaveBeenCalledOnce();
    expect(deleteEquipmentMock).not.toHaveBeenCalled();
    expect(navigateMock).not.toHaveBeenCalled();
  });

  it('should delete and redirect to list when user confirms', () => {
    confirmMock.mockReturnValue(true);

    const fixture = createComponent(customItem.id);
    fixture.detectChanges();

    const compiled = fixture.nativeElement as HTMLElement;
    const deleteBtn = compiled.querySelector(
      '.eq-actions button',
    ) as HTMLButtonElement;
    deleteBtn.click();

    expect(confirmMock).toHaveBeenCalledOnce();
    expect(deleteEquipmentMock).toHaveBeenCalledWith(customItem.id);
    expect(navigateMock).toHaveBeenCalledWith(['/equipment']);
  });

  it('should show error message and stay on page when delete fails with 403 or 404', () => {
    deleteEquipmentMock.mockReturnValue(
      throwError(
        () =>
          new HttpErrorResponse({
            status: 403,
            error: { detail: 'Seeded equipment cannot be deleted' },
          }),
      ),
    );

    const fixture = createComponent(customItem.id);
    fixture.detectChanges();

    const compiled = fixture.nativeElement as HTMLElement;
    const deleteBtn = compiled.querySelector(
      '.eq-actions button',
    ) as HTMLButtonElement;
    deleteBtn.click();
    fixture.detectChanges();

    expect(navigateMock).not.toHaveBeenCalled();
    expect(compiled.querySelector('.eq-alert-error')?.textContent).toContain(
      'Seeded equipment cannot be deleted',
    );
  });

  it('should show 404 error message when equipment does not exist', () => {
    getEquipmentByIdMock.mockReturnValue(
      throwError(
        () =>
          new HttpErrorResponse({
            status: 404,
            error: { detail: 'Equipment not found with id: missing' },
          }),
      ),
    );

    const fixture = createComponent('missing');
    fixture.detectChanges();

    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.textContent).toContain('Unable to display equipment');
    expect(compiled.textContent).toContain(
      'Equipment not found with id: missing',
    );
  });
});
