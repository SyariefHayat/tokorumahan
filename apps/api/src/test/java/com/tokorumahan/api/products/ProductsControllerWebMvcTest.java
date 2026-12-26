package com.tokorumahan.api.products;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.tokorumahan.api.auth.AuthenticatedSession;
import com.tokorumahan.api.auth.infrastructure.SecurityConfiguration;
import com.tokorumahan.api.products.adapters.ProductsController;
import com.tokorumahan.api.products.adapters.ProductsExceptionHandler;
import com.tokorumahan.api.products.application.ProductService;
import com.tokorumahan.api.products.domain.DuplicateProductException;
import com.tokorumahan.api.products.domain.PageResult;
import com.tokorumahan.api.products.domain.PriceHistoryEntry;
import com.tokorumahan.api.products.domain.Product;
import com.tokorumahan.api.products.infrastructure.JsonNullableJacksonConfig;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@WebMvcTest(controllers = ProductsController.class)
@Import({SecurityConfiguration.class, ProductsExceptionHandler.class, JsonNullableJacksonConfig.class})
class ProductsControllerWebMvcTest {

    private static final UUID SEMBAKO_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    ProductService productService;

    private static Authentication ownerAuth() {
        AuthenticatedSession session = new AuthenticatedSession(1L, 10L, "pemilik", "Ibu Sari", "owner", true, false);
        return new UsernamePasswordAuthenticationToken(
                session, null, List.of(new SimpleGrantedAuthority("ROLE_OWNER")));
    }

    private static Authentication cashierAuth() {
        AuthenticatedSession session = new AuthenticatedSession(2L, 20L, "kasir", "Mbak Ani", "cashier", true, false);
        return new UsernamePasswordAuthenticationToken(
                session, null, List.of(new SimpleGrantedAuthority("ROLE_CASHIER")));
    }

    private static Product sampleProduct() {
        return new Product(
                101L,
                SEMBAKO_ID,
                5L,
                "BRS-01",
                "8991234567890",
                "Beras Ramos",
                "kg",
                new BigDecimal("10.000"),
                12_000L,
                14_500L,
                true,
                List.of(new ProductUnitDefinition("karung", new BigDecimal("50.000"))));
    }

