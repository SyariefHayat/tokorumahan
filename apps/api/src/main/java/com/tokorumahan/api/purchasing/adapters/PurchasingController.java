package com.tokorumahan.api.purchasing.adapters;

import com.tokorumahan.api.auth.AuthenticatedSession;
import com.tokorumahan.api.purchasing.application.PurchasingService;
import com.tokorumahan.api.purchasing.domain.CreatePurchaseResult;
import com.tokorumahan.api.purchasing.domain.PurchasePage;
import com.tokorumahan.api.purchasing.domain.StockPurchase;
import com.tokorumahan.api.purchasing.domain.StockPurchaseItem;
import com.tokorumahan.contract.api.PembelianApi;
import com.tokorumahan.contract.model.CreateStockPurchase200Response;
import com.tokorumahan.contract.model.CreateStockPurchaseRequest;
import com.tokorumahan.contract.model.CreateStockPurchaseRequestItemsInner;
import com.tokorumahan.contract.model.ListProductPurchaseHistory200Response;
import com.tokorumahan.contract.model.ListProductPurchaseHistory200ResponseDataInner;
import com.tokorumahan.contract.model.ListStockPurchases200Response;
import com.tokorumahan.contract.model.ListStockPurchases200ResponseDataInner;
import com.tokorumahan.contract.model.UsersGet200ResponseMeta;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.openapitools.jackson.nullable.JsonNullable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class PurchasingController implements PembelianApi {

    private final PurchasingService purchasingService;

    public PurchasingController(PurchasingService purchasingService) {
        this.purchasingService = purchasingService;
    }

    @Override
    public ResponseEntity<CreateStockPurchase200Response> createStockPurchase(
            CreateStockPurchaseRequest request) {
        List<PurchasingService.PurchaseItemInput> items = request.getItems() == null
                ? List.of()
                : request.getItems().stream()
                        .map(PurchasingController::toItemInput)
                        .toList();

        CreatePurchaseResult result = purchasingService.createStockPurchase(
                currentSession(),
                request.getBusinessUnitId(),
                unwrap(request.getClientUuid()),
                request.getPurchaseDate(),
                request.getPaidFromCash(),
                unwrap(request.getNote()),
                items);

        HttpStatus status = result.idempotentReplay() ? HttpStatus.OK : HttpStatus.CREATED;
        return ResponseEntity.status(status)
                .body(new CreateStockPurchase200Response(toPurchaseDto(result.purchase())));
    }

    @Override
    public ResponseEntity<ListStockPurchases200Response> listStockPurchases(
            UUID businessUnitId,
            LocalDate from,
            LocalDate to,
            Integer page,
            Integer perPage) {
        int safePage = page == null ? 1 : page;
        int safePerPage = perPage == null ? 25 : perPage;
        PurchasePage<StockPurchase> result = purchasingService.listStockPurchases(
                currentSession(), businessUnitId, from, to, safePage, safePerPage);

        List<ListStockPurchases200ResponseDataInner> dtos = result.items().stream()
                .map(PurchasingController::toPurchaseDto)
                .toList();
        UsersGet200ResponseMeta meta = new UsersGet200ResponseMeta(
                result.page(), result.perPage(), Math.toIntExact(result.total()));
        return ResponseEntity.ok(new ListStockPurchases200Response(dtos, meta));
    }

    @Override
    public ResponseEntity<CreateStockPurchase200Response> getStockPurchaseById(Long id) {
        StockPurchase purchase = purchasingService.getStockPurchaseById(currentSession(), id);
        return ResponseEntity.ok(new CreateStockPurchase200Response(toPurchaseDto(purchase)));
    }

    @Override
    public ResponseEntity<ListProductPurchaseHistory200Response> listProductPurchaseHistory(
            Long id,
            Integer page,
            Integer perPage) {
        int safePage = page == null ? 1 : page;
        int safePerPage = perPage == null ? 25 : perPage;
        PurchasePage<StockPurchaseItem> result = purchasingService.listProductPurchaseHistory(
                currentSession(), id, safePage, safePerPage);

        List<ListProductPurchaseHistory200ResponseDataInner> dtos = result.items().stream()
                .map(PurchasingController::toItemDto)
                .toList();
        UsersGet200ResponseMeta meta = new UsersGet200ResponseMeta(
                result.page(), result.perPage(), Math.toIntExact(result.total()));
        return ResponseEntity.ok(new ListProductPurchaseHistory200Response(dtos, meta));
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

    private static PurchasingService.PurchaseItemInput toItemInput(CreateStockPurchaseRequestItemsInner raw) {
        return new PurchasingService.PurchaseItemInput(
                raw.getProductId(),
                unwrap(raw.getUnitName()),
                raw.getQuantityPurchased(),
                raw.getLineCost(),
                raw.getSellingPrice());
    }

    private static ListStockPurchases200ResponseDataInner toPurchaseDto(StockPurchase p) {
        ListStockPurchases200ResponseDataInner dto = new ListStockPurchases200ResponseDataInner()
                .id(p.id())
                .businessUnitId(p.businessUnitId())
                .purchaseDate(p.purchaseDate())
                .totalCost(p.totalCost())
                .paidFromCash(p.paidFromCash())
                .paymentStatus(ListStockPurchases200ResponseDataInner.PaymentStatusEnum.fromValue(p.paymentStatus()))
                .items(p.items().stream().map(PurchasingController::toItemDto).toList())
                .createdBy(p.createdBy());
        dto.setClientUuid(JsonNullable.of(p.clientUuid()));
        dto.setNote(JsonNullable.of(p.note()));
        return dto;
    }

    private static ListProductPurchaseHistory200ResponseDataInner toItemDto(StockPurchaseItem i) {
        ListProductPurchaseHistory200ResponseDataInner dto = new ListProductPurchaseHistory200ResponseDataInner()
                .productId(i.productId())
                .productName(i.productName())
                .quantityPurchased(i.quantityPurchased())
                .unitName(i.unitName())
                .factorToBase(i.factorToBase())
                .quantityBase(i.quantityBase())
                .lineCost(i.lineCost())
                .unitCost(i.unitCost())
                .sellingPrice(i.sellingPrice())
                .purchaseDate(i.purchaseDate());
        dto.setBatchId(JsonNullable.of(i.batchId()));
        return dto;
    }
}
