package fr.billiardplanner.catalogue.api;

import fr.billiardplanner.catalogue.api.dto.CreateEquipmentRequest;
import fr.billiardplanner.catalogue.api.dto.EquipmentListRequest;
import fr.billiardplanner.catalogue.api.dto.UpdateEquipmentRequest;
import fr.billiardplanner.catalogue.application.EquipmentApplicationService;
import fr.billiardplanner.catalogue.application.dto.CreateEquipmentCommand;
import fr.billiardplanner.catalogue.application.dto.EquipmentCategoryResponse;
import fr.billiardplanner.catalogue.application.dto.EquipmentPageResult;
import fr.billiardplanner.catalogue.application.dto.EquipmentProductResponse;
import fr.billiardplanner.catalogue.application.dto.ListEquipmentQuery;
import fr.billiardplanner.catalogue.application.dto.UpdateEquipmentCommand;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/equipment")
public class EquipmentController {

    private final EquipmentApplicationService equipmentService;

    public EquipmentController(EquipmentApplicationService equipmentService) {
        this.equipmentService = equipmentService;
    }

    @GetMapping("/categories")
    public ResponseEntity<List<EquipmentCategoryResponse>> getCategories() {
        return ResponseEntity.ok(equipmentService.getCategories());
    }

    @GetMapping
    public ResponseEntity<EquipmentPageResult> list(
            @Valid @ModelAttribute EquipmentListRequest request
    ) {
        ListEquipmentQuery query = new ListEquipmentQuery(
                request.categoryCode(),
                request.search(),
                request.isCustom(),
                request.maxLengthMm(),
                request.maxWidthMm(),
                request.page(),
                request.size(),
                request.sortBy(),
                request.direction()
        );

        return ResponseEntity.ok(equipmentService.list(query));
    }

    @GetMapping("/{id}")
    public ResponseEntity<EquipmentProductResponse> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(equipmentService.getById(id));
    }

    @PostMapping
    public ResponseEntity<EquipmentProductResponse> create(
            @Valid @RequestBody CreateEquipmentRequest request
    ) {
        CreateEquipmentCommand command = new CreateEquipmentCommand(
                request.categoryCode(),
                request.brand(),
                request.name(),
                request.outer().lengthMm(),
                request.outer().widthMm(),
                request.outer().heightMm(),
                request.playingSurface() != null ? request.playingSurface().lengthMm() : null,
                request.playingSurface() != null ? request.playingSurface().widthMm() : null,
                request.clearances().frontMm(),
                request.clearances().backMm(),
                request.clearances().leftMm(),
                request.clearances().rightMm()
        );

        EquipmentProductResponse created = equipmentService.create(command);

        return ResponseEntity
                .created(URI.create("/api/v1/equipment/" + created.id()))
                .body(created);
    }

    @PutMapping("/{id}")
    public ResponseEntity<EquipmentProductResponse> update(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateEquipmentRequest request
    ) {
        UpdateEquipmentCommand command = new UpdateEquipmentCommand(
                request.categoryCode(),
                request.brand(),
                request.name(),
                request.outer().lengthMm(),
                request.outer().widthMm(),
                request.outer().heightMm(),
                request.playingSurface() != null ? request.playingSurface().lengthMm() : null,
                request.playingSurface() != null ? request.playingSurface().widthMm() : null,
                request.clearances().frontMm(),
                request.clearances().backMm(),
                request.clearances().leftMm(),
                request.clearances().rightMm(),
                request.version()
        );

        return ResponseEntity.ok(equipmentService.update(id, command));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        equipmentService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