    @Test
    @Tag("REQ-F-PRD-008")
    @Tag("REQ-NFR-SEC-02")
    void returnsFullProductForOwnerAndProductPublicWithoutCostPriceForCashier() throws Exception {
        Product beras = sampleProduct();
        when(productService.searchProducts(any(), eq(SEMBAKO_ID), isNull(), isNull(), isNull(), isNull(), eq(1), eq(25)))
                .thenReturn(new PageResult<>(List.of(beras), 1, 25, 1));
        when(productService.getProduct(101L)).thenReturn(beras);

        // Pemilik melihat current_cost_price, current_selling_price, units, dan JsonNullable ter-unwrap rapi
        MvcResult ownerRes = mockMvc.perform(get("/api/v1/products")
                        .param("business_unit_id", SEMBAKO_ID.toString())
                        .with(authentication(ownerAuth())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].id").value(101))
                .andExpect(jsonPath("$.data[0].category_id").value(5))
                .andExpect(jsonPath("$.data[0].code").value("BRS-01"))
                .andExpect(jsonPath("$.data[0].barcode").value("8991234567890"))
                .andExpect(jsonPath("$.data[0].current_cost_price").value(12000))
                .andExpect(jsonPath("$.data[0].current_selling_price").value(14500))
                .andExpect(jsonPath("$.data[0].units[0].unit_name").value("karung"))
                .andExpect(jsonPath("$.meta.total").value(1))
                .andReturn();
        assertThat(ownerRes.getResponse().getContentAsString()).doesNotContain("\"present\"");

        // Kasir hanya menerima ProductPublic (sale_price) dan TIDAK boleh menerima current_cost_price (CON-10)
        MvcResult cashierList = mockMvc.perform(get("/api/v1/products")
                        .param("business_unit_id", SEMBAKO_ID.toString())
                        .with(authentication(cashierAuth())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].id").value(101))
                .andExpect(jsonPath("$.data[0].category_id").value(5))
                .andExpect(jsonPath("$.data[0].sale_price").value(14500))
                .andExpect(jsonPath("$.data[0].current_cost_price").doesNotExist())
                .andExpect(jsonPath("$.data[0].min_stock").doesNotExist())
                .andReturn();
        assertThat(cashierList.getResponse().getContentAsString())
                .doesNotContain("current_cost_price")
                .doesNotContain("12000");

        // Detail produk untuk kasir juga bebas harga modal
        MvcResult cashierDetail = mockMvc.perform(get("/api/v1/products/101")
                        .with(authentication(cashierAuth())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.sale_price").value(14500))
                .andExpect(jsonPath("$.data.current_cost_price").doesNotExist())
                .andReturn();
        assertThat(cashierDetail.getResponse().getContentAsString()).doesNotContain("current_cost_price");
    }

    @Test
    @Tag("REQ-F-PRD-005")
    @Tag("REQ-F-PRD-006")
    void deserializesJsonNullableFieldsOnPatchIncludingExplicitNullClear() throws Exception {
        Product updated = new Product(
                101L, SEMBAKO_ID, null, null, "8991234567890", "Beras Ramos Super", "kg",
                new BigDecimal("10.000"), 12_500L, 15_000L, true, List.of());
        when(productService.updateProduct(
                any(), eq(101L),
                anyBoolean(), any(),
                anyBoolean(), any(),
                anyBoolean(), any(),
                any(), any(), any(), any(), any()))
                .thenReturn(updated);

        // PATCH mengirim category_id=null dan code=null eksplisit, sementara barcode tidak dikirim
        mockMvc.perform(patch("/api/v1/products/101")
                        .with(authentication(ownerAuth()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "category_id": null,
                                  "code": null,
                                  "name": "Beras Ramos Super",
                                  "current_cost_price": 12500,
                                  "current_selling_price": 15000
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("Beras Ramos Super"))
                .andExpect(jsonPath("$.data.category_id").doesNotExist())
                .andExpect(jsonPath("$.data.code").doesNotExist())
                .andExpect(jsonPath("$.data.barcode").value("8991234567890"))
                .andExpect(jsonPath("$.data.current_cost_price").value(12500));

        verify(productService).updateProduct(
                any(), eq(101L),
                eq(true), isNull(),
                eq(true), isNull(),
                eq(false), isNull(),
                eq("Beras Ramos Super"), isNull(), eq(12500L), eq(15000L), isNull());

        // PATCH juga mendukung nilai non-null pada field JsonNullable (category_id, code, barcode)
        mockMvc.perform(patch("/api/v1/products/101")
                        .with(authentication(ownerAuth()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "category_id": 7,
                                  "code": "BRS-99",
                                  "barcode": "8999999999999"
                                }
                                """))
                .andExpect(status().isOk());

        verify(productService).updateProduct(
                any(), eq(101L),
                eq(true), eq(7L),
                eq(true), eq("BRS-99"),
                eq(true), eq("8999999999999"),
                isNull(), isNull(), isNull(), isNull(), isNull());
    }

    @Test
    @Tag("REQ-F-PRD-002")
    @Tag("REQ-F-PRD-005")
    @Tag("REQ-F-PRD-008")
    void enforcesOwnerRbacOnWriteAndPriceHistoryAndSerializesPriceHistoryNullables() throws Exception {
        // Kasir ditolak 403 pada create, patch, units, dan price-history
        mockMvc.perform(post("/api/v1/products")
                        .with(authentication(cashierAuth()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"business_unit_id\":\"" + SEMBAKO_ID + "\",\"name\":\"A\",\"base_unit\":\"pcs\",\"selling_price\":1000}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("FORBIDDEN"));

        mockMvc.perform(patch("/api/v1/products/101")
                        .with(authentication(cashierAuth()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"current_selling_price\":15000}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/v1/products/101/units")
                        .with(authentication(cashierAuth()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("[{\"unit_name\":\"karung\",\"factor_to_base\":50}]"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/products/101/price-history")
                        .with(authentication(cashierAuth())))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("FORBIDDEN"));

        // Pemilik membaca riwayat harga dengan old_cost_price null terserialisasi rapi
        when(productService.listPriceHistory(any(), eq(101L), eq(1), eq(25)))
                .thenReturn(new PageResult<>(
                        List.of(new PriceHistoryEntry(
                                1L, 101L, null, 12_000L, null, 14_500L, 1L, Instant.parse("2026-12-23T04:00:00Z"))),
                        1, 25, 1));

        MvcResult histResult = mockMvc.perform(get("/api/v1/products/101/price-history")
                        .with(authentication(ownerAuth())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].new_cost_price").value(12000))
                .andExpect(jsonPath("$.data[0].new_selling_price").value(14500))
                .andExpect(jsonPath("$.meta.total").value(1))
                .andReturn();
        assertThat(histResult.getResponse().getContentAsString()).doesNotContain("\"present\"");

        // Duplikat produk membalas 409 DUPLICATE_PRODUCT
        when(productService.createProduct(any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any()))
                .thenThrow(new DuplicateProductException("Nama produk sudah terdaftar."));
        mockMvc.perform(post("/api/v1/products")
                        .with(authentication(ownerAuth()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"business_unit_id\":\"" + SEMBAKO_ID + "\",\"name\":\"Beras\",\"base_unit\":\"kg\",\"selling_price\":14000}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("DUPLICATE_PRODUCT"));
    }
}
