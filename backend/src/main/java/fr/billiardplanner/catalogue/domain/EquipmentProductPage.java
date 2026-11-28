package fr.billiardplanner.catalogue.domain;

import java.util.List;

public record EquipmentProductPage(
        List<EquipmentProduct> products,
        long totalElements,
        int totalPages,
        int page,
        int size
) {
    public EquipmentProductPage {
        products = List.copyOf(products);
    }
}
