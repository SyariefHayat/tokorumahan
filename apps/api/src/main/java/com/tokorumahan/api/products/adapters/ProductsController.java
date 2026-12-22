package com.tokorumahan.api.products.adapters;

import com.tokorumahan.api.auth.AuthenticatedSession;
import com.tokorumahan.api.products.ProductUnitDefinition;
import com.tokorumahan.api.products.application.ProductService;
import com.tokorumahan.api.products.domain.InvalidProductInputException;
import com.tokorumahan.api.products.domain.PageResult;
import com.tokorumahan.api.products.domain.PriceHistoryEntry;
import com.tokorumahan.api.products.domain.Product;
import com.tokorumahan.contract.api.ProdukApi;
import com.tokorumahan.contract.model.CreateProduct201Response;
import com.tokorumahan.contract.model.CreateProductRequest;
import com.tokorumahan.contract.model.GetProductById200Response;
import com.tokorumahan.contract.model.ListProductPriceHistory200Response;
import com.tokorumahan.contract.model.ListProductPriceHistory200ResponseDataInner;
import com.tokorumahan.contract.model.ListProducts200Response;
import com.tokorumahan.contract.model.ListProducts200ResponseDataInner;
import com.tokorumahan.contract.model.ListProducts200ResponseDataInnerOneOf;
import com.tokorumahan.contract.model.ListProducts200ResponseDataInnerOneOf1;
import com.tokorumahan.contract.model.ListProducts200ResponseDataInnerOneOfUnitsInner;
import com.tokorumahan.contract.model.ProductsIdBatchesGet200Response;
import com.tokorumahan.contract.model.ProductsIdPurchaseHistoryGet200Response;
import com.tokorumahan.contract.model.ReplaceProductUnits200Response;
import com.tokorumahan.contract.model.UpdateProductRequest;
import com.tokorumahan.contract.model.UsersGet200ResponseMeta;
import java.math.BigDecimal;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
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
public class ProductsController implements ProdukApi {

    private final ProductService productService;

    public ProductsController(ProductService productService) {
        this.productService = productService;
    }

    @Override
    public ResponseEntity<ListProducts200Response> listProducts(
            UUID businessUnitId,
            String q,
            Long categoryId,
            String barcode,
            Boolean isActive,
            String stockStatus,
            Integer page,
            Integer perPage) {
        AuthenticatedSession actor = currentSession();
        int safePage = page == null ? 1 : page;
        int safePerPage = perPage == null ? 25 : perPage;

        if (stockStatus != null && !stockStatus.isBlank()) {
            if (!"aman".equals(stockStatus) && !"rendah".equals(stockStatus) && !"habis".equals(stockStatus)) {
                throw new InvalidProductInputException(
                        "Filter status stok tidak valid.",
                        Map.of("stock_status", "Status stok harus salah satu dari: aman, rendah, habis."));
            }
            // Sebelum modul INV (#7) aktif, seluruh produk memiliki stock_qty = 0 (status 'habis').
            if (!"habis".equals(stockStatus)) {
                UsersGet200ResponseMeta emptyMeta = new UsersGet200ResponseMeta(safePage, safePerPage, 0);
                return ResponseEntity.ok(new ListProducts200Response().data(List.of()).meta(emptyMeta));
            }
        }

        PageResult<Product> result = productService.searchProducts(
                actor,
                businessUnitId,
                q,
                categoryId,
                barcode,
                isActive,
                safePage,
                safePerPage);

        boolean isOwner = actor != null && actor.isOwner();
        List<ListProducts200ResponseDataInner> items = result.items().stream()
                .map(product -> (ListProducts200ResponseDataInner) (isOwner
                        ? toOwnerDto(product)
                        : toCashierDto(product)))
                .toList();

        UsersGet200ResponseMeta meta = new UsersGet200ResponseMeta(
                result.page(),
                result.perPage(),
                Math.toIntExact(result.total()));
        return ResponseEntity.ok(new ListProducts200Response().data(items).meta(meta));
    }

