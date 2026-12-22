package com.tokorumahan.api.inventory.adapters;

import com.tokorumahan.api.auth.AuthenticatedSession;
import com.tokorumahan.api.inventory.InventoryBatchSummary;
import com.tokorumahan.api.inventory.application.InventoryService;
import com.tokorumahan.api.inventory.domain.InventoryPage;
import com.tokorumahan.api.inventory.domain.ShoppingListItem;
import com.tokorumahan.api.inventory.domain.StockAdjustment;
import com.tokorumahan.api.inventory.domain.StockLevelView;
import com.tokorumahan.api.inventory.domain.StockMovement;
import com.tokorumahan.api.inventory.domain.StockReviewFlag;
import com.tokorumahan.contract.api.PersediaanApi;
import com.tokorumahan.contract.model.CreateShoppingListItem201Response;
import com.tokorumahan.contract.model.CreateShoppingListItemRequest;
import com.tokorumahan.contract.model.CreateStockAdjustment201Response;
import com.tokorumahan.contract.model.CreateStockAdjustmentRequest;
import com.tokorumahan.contract.model.ListInventoryStock200Response;
import com.tokorumahan.contract.model.ListInventoryStock200ResponseDataInner;
import com.tokorumahan.contract.model.ListProductBatches200Response;
import com.tokorumahan.contract.model.ListProductBatches200ResponseDataInner;
import com.tokorumahan.contract.model.ListShoppingList200Response;
import com.tokorumahan.contract.model.ListShoppingList200ResponseDataInner;
import com.tokorumahan.contract.model.ListStockAdjustments200Response;
import com.tokorumahan.contract.model.ListStockAdjustments200ResponseDataInner;
import com.tokorumahan.contract.model.ListStockMovements200Response;
import com.tokorumahan.contract.model.ListStockMovements200ResponseDataInner;
import com.tokorumahan.contract.model.ListStockReviewFlags200Response;
import com.tokorumahan.contract.model.ListStockReviewFlags200ResponseDataInner;
import com.tokorumahan.contract.model.ResolveStockReviewFlag200Response;
import com.tokorumahan.contract.model.ResolveStockReviewFlagRequest;
import com.tokorumahan.contract.model.StockPurchasesGet200Response;
import com.tokorumahan.contract.model.StockPurchasesPost201Response;
import com.tokorumahan.contract.model.StockPurchasesPostRequest;
import com.tokorumahan.contract.model.UpdateShoppingListItemRequest;
import com.tokorumahan.contract.model.UsersGet200ResponseMeta;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.openapitools.jackson.nullable.JsonNullable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1")
public class InventoryController implements PersediaanApi {

    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @Override
    public ResponseEntity<ListInventoryStock200Response> listInventoryStock(
            UUID businessUnitId,
            String stockStatus,
            Integer page,
            Integer perPage) {
        int safePage = page == null ? 1 : page;
        int safePerPage = perPage == null ? 25 : perPage;
        InventoryPage<StockLevelView> result = inventoryService.listStockLevels(
                businessUnitId, stockStatus, safePage, safePerPage);
        List<ListInventoryStock200ResponseDataInner> items = result.items().stream()
                .map(InventoryController::toStockLevelDto)
                .toList();
        UsersGet200ResponseMeta meta = new UsersGet200ResponseMeta(
                result.page(), result.perPage(), Math.toIntExact(result.total()));
        return ResponseEntity.ok(new ListInventoryStock200Response(items, meta));
    }

    @Override
    public ResponseEntity<ListInventoryStock200Response> listLowStock(UUID businessUnitId) {
        List<ListInventoryStock200ResponseDataInner> items = inventoryService
                .listLowStock(currentSession(), businessUnitId).stream()
                .map(InventoryController::toStockLevelDto)
                .toList();
        UsersGet200ResponseMeta meta = new UsersGet200ResponseMeta(1, Math.max(25, items.size()), items.size());
        return ResponseEntity.ok(new ListInventoryStock200Response(items, meta));
    }

    @Override
    public ResponseEntity<ListProductBatches200Response> listProductBatches(Long id, Boolean onlyRemaining) {
        boolean remainingOnly = Boolean.TRUE.equals(onlyRemaining);
        List<ListProductBatches200ResponseDataInner> items = inventoryService
                .listProductBatchesForOwner(currentSession(), id, remainingOnly).stream()
                .map(InventoryController::toBatchDto)
                .toList();
        UsersGet200ResponseMeta meta = new UsersGet200ResponseMeta(1, Math.max(25, items.size()), items.size());
        return ResponseEntity.ok(new ListProductBatches200Response(items, meta));
    }

    @Override
    public ResponseEntity<ListStockMovements200Response> listStockMovements(
            UUID businessUnitId,
            Long productId,
            String movementType,
            LocalDate from,
            LocalDate to,
            Integer page,
            Integer perPage) {
        int safePage = page == null ? 1 : page;
        int safePerPage = perPage == null ? 25 : perPage;
        InventoryPage<StockMovement> result = inventoryService.listMovements(
                currentSession(), businessUnitId, productId, movementType, from, to, safePage, safePerPage);
        List<ListStockMovements200ResponseDataInner> items = result.items().stream()
                .map(InventoryController::toMovementDto)
                .toList();
        UsersGet200ResponseMeta meta = new UsersGet200ResponseMeta(
                result.page(), result.perPage(), Math.toIntExact(result.total()));
        return ResponseEntity.ok(new ListStockMovements200Response(items, meta));
    }

