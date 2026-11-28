package fr.billiardplanner.catalogue.application;

import fr.billiardplanner.catalogue.application.dto.CreateEquipmentCommand;
import fr.billiardplanner.catalogue.application.dto.EquipmentCategoryResponse;
import fr.billiardplanner.catalogue.application.dto.EquipmentCategorySummary;
import fr.billiardplanner.catalogue.application.dto.EquipmentClearances;
import fr.billiardplanner.catalogue.application.dto.EquipmentOuterDimensions;
import fr.billiardplanner.catalogue.application.dto.EquipmentPageResult;
import fr.billiardplanner.catalogue.application.dto.EquipmentPlayingSurface;
import fr.billiardplanner.catalogue.application.dto.EquipmentProductResponse;
import fr.billiardplanner.catalogue.application.dto.ListEquipmentQuery;
import fr.billiardplanner.catalogue.application.dto.UpdateEquipmentCommand;
import fr.billiardplanner.catalogue.domain.EquipmentCategory;
import fr.billiardplanner.catalogue.domain.EquipmentCategoryRepository;
import fr.billiardplanner.catalogue.domain.EquipmentProduct;
import fr.billiardplanner.catalogue.domain.EquipmentProductPage;
import fr.billiardplanner.catalogue.domain.EquipmentProductRepository;
import fr.billiardplanner.catalogue.domain.EquipmentSearchCriteria;
import fr.billiardplanner.catalogue.domain.EquipmentSortField;
import fr.billiardplanner.catalogue.domain.EquipmentSpecification;
import fr.billiardplanner.catalogue.domain.PlacementProfile;
import fr.billiardplanner.catalogue.domain.SeededEquipmentModificationException;
import fr.billiardplanner.catalogue.domain.SortDirection;
import fr.billiardplanner.catalogue.domain.StaleEquipmentVersionException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Transactional
public class EquipmentApplicationService {

    private final EquipmentProductRepository productRepository;
    private final EquipmentCategoryRepository categoryRepository;
    private final Clock clock;

    public EquipmentApplicationService(
            EquipmentProductRepository productRepository,
            EquipmentCategoryRepository categoryRepository,
            Clock clock
    ) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<EquipmentCategoryResponse> getCategories() {
        return categoryRepository.findAll().stream()
                .map(cat -> new EquipmentCategoryResponse(cat.getCode(), cat.getName(), cat.getSortOrder()))
                .toList();
    }

    @Transactional(readOnly = true)
    public EquipmentPageResult list(ListEquipmentQuery query) {
        if (query == null) {
            throw new IllegalArgumentException("Equipment listing query is required");
        }

        // Load all categories once per request into map (no N+1, no per-product category lookup)
        List<EquipmentCategory> allCategories = categoryRepository.findAll();
        Map<String, EquipmentCategory> categoriesByCode = allCategories.stream()
                .collect(Collectors.toMap(
                        c -> c.getCode().toUpperCase(),
                        Function.identity()
                ));
        Map<UUID, EquipmentCategory> categoriesById = allCategories.stream()
                .collect(Collectors.toMap(
                        EquipmentCategory::getId,
                        Function.identity()
                ));

        UUID resolvedCategoryId = null;
        if (query.categoryCode() != null && !query.categoryCode().isBlank()) {
            EquipmentCategory category = categoriesByCode.get(query.categoryCode().trim().toUpperCase());
            if (category == null) {
                // Unknown category code -> return empty page immediately
                int page = query.page() == null ? 0 : query.page();
                int size = query.size() == null ? 20 : query.size();
                return new EquipmentPageResult(List.of(), 0L, 0, page, size);
            }
            resolvedCategoryId = category.getId();
        }

        EquipmentSearchCriteria criteria = new EquipmentSearchCriteria(
                resolvedCategoryId,
                query.search(),
                query.isCustom(),
                query.maxLengthMm(),
                query.maxWidthMm(),
                query.page() == null ? 0 : query.page(),
                query.size() == null ? 20 : query.size(),
                query.sortBy() == null ? EquipmentSortField.NAME : query.sortBy(),
                query.direction() == null ? SortDirection.ASC : query.direction()
        );

        EquipmentProductPage pageResult = productRepository.search(criteria);

        List<EquipmentProductResponse> responses = pageResult.products().stream()
                .map(product -> toResponse(product, categoriesById.get(product.getCategoryId())))
                .toList();

        return new EquipmentPageResult(
                responses,
                pageResult.totalElements(),
                pageResult.totalPages(),
                pageResult.page(),
                pageResult.size()
        );
    }

    @Transactional(readOnly = true)
    public EquipmentProductResponse getById(UUID id) {
        if (id == null) {
            throw new IllegalArgumentException("Equipment ID is required");
        }

        EquipmentProduct product = productRepository.findById(id)
                .orElseThrow(() -> new EquipmentNotFoundException(id));

        EquipmentCategory category = categoryRepository.findById(product.getCategoryId())
                .orElse(null);

        return toResponse(product, category);
    }

