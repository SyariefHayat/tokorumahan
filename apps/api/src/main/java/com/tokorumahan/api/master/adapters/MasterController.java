package com.tokorumahan.api.master.adapters;

import com.tokorumahan.api.auth.AuthenticatedSession;
import com.tokorumahan.api.master.BusinessUnitSummary;
import com.tokorumahan.api.master.CategorySummary;
import com.tokorumahan.api.master.application.MasterService;
import com.tokorumahan.contract.api.MasterApi;
import com.tokorumahan.contract.model.CreateCategory201Response;
import com.tokorumahan.contract.model.CreateCategoryRequest;
import com.tokorumahan.contract.model.ListBusinessUnits200Response;
import com.tokorumahan.contract.model.ListBusinessUnits200ResponseDataInner;
import com.tokorumahan.contract.model.ListCategories200Response;
import com.tokorumahan.contract.model.ListCategories200ResponseDataInner;
import com.tokorumahan.contract.model.UpdateBusinessUnit200Response;
import com.tokorumahan.contract.model.UpdateBusinessUnitRequest;
import com.tokorumahan.contract.model.UsersGet200ResponseMeta;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class MasterController implements MasterApi {

    private final MasterService masterService;

    public MasterController(MasterService masterService) {
        this.masterService = masterService;
    }

    @Override
    public ResponseEntity<ListBusinessUnits200Response> listBusinessUnits() {
        List<ListBusinessUnits200ResponseDataInner> units = masterService.listBusinessUnits().stream()
                .map(MasterController::toUnitDto)
                .toList();
        UsersGet200ResponseMeta meta = new UsersGet200ResponseMeta(1, Math.max(1, units.size()), units.size());
        return ResponseEntity.ok(new ListBusinessUnits200Response(units, meta));
    }

    @Override
    public ResponseEntity<UpdateBusinessUnit200Response> updateBusinessUnit(
            UUID id,
            UpdateBusinessUnitRequest request) {
        BusinessUnitSummary updated = masterService.updateBusinessUnit(
                currentSession(),
                id,
                request.getName(),
                request.getIsActive());
        return ResponseEntity.ok(new UpdateBusinessUnit200Response(toUnitDto(updated)));
    }

    @Override
    public ResponseEntity<ListCategories200Response> listCategories(UUID businessUnitId, Boolean activeOnly) {
        boolean onlyActive = Boolean.TRUE.equals(activeOnly);
        List<ListCategories200ResponseDataInner> categories = masterService
                .listCategories(businessUnitId, onlyActive).stream()
                .map(MasterController::toCategoryDto)
                .toList();
        UsersGet200ResponseMeta meta = new UsersGet200ResponseMeta(
                1, Math.max(25, categories.size()), categories.size());
        return ResponseEntity.ok(new ListCategories200Response(categories, meta));
    }

    @Override
    public ResponseEntity<CreateCategory201Response> createCategory(CreateCategoryRequest request) {
        CategorySummary created = masterService.createCategory(
                currentSession(),
                request.getBusinessUnitId(),
                request.getName());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new CreateCategory201Response(toCategoryDto(created)));
    }

    @Override
    public ResponseEntity<CreateCategory201Response> updateCategory(
            Long id,
            UpdateBusinessUnitRequest request) {
        CategorySummary updated = masterService.updateCategory(
                currentSession(),
                id,
                request.getName(),
                request.getIsActive());
        return ResponseEntity.ok(new CreateCategory201Response(toCategoryDto(updated)));
    }

    private static AuthenticatedSession currentSession() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof AuthenticatedSession session) {
            return session;
        }
        return null;
    }

    private static ListBusinessUnits200ResponseDataInner toUnitDto(BusinessUnitSummary unit) {
        return new ListBusinessUnits200ResponseDataInner(
                unit.id(),
                ListBusinessUnits200ResponseDataInner.CodeEnum.fromValue(unit.code()),
                unit.name(),
                unit.active());
    }

    private static ListCategories200ResponseDataInner toCategoryDto(CategorySummary category) {
        return new ListCategories200ResponseDataInner(
                category.id(),
                category.businessUnitId(),
                category.name(),
                category.active());
    }
}