    @Override
    public ResponseEntity<CreateStockAdjustment201Response> createStockAdjustment(
            CreateStockAdjustmentRequest request) {
        Long batchId = unwrap(request.getBatchId());
        BigDecimal unitCost = unwrap(request.getUnitCost());
        Long sellingPrice = unwrap(request.getSellingPrice());
        String type = request.getAdjustmentType() != null ? request.getAdjustmentType().getValue() : null;

        StockAdjustment created = inventoryService.createStockAdjustment(
                currentSession(),
                request.getBusinessUnitId(),
                request.getProductId(),
                batchId,
                type,
                request.getQuantityChange(),
                unitCost,
                sellingPrice,
                request.getReason());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new CreateStockAdjustment201Response(toAdjustmentDto(created)));
    }

    @Override
    public ResponseEntity<ListStockAdjustments200Response> listStockAdjustments(
            UUID businessUnitId,
            Long productId,
            LocalDate from,
            LocalDate to,
            Integer page,
            Integer perPage) {
        int safePage = page == null ? 1 : page;
        int safePerPage = perPage == null ? 25 : perPage;
        InventoryPage<StockAdjustment> result = inventoryService.listStockAdjustments(
                currentSession(), businessUnitId, productId, from, to, safePage, safePerPage);
        List<ListStockAdjustments200ResponseDataInner> items = result.items().stream()
                .map(InventoryController::toAdjustmentDto)
                .toList();
        UsersGet200ResponseMeta meta = new UsersGet200ResponseMeta(
                result.page(), result.perPage(), Math.toIntExact(result.total()));
        return ResponseEntity.ok(new ListStockAdjustments200Response(items, meta));
    }

    @Override
    public ResponseEntity<ListShoppingList200Response> listShoppingList(UUID businessUnitId, String status) {
        List<ListShoppingList200ResponseDataInner> items = inventoryService
                .listShoppingList(currentSession(), businessUnitId, status).stream()
                .map(InventoryController::toShoppingItemDto)
                .toList();
        UsersGet200ResponseMeta meta = new UsersGet200ResponseMeta(1, Math.max(25, items.size()), items.size());
        return ResponseEntity.ok(new ListShoppingList200Response(items, meta));
    }

    @Override
    public ResponseEntity<CreateShoppingListItem201Response> createShoppingListItem(
            CreateShoppingListItemRequest request) {
        ShoppingListItem created = inventoryService.createShoppingListItem(
                currentSession(),
                request.getBusinessUnitId(),
                request.getProductId(),
                request.getPlannedQty(),
                request.getUnitLabel(),
                request.getNote());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new CreateShoppingListItem201Response(toShoppingItemDto(created)));
    }

    @Override
    public ResponseEntity<CreateShoppingListItem201Response> updateShoppingListItem(
            Long id,
            UpdateShoppingListItemRequest request) {
        JsonNullable<String> unitField = request.getUnitLabel();
        boolean unitProvided = unitField != null && unitField.isPresent();
        String unitValue = unitProvided ? unitField.get() : null;

        JsonNullable<String> noteField = request.getNote();
        boolean noteProvided = noteField != null && noteField.isPresent();
        String noteValue = noteProvided ? noteField.get() : null;

        String status = request.getStatus() != null ? request.getStatus().getValue() : null;

        ShoppingListItem updated = inventoryService.updateShoppingListItem(
                currentSession(),
                id,
                request.getPlannedQty(),
                unitProvided,
                unitValue,
                noteProvided,
                noteValue,
                status);
        return ResponseEntity.ok(new CreateShoppingListItem201Response(toShoppingItemDto(updated)));
    }

    @Override
    public ResponseEntity<ListStockReviewFlags200Response> listStockReviewFlags(UUID businessUnitId, String status) {
        List<ListStockReviewFlags200ResponseDataInner> items = inventoryService
                .listReviewFlags(currentSession(), businessUnitId, status).stream()
                .map(InventoryController::toReviewFlagDto)
                .toList();
        UsersGet200ResponseMeta meta = new UsersGet200ResponseMeta(1, Math.max(25, items.size()), items.size());
        return ResponseEntity.ok(new ListStockReviewFlags200Response(items, meta));
    }

    @Override
    public ResponseEntity<ResolveStockReviewFlag200Response> resolveStockReviewFlag(
            Long id,
            ResolveStockReviewFlagRequest request) {
        StockReviewFlag resolved = inventoryService.resolveReviewFlag(
                currentSession(), id, request.getResolutionNote());
        return ResponseEntity.ok(new ResolveStockReviewFlag200Response(toReviewFlagDto(resolved)));
    }

    @Override
    public ResponseEntity<StockPurchasesGet200Response> stockPurchasesGet(
            UUID businessUnitId, LocalDate from, LocalDate to, Integer page, Integer perPage) {
        throw new ResponseStatusException(
                HttpStatus.NOT_IMPLEMENTED,
                "Endpoint riwayat kulakan akan diimplementasikan pada modul Pembelian (PUR).");
    }

    @Override
    public ResponseEntity<StockPurchasesPost201Response> stockPurchasesIdGet(Long id) {
        throw new ResponseStatusException(
                HttpStatus.NOT_IMPLEMENTED,
                "Endpoint detail kulakan akan diimplementasikan pada modul Pembelian (PUR).");
    }

    @Override
    public ResponseEntity<StockPurchasesPost201Response> stockPurchasesPost(StockPurchasesPostRequest request) {
        throw new ResponseStatusException(
                HttpStatus.NOT_IMPLEMENTED,
                "Endpoint catat kulakan akan diimplementasikan pada modul Pembelian (PUR).");
    }

    private static AuthenticatedSession currentSession() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof AuthenticatedSession session) {
            return session;
        }
        return null;
    }

    private static <T> T unwrap(JsonNullable<T> nullable) {
        return (nullable != null && nullable.isPresent()) ? nullable.get() : null;
    }

    private static ListInventoryStock200ResponseDataInner toStockLevelDto(StockLevelView item) {
        return new ListInventoryStock200ResponseDataInner()
                .productId(item.productId())
                .businessUnitId(item.businessUnitId())
                .name(item.name())
                .baseUnit(item.baseUnit())
                .minStock(item.minStock())
                .stockQty(item.stockQty())
                .stockStatus(ListInventoryStock200ResponseDataInner.StockStatusEnum.fromValue(
                        item.stockStatus().apiValue()));
    }

    private static ListProductBatches200ResponseDataInner toBatchDto(InventoryBatchSummary batch) {
        return new ListProductBatches200ResponseDataInner()
                .id(batch.id())
                .receivedAt(batch.receivedAt().atOffset(ZoneOffset.UTC))
                .initialQty(batch.initialQty())
                .remainingQty(batch.remainingQty())
                .unitCost(batch.unitCost())
                .sellingPrice(batch.sellingPrice())
                .sourceType(batch.sourceType())
                .isDeficit(batch.deficit());
    }

    private static ListStockMovements200ResponseDataInner toMovementDto(StockMovement m) {
        ListStockMovements200ResponseDataInner dto = new ListStockMovements200ResponseDataInner()
                .id(m.id())
                .productId(m.productId())
                .movementType(m.movementType())
                .quantityChange(m.quantityChange())
                .occurredAt(m.occurredAt().atOffset(ZoneOffset.UTC))
                .createdBy(m.createdBy());
        dto.setBatchId(JsonNullable.of(m.batchId()));
        dto.setNote(JsonNullable.of(m.note()));
        return dto;
    }

    private static ListStockAdjustments200ResponseDataInner toAdjustmentDto(StockAdjustment a) {
        ListStockAdjustments200ResponseDataInner dto = new ListStockAdjustments200ResponseDataInner(
                a.businessUnitId(),
                a.productId(),
                ListStockAdjustments200ResponseDataInner.AdjustmentTypeEnum.fromValue(a.adjustmentType()),
                a.quantityChange(),
                a.reason())
                .id(a.id())
                .adjustedBy(a.adjustedBy())
                .adjustedAt(a.adjustedAt().atOffset(ZoneOffset.UTC));
        dto.setBatchId(JsonNullable.of(a.batchId()));
        dto.setUnitCost(JsonNullable.of(a.unitCost()));
        return dto;
    }

    private static ListShoppingList200ResponseDataInner toShoppingItemDto(ShoppingListItem item) {
        ListShoppingList200ResponseDataInner dto = new ListShoppingList200ResponseDataInner()
                .id(item.id())
                .businessUnitId(item.businessUnitId())
                .productId(item.productId())
                .productName(item.productName())
                .plannedQty(item.plannedQty())
                .status(ListShoppingList200ResponseDataInner.StatusEnum.fromValue(item.status()));
        dto.setUnitLabel(JsonNullable.of(item.unitLabel()));
        dto.setNote(JsonNullable.of(item.note()));
        return dto;
    }

    private static ListStockReviewFlags200ResponseDataInner toReviewFlagDto(StockReviewFlag flag) {
        ListStockReviewFlags200ResponseDataInner dto = new ListStockReviewFlags200ResponseDataInner()
                .id(flag.id())
                .businessUnitId(flag.businessUnitId())
                .productId(flag.productId())
                .stockAfter(flag.stockAfter())
                .status(ListStockReviewFlags200ResponseDataInner.StatusEnum.fromValue(flag.status()))
                .detectedAt(flag.detectedAt().atOffset(ZoneOffset.UTC));
        dto.setSaleId(JsonNullable.of(flag.saleId()));
        dto.setResolutionNote(JsonNullable.of(flag.resolutionNote()));
        return dto;
    }
}
