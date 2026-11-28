import { provideHttpClient } from '@angular/common/http';
import {
  HttpTestingController,
  provideHttpClientTesting,
} from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';

import {
  CreateEquipmentRequest,
  EquipmentCategory,
  EquipmentPage,
  EquipmentProduct,
  UpdateEquipmentRequest,
} from '../../../core/models/equipment.model';
import { EquipmentService } from './equipment.service';

describe('EquipmentService', () => {
  let service: EquipmentService;
  let httpMock: HttpTestingController;

  const productId = '22222222-0000-0000-0000-000000000004';

  const mockProduct: EquipmentProduct = {
    id: productId,
    category: { code: 'ENGLISH_POOL', name: 'English Pool' },
    brand: 'Rasson',
    name: 'Apollo',
    isCustom: false,
    outer: { lengthMm: 2120, widthMm: 1205, heightMm: 830 },
    playingSurface: { lengthMm: 1830, widthMm: 915 },
    clearances: { frontMm: 1450, backMm: 1450, leftMm: 1450, rightMm: 1450 },
    version: 0,
  };

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        EquipmentService,
        provideHttpClient(),
        provideHttpClientTesting(),
      ],
    });

    service = TestBed.inject(EquipmentService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('should fetch equipment categories', () => {
    const categories: EquipmentCategory[] = [
      { code: 'AMERICAN_POOL', name: 'American Pool', sortOrder: 1 },
      { code: 'ENGLISH_POOL', name: 'English Pool', sortOrder: 3 },
    ];

    service.getCategories().subscribe((response) => {
      expect(response).toEqual(categories);
    });

    const req = httpMock.expectOne('/api/v1/equipment/categories');
    expect(req.request.method).toBe('GET');
    req.flush(categories);
  });

  it('should fetch equipment page with query parameters', () => {
    const mockPage: EquipmentPage = {
      items: [mockProduct],
      totalElements: 1,
      totalPages: 1,
      page: 0,
      size: 12,
    };

    service
      .getEquipment({
        categoryCode: 'ENGLISH_POOL',
        search: 'Apollo',
        isCustom: false,
        page: 0,
        size: 12,
        sortBy: 'NAME',
        direction: 'ASC',
      })
      .subscribe((response) => {
        expect(response).toEqual(mockPage);
      });

    const req = httpMock.expectOne((r) => r.url === '/api/v1/equipment');
    expect(req.request.method).toBe('GET');
    expect(req.request.params.get('categoryCode')).toBe('ENGLISH_POOL');
    expect(req.request.params.get('search')).toBe('Apollo');
    expect(req.request.params.get('isCustom')).toBe('false');
    expect(req.request.params.get('page')).toBe('0');
    expect(req.request.params.get('size')).toBe('12');
    expect(req.request.params.get('sortBy')).toBe('NAME');
    expect(req.request.params.get('direction')).toBe('ASC');
    req.flush(mockPage);
  });

  it('should omit empty, null, and undefined parameters', () => {
    service
      .getEquipment({
        categoryCode: '',
        search: undefined,
        isCustom: undefined,
        page: 1,
        size: 12,
      })
      .subscribe();

    const req = httpMock.expectOne((r) => r.url === '/api/v1/equipment');
    expect(req.request.params.has('categoryCode')).toBe(false);
    expect(req.request.params.has('search')).toBe(false);
    expect(req.request.params.has('isCustom')).toBe(false);
    expect(req.request.params.get('page')).toBe('1');
    expect(req.request.params.get('size')).toBe('12');
    req.flush({
      items: [],
      totalElements: 0,
      totalPages: 0,
      page: 1,
      size: 12,
    });
  });

  it('should fetch a single equipment item by id', () => {
    service.getEquipmentById(productId).subscribe((response) => {
      expect(response).toEqual(mockProduct);
    });

    const req = httpMock.expectOne(`/api/v1/equipment/${productId}`);
    expect(req.request.method).toBe('GET');
    req.flush(mockProduct);
  });

  it('should delete an equipment item by id', () => {
    service.deleteEquipment(productId).subscribe((response) => {
      expect(response).toBeNull();
    });

    const req = httpMock.expectOne(`/api/v1/equipment/${productId}`);
    expect(req.request.method).toBe('DELETE');
    req.flush(null);
  });

  it('should create custom equipment', () => {
    const payload: CreateEquipmentRequest = {
      categoryCode: 'ENGLISH_POOL',
      brand: 'CustomBrand',
      name: 'Custom Table',
      outer: { lengthMm: 2120, widthMm: 1205, heightMm: 830 },
      playingSurface: { lengthMm: 1830, widthMm: 915 },
      clearances: { frontMm: 1450, backMm: 1450, leftMm: 1450, rightMm: 1450 },
    };

    service.createEquipment(payload).subscribe((response) => {
      expect(response).toEqual(mockProduct);
    });

    const req = httpMock.expectOne('/api/v1/equipment');
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual(payload);
    req.flush(mockProduct);
  });

  it('should update custom equipment with version', () => {
    const payload: UpdateEquipmentRequest = {
      categoryCode: 'ENGLISH_POOL',
      brand: 'CustomBrand',
      name: 'Custom Table Updated',
      outer: { lengthMm: 2120, widthMm: 1205 },
      clearances: { frontMm: 1500, backMm: 1500, leftMm: 1500, rightMm: 1500 },
      version: 0,
    };

    service.updateEquipment(productId, payload).subscribe((response) => {
      expect(response).toEqual(mockProduct);
    });

    const req = httpMock.expectOne(`/api/v1/equipment/${productId}`);
    expect(req.request.method).toBe('PUT');
    expect(req.request.body).toEqual(payload);
    req.flush(mockProduct);
  });
});
