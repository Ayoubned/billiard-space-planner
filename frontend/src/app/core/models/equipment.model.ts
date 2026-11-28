export type EquipmentSortField = 'NAME' | 'BRAND' | 'CREATED_AT' | 'UPDATED_AT';

export type EquipmentSortDirection = 'ASC' | 'DESC';

export interface EquipmentCategory {
  code: string;
  name: string;
  sortOrder: number;
}

export interface EquipmentCategorySummary {
  code: string;
  name: string;
}

export interface EquipmentOuterDimensions {
  lengthMm: number;
  widthMm: number;
  heightMm: number | null;
}

export interface EquipmentPlayingSurface {
  lengthMm: number;
  widthMm: number;
}

export interface EquipmentClearances {
  frontMm: number;
  backMm: number;
  leftMm: number;
  rightMm: number;
}

export interface EquipmentProduct {
  id: string;
  category: EquipmentCategorySummary;
  brand: string;
  name: string;
  isCustom: boolean;
  outer: EquipmentOuterDimensions;
  playingSurface: EquipmentPlayingSurface | null;
  clearances: EquipmentClearances;
  version: number;
}

export interface EquipmentListParams {
  categoryCode?: string;
  search?: string;
  isCustom?: boolean;
  maxLengthMm?: number;
  maxWidthMm?: number;
  page?: number;
  size?: number;
  sortBy?: EquipmentSortField;
  direction?: EquipmentSortDirection;
}

export interface EquipmentPage {
  items: EquipmentProduct[];
  totalElements: number;
  totalPages: number;
  page: number;
  size: number;
}

export interface EquipmentOuterDimensionsInput {
  lengthMm: number;
  widthMm: number;
  heightMm?: number | null;
}

export interface CreateEquipmentRequest {
  categoryCode: string;
  brand: string;
  name: string;
  outer: EquipmentOuterDimensionsInput;
  playingSurface?: EquipmentPlayingSurface;
  clearances: EquipmentClearances;
}

export interface UpdateEquipmentRequest extends CreateEquipmentRequest {
  version: number;
}
