import { HttpErrorResponse } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of, Subject, throwError } from 'rxjs';

import {
  EquipmentCategory,
  EquipmentPage,
  EquipmentProduct,
} from '../../../core/models/equipment.model';
import { EquipmentService } from '../services/equipment.service';
import { EquipmentListComponent } from './equipment-list.component';

describe('EquipmentListComponent', () => {
  let fixture: ReturnType<
    typeof TestBed.createComponent<EquipmentListComponent>
  >;
  let getCategoriesMock: ReturnType<typeof vi.fn>;
  let getEquipmentMock: ReturnType<typeof vi.fn>;

  const mockCategories: EquipmentCategory[] = [
    { code: 'AMERICAN_POOL', name: 'American Pool', sortOrder: 1 },
    { code: 'ENGLISH_POOL', name: 'English Pool', sortOrder: 3 },
    { code: 'BABYFOOT', name: 'Babyfoot', sortOrder: 5 },
  ];

  const seededProduct: EquipmentProduct = {
    id: '22222222-0000-0000-0000-000000000001',
    category: { code: 'AMERICAN_POOL', name: 'American Pool' },
    brand: 'Generic',
    name: 'Pool table 7 ft (231 x 132)',
    isCustom: false,
    outer: { lengthMm: 2310, widthMm: 1320, heightMm: null },
    playingSurface: { lengthMm: 1980, widthMm: 990 },
    clearances: { frontMm: 1500, backMm: 1500, leftMm: 1500, rightMm: 1500 },
    version: 0,
  };

  const customProduct: EquipmentProduct = {
    id: '33333333-0000-0000-0000-000000000001',
    category: { code: 'ENGLISH_POOL', name: 'English Pool' },
    brand: 'Rasson',
    name: 'Custom Apollo',
    isCustom: true,
    outer: { lengthMm: 2120, widthMm: 1205, heightMm: 830 },
    playingSurface: { lengthMm: 1830, widthMm: 915 },
    clearances: { frontMm: 1450, backMm: 1450, leftMm: 1450, rightMm: 1450 },
    version: 0,
  };

  const defaultPage: EquipmentPage = {
    items: [seededProduct, customProduct],
    totalElements: 2,
    totalPages: 1,
    page: 0,
    size: 12,
  };

  beforeEach(async () => {
    getCategoriesMock = vi.fn().mockReturnValue(of(mockCategories));
    getEquipmentMock = vi.fn().mockReturnValue(of(defaultPage));

    await TestBed.configureTestingModule({
      imports: [EquipmentListComponent],
      providers: [
        provideRouter([]),
        {
          provide: EquipmentService,
          useValue: {
            getCategories: getCategoriesMock,
            getEquipment: getEquipmentMock,
          },
        },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(EquipmentListComponent);
  });

  afterEach(() => {
    vi.useRealTimers();
  });

  it('should display loading state while waiting for equipment', () => {
    const pending$ = new Subject<EquipmentPage>();
    getEquipmentMock.mockReturnValue(pending$);

    fixture.detectChanges();

    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.querySelector('.eq-loader')).not.toBeNull();
    expect(compiled.textContent).toContain('Loading equipment...');
    expect(compiled.querySelector('.empty-state')).toBeNull();
    expect(
      compiled.querySelector('.eq-panel a[href="/equipment/new"]'),
    ).toBeNull();
  });

  it('should load categories and equipment rows, rendering dash for null height and Custom badge', () => {
    fixture.detectChanges();

    const compiled = fixture.nativeElement as HTMLElement;

    expect(getCategoriesMock).toHaveBeenCalledOnce();
    expect(getEquipmentMock).toHaveBeenCalledWith(
      expect.objectContaining({
        page: 0,
        size: 12,
        sortBy: 'NAME',
        direction: 'ASC',
      }),
    );

    const options = Array.from(
      compiled.querySelectorAll('select[aria-label="Filter by category"] option'),
    );
    expect(options.map((o) => o.textContent?.trim())).toEqual([
      'All categories',
      'American Pool',
      'English Pool',
      'Babyfoot',
    ]);

    expect(compiled.textContent).toContain('Pool table 7 ft (231 x 132)');
    expect(compiled.textContent).toContain('2310 mm × 1320 mm × —');
    expect(compiled.textContent).toContain('2120 mm × 1205 mm × 830 mm');

    const customBadges = compiled.querySelectorAll('.eq-badge-custom');
    expect(customBadges.length).toBe(1);
    expect(customBadges[0].textContent?.trim()).toBe('Custom');

    // Part 5 adds the "New equipment" link to /equipment/new
    const newButton = compiled.querySelector(
      'header.eq-page-header a',
    ) as HTMLAnchorElement;
    expect(newButton).not.toBeNull();
    expect(newButton.textContent?.trim()).toContain('New equipment');
    expect(newButton.getAttribute('href')).toBe('/equipment/new');
  });

  it('should display empty state with "+" tile linking to /equipment/new and no labelled button', () => {
    getEquipmentMock.mockReturnValue(
      of({
        items: [],
        totalElements: 0,
        totalPages: 0,
        page: 0,
        size: 12,
      }),
    );

    fixture.detectChanges();

    const compiled = fixture.nativeElement as HTMLElement;
    const emptyState = compiled.querySelector('.list-state-message.empty-state');
    expect(emptyState).not.toBeNull();
    expect(emptyState?.textContent).toContain('No equipment found');
    expect(emptyState?.textContent).toContain(
      'Create your first custom equipment item to start planning a billiard room.',
    );

    const emptyIcon = emptyState?.querySelector('.empty-icon') as HTMLAnchorElement;
    expect(emptyIcon).not.toBeNull();
    expect(emptyIcon.textContent?.trim()).toBe('+');
    expect(emptyIcon.getAttribute('href')).toBe('/equipment/new');
    expect(emptyIcon.getAttribute('aria-label')).toBe('New equipment');
    expect(emptyState?.textContent).not.toContain('New equipment');

    // Filtered empty state shows the filtered hint and preserves the "+" tile
    const customBtn = compiled.querySelectorAll('.eq-source-btn')[1] as HTMLButtonElement;
    customBtn.click();
    fixture.detectChanges();
    expect(compiled.querySelector('.empty-state')?.textContent).toContain(
      'Try changing your search or filters.',
    );
    expect(
      compiled.querySelector('.empty-state .empty-icon')?.getAttribute('href'),
    ).toBe('/equipment/new');
  });

  it('should display error state when server is unreachable without empty-state tile', () => {
    getEquipmentMock.mockReturnValue(
      throwError(() => new HttpErrorResponse({ status: 0 })),
    );

    fixture.detectChanges();

    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.textContent).toContain('Something went wrong');
    expect(compiled.textContent).toContain('Unable to reach the server.');
    expect(compiled.querySelector('.empty-state')).toBeNull();
    expect(compiled.querySelector('.empty-icon')).toBeNull();
  });

  it('should debounce search input and reset page to 0', () => {
    vi.useFakeTimers();

    getEquipmentMock.mockReturnValue(
      of({
        ...defaultPage,
        totalPages: 2,
      }),
    );

    fixture.detectChanges();
    fixture.componentInstance.nextPage();
    expect(fixture.componentInstance.page()).toBe(1);

    const compiled = fixture.nativeElement as HTMLElement;
    const searchInput = compiled.querySelector(
      'input[aria-label="Search equipment"]',
    ) as HTMLInputElement;

    searchInput.value = 'Apollo';
    searchInput.dispatchEvent(new Event('input'));

    vi.advanceTimersByTime(300);

    expect(fixture.componentInstance.page()).toBe(0);
    expect(getEquipmentMock).toHaveBeenLastCalledWith(
      expect.objectContaining({
        search: 'Apollo',
        page: 0,
      }),
    );
  });

  it('should reset page to 0 when category or source filter changes', () => {
    getEquipmentMock.mockReturnValue(
      of({
        ...defaultPage,
        totalPages: 2,
      }),
    );
    fixture.detectChanges();

    fixture.componentInstance.nextPage();
    expect(fixture.componentInstance.page()).toBe(1);

    const compiled = fixture.nativeElement as HTMLElement;
    const categorySelect = compiled.querySelector(
      'select[aria-label="Filter by category"]',
    ) as HTMLSelectElement;

    categorySelect.value = 'ENGLISH_POOL';
    categorySelect.dispatchEvent(new Event('change'));

    expect(fixture.componentInstance.page()).toBe(0);
    expect(getEquipmentMock).toHaveBeenLastCalledWith(
      expect.objectContaining({
        categoryCode: 'ENGLISH_POOL',
        page: 0,
      }),
    );

    fixture.componentInstance.nextPage();
    expect(fixture.componentInstance.page()).toBe(1);

    const sourceButtons = compiled.querySelectorAll('.eq-source-btn');
    (sourceButtons[1] as HTMLButtonElement).click(); // Custom
    expect(fixture.componentInstance.page()).toBe(0);
    expect(getEquipmentMock).toHaveBeenLastCalledWith(
      expect.objectContaining({
        isCustom: true,
        page: 0,
      }),
    );

    (sourceButtons[2] as HTMLButtonElement).click(); // Seeded
    expect(getEquipmentMock).toHaveBeenLastCalledWith(
      expect.objectContaining({
        isCustom: false,
        page: 0,
      }),
    );

    (sourceButtons[0] as HTMLButtonElement).click(); // All
    expect(getEquipmentMock).toHaveBeenLastCalledWith(
      expect.objectContaining({
        isCustom: undefined,
        page: 0,
      }),
    );
  });

  it('should discard stale responses using switchMap when a newer request resolves first', () => {
    const firstResponse$ = new Subject<EquipmentPage>();
    const secondResponse$ = new Subject<EquipmentPage>();

    getEquipmentMock
      .mockReturnValueOnce(firstResponse$)
      .mockReturnValueOnce(secondResponse$);

    fixture.detectChanges();

    // Trigger second filter while first request is still pending
    const compiled = fixture.nativeElement as HTMLElement;
    const sourceButtons = compiled.querySelectorAll('.eq-source-btn');
    (sourceButtons[1] as HTMLButtonElement).click();

    // Newer request resolves first
    secondResponse$.next({
      items: [customProduct],
      totalElements: 1,
      totalPages: 1,
      page: 0,
      size: 12,
    });
    secondResponse$.complete();

    // Stale request emits afterwards -> should be ignored due to switchMap
    firstResponse$.next({
      items: [seededProduct],
      totalElements: 1,
      totalPages: 1,
      page: 0,
      size: 12,
    });
    firstResponse$.complete();

    expect(fixture.componentInstance.equipment()).toEqual([customProduct]);
  });
});