    @Override
    public ResponseEntity<CreateProduct201Response> createProduct(CreateProductRequest request) {
        List<ProductUnitDefinition> units = toUnitDefinitions(request.getUnits());
        Product created = productService.createProduct(
                currentSession(),
                request.getBusinessUnitId(),
                request.getCategoryId(),
                request.getCode(),
                request.getBarcode(),
                request.getName(),
                request.getBaseUnit(),
                request.getMinStock(),
                request.getCostPrice(),
                request.getSellingPrice(),
                units);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new CreateProduct201Response(toOwnerDto(created)));
    }

    @Override
    public ResponseEntity<GetProductById200Response> getProductById(Long id) {
        AuthenticatedSession actor = currentSession();
        Product product = productService.getProduct(id);
        boolean isOwner = actor != null && actor.isOwner();
        ListProducts200ResponseDataInner dto = isOwner ? toOwnerDto(product) : toCashierDto(product);
        return ResponseEntity.ok(new GetProductById200Response(dto));
    }

    @Override
    public ResponseEntity<CreateProduct201Response> updateProduct(Long id, UpdateProductRequest request) {
        JsonNullable<Long> categoryIdField = request.getCategoryId();
        boolean categoryIdProvided = categoryIdField != null && categoryIdField.isPresent();
        Long newCategoryId = categoryIdProvided ? categoryIdField.get() : null;

        JsonNullable<String> codeField = request.getCode();
        boolean codeProvided = codeField != null && codeField.isPresent();
        String rawCode = codeProvided ? codeField.get() : null;

        JsonNullable<String> barcodeField = request.getBarcode();
        boolean barcodeProvided = barcodeField != null && barcodeField.isPresent();
        String rawBarcode = barcodeProvided ? barcodeField.get() : null;

        Product updated = productService.updateProduct(
                currentSession(),
                id,
                categoryIdProvided,
                newCategoryId,
                codeProvided,
                rawCode,
                barcodeProvided,
                rawBarcode,
                request.getName(),
                request.getMinStock(),
                request.getCurrentCostPrice(),
                request.getCurrentSellingPrice(),
                request.getIsActive());
        return ResponseEntity.ok(new CreateProduct201Response(toOwnerDto(updated)));
    }

    @Override
    public ResponseEntity<ReplaceProductUnits200Response> replaceProductUnits(
            Long id,
            List<ListProducts200ResponseDataInnerOneOfUnitsInner> body) {
        List<ProductUnitDefinition> saved = productService.replaceProductUnits(
                currentSession(),
                id,
                toUnitDefinitions(body));
        List<ListProducts200ResponseDataInnerOneOfUnitsInner> dtos = saved.stream()
                .map(ProductsController::toUnitDto)
                .toList();
        return ResponseEntity.ok(new ReplaceProductUnits200Response(dtos));
    }

    @Override
    public ResponseEntity<ListProductPriceHistory200Response> listProductPriceHistory(
            Long id,
            Integer page,
            Integer perPage) {
        int safePage = page == null ? 1 : page;
        int safePerPage = perPage == null ? 25 : perPage;
        PageResult<PriceHistoryEntry> result = productService.listPriceHistory(
                currentSession(),
                id,
                safePage,
                safePerPage);

        List<ListProductPriceHistory200ResponseDataInner> items = result.items().stream()
                .map(ProductsController::toPriceHistoryDto)
                .toList();
        UsersGet200ResponseMeta meta = new UsersGet200ResponseMeta(
                result.page(),
                result.perPage(),
                Math.toIntExact(result.total()));
        return ResponseEntity.ok(new ListProductPriceHistory200Response(items, meta));
    }

    @Override
    public ResponseEntity<ProductsIdBatchesGet200Response> productsIdBatchesGet(Long id, Boolean onlyRemaining) {
        throw new ResponseStatusException(
                HttpStatus.NOT_IMPLEMENTED,
                "Endpoint batch persediaan akan diimplementasikan pada modul Persediaan (INV).");
    }

    @Override
    public ResponseEntity<ProductsIdPurchaseHistoryGet200Response> productsIdPurchaseHistoryGet(
            Long id,
            Integer page,
            Integer perPage) {
        throw new ResponseStatusException(
                HttpStatus.NOT_IMPLEMENTED,
                "Endpoint riwayat kulakan akan diimplementasikan pada modul Pembelian (PUR).");
    }

    private static AuthenticatedSession currentSession() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof AuthenticatedSession session) {
            return session;
        }
        return null;
    }

    private static List<ProductUnitDefinition> toUnitDefinitions(
            List<ListProducts200ResponseDataInnerOneOfUnitsInner> raw) {
        if (raw == null || raw.isEmpty()) {
            return List.of();
        }
        return raw.stream()
                .map(u -> new ProductUnitDefinition(u.getUnitName(), u.getFactorToBase()))
                .toList();
    }

    private static ListProducts200ResponseDataInnerOneOfUnitsInner toUnitDto(ProductUnitDefinition unit) {
        return new ListProducts200ResponseDataInnerOneOfUnitsInner(unit.unitName(), unit.factorToBase());
    }

    private static ListProducts200ResponseDataInnerOneOf toOwnerDto(Product product) {
        ListProducts200ResponseDataInnerOneOf dto = new ListProducts200ResponseDataInnerOneOf()
                .id(product.id())
                .businessUnitId(product.businessUnitId())
                .name(product.name())
                .baseUnit(product.baseUnit())
                .minStock(product.minStock())
                .currentCostPrice(product.currentCostPrice())
                .currentSellingPrice(product.currentSellingPrice())
                .isActive(product.active())
                .units(product.units().stream().map(ProductsController::toUnitDto).toList())
                .stockQty(BigDecimal.ZERO)
                .stockStatus(ListProducts200ResponseDataInnerOneOf.StockStatusEnum.HABIS);
        dto.setCategoryId(JsonNullable.of(product.categoryId()));
        dto.setCode(JsonNullable.of(product.code()));
        dto.setBarcode(JsonNullable.of(product.barcode()));
        return dto;
    }

    private static ListProducts200ResponseDataInnerOneOf1 toCashierDto(Product product) {
        ListProducts200ResponseDataInnerOneOf1 dto = new ListProducts200ResponseDataInnerOneOf1()
                .id(product.id())
                .businessUnitId(product.businessUnitId())
                .name(product.name())
                .baseUnit(product.baseUnit())
                .salePrice(product.currentSellingPrice())
                .stockQty(BigDecimal.ZERO)
                .stockStatus(ListProducts200ResponseDataInnerOneOf1.StockStatusEnum.HABIS)
                .isActive(product.active());
        dto.setCategoryId(JsonNullable.of(product.categoryId()));
        dto.setCode(JsonNullable.of(product.code()));
        dto.setBarcode(JsonNullable.of(product.barcode()));
        return dto;
    }

    private static ListProductPriceHistory200ResponseDataInner toPriceHistoryDto(PriceHistoryEntry entry) {
        ListProductPriceHistory200ResponseDataInner dto = new ListProductPriceHistory200ResponseDataInner()
                .newCostPrice(entry.newCostPrice())
                .newSellingPrice(entry.newSellingPrice())
                .changedBy(entry.changedBy())
                .changedAt(entry.changedAt().atOffset(ZoneOffset.UTC));
        dto.setOldCostPrice(JsonNullable.of(entry.oldCostPrice()));
        dto.setOldSellingPrice(JsonNullable.of(entry.oldSellingPrice()));
        return dto;
    }
}