    public EquipmentProductResponse create(CreateEquipmentCommand command) {
        if (command == null) {
            throw new IllegalArgumentException("Equipment creation command is required");
        }
        EquipmentCategory category = resolveCategory(command.categoryCode());

        EquipmentSpecification spec = new EquipmentSpecification(
                command.outerLengthMm(),
                command.outerWidthMm(),
                command.outerHeightMm(),
                command.playingLengthMm(),
                command.playingWidthMm()
        );
        PlacementProfile profile = new PlacementProfile(
                command.clearanceFrontMm(),
                command.clearanceBackMm(),
                command.clearanceLeftMm(),
                command.clearanceRightMm()
        );

        EquipmentProduct product = EquipmentProduct.createCustom(
                category.getId(),
                command.brand(),
                command.name(),
                spec,
                profile,
                clock.instant()
        );

        EquipmentProduct saved = productRepository.save(product);
        return toResponse(saved, category);
    }

    public EquipmentProductResponse update(UUID id, UpdateEquipmentCommand command) {
        if (id == null) {
            throw new IllegalArgumentException("Equipment ID is required");
        }
        if (command == null) {
            throw new IllegalArgumentException("Equipment update command is required");
        }

        EquipmentProduct existing = productRepository.findById(id)
                .orElseThrow(() -> new EquipmentNotFoundException(id));

        if (!existing.isCustom()) {
            throw new SeededEquipmentModificationException("Seeded equipment cannot be modified");
        }

        EquipmentCategory category;
        EquipmentSpecification spec;
        PlacementProfile profile;
        try {
            category = resolveCategory(command.categoryCode());
            spec = new EquipmentSpecification(
                    command.outerLengthMm(),
                    command.outerWidthMm(),
                    command.outerHeightMm(),
                    command.playingLengthMm(),
                    command.playingWidthMm()
            );
            profile = new PlacementProfile(
                    command.clearanceFrontMm(),
                    command.clearanceBackMm(),
                    command.clearanceLeftMm(),
                    command.clearanceRightMm()
            );
            EquipmentProduct.validateWriteBounds(spec, profile);
        } catch (IllegalArgumentException validationEx) {
            if (!Objects.equals(command.version(), existing.getVersion())) {
                throw new StaleEquipmentVersionException("The equipment was updated or deleted by another transaction");
            }
            throw validationEx;
        }

        Instant now = clock.instant();
        if (!now.isAfter(existing.getUpdatedAt())) {
            now = existing.getUpdatedAt().plusNanos(1000);
        }

        try {
            existing.update(
                    category.getId(),
                    command.brand(),
                    command.name(),
                    spec,
                    profile,
                    command.version(),
                    now
            );
        } catch (IllegalArgumentException validationEx) {
            if (!Objects.equals(command.version(), existing.getVersion())) {
                throw new StaleEquipmentVersionException("The equipment was updated or deleted by another transaction");
            }
            throw validationEx;
        }

        EquipmentProduct saved = productRepository.save(existing);
        return toResponse(saved, category);
    }

    public void delete(UUID id) {
        if (id == null) {
            throw new IllegalArgumentException("Equipment ID is required");
        }

        EquipmentProduct existing = productRepository.findById(id)
                .orElseThrow(() -> new EquipmentNotFoundException(id));

        if (!existing.isCustom()) {
            throw new SeededEquipmentModificationException("Seeded equipment cannot be deleted");
        }

        productRepository.deleteById(id);
    }

    private EquipmentCategory resolveCategory(String categoryCode) {
        if (categoryCode == null || categoryCode.isBlank()) {
            throw new IllegalArgumentException("Category code is required");
        }
        String normalizedCode = categoryCode.trim().toUpperCase();
        return categoryRepository.findByCode(normalizedCode)
                .orElseThrow(() -> new IllegalArgumentException("Unknown category code: " + categoryCode));
    }

    public static EquipmentProductResponse toResponse(EquipmentProduct product, EquipmentCategory category) {
        EquipmentCategorySummary categorySummary = category != null
                ? new EquipmentCategorySummary(category.getCode(), category.getName())
                : new EquipmentCategorySummary("UNKNOWN", "Unknown");

        EquipmentSpecification spec = product.getSpecification();
        EquipmentOuterDimensions outer = new EquipmentOuterDimensions(
                spec.lengthMm(),
                spec.widthMm(),
                spec.heightMm()
        );

        EquipmentPlayingSurface playingSurface = (spec.playingLengthMm() != null && spec.playingWidthMm() != null)
                ? new EquipmentPlayingSurface(spec.playingLengthMm(), spec.playingWidthMm())
                : null;

        PlacementProfile profile = product.getPlacementProfile();
        EquipmentClearances clearances = new EquipmentClearances(
                profile.clearanceFrontMm(),
                profile.clearanceBackMm(),
                profile.clearanceLeftMm(),
                profile.clearanceRightMm()
        );

        return new EquipmentProductResponse(
                product.getId(),
                categorySummary,
                product.getBrand(),
                product.getName(),
                product.isCustom(),
                outer,
                playingSurface,
                clearances,
                product.getVersion()
        );
    }
}
