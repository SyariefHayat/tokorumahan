package com.tokorumahan.api.products.domain;

import com.tokorumahan.api.products.ProductUnitDefinition;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Port persistensi katalog produk, satuan konversi, dan riwayat harga append-only. */
public interface ProductRepository {

    PageResult<Product> search(ProductSearchFilter filter);

    Optional<Product> findById(long productId);

    boolean existsDuplicateName(UUID businessUnitId, String name, Long excludeProductId);

    boolean existsDuplicateCode(UUID businessUnitId, String code, Long excludeProductId);

    boolean existsDuplicateBarcode(UUID businessUnitId, String barcode, Long excludeProductId);

    Product createProduct(Product product, long actorUserId, Instant now);

    Product updateProduct(Product product, long actorUserId, Instant now);

    List<ProductUnitDefinition> replaceUnits(long productId, List<ProductUnitDefinition> units, Instant now);

    void appendPriceHistory(PriceHistoryEntry entry);

    PageResult<PriceHistoryEntry> findPriceHistory(long productId, int page, int perPage);
}
