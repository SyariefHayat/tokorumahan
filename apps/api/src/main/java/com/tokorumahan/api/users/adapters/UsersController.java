package com.tokorumahan.api.users.adapters;

import com.tokorumahan.api.users.application.OwnerBootstrapService;
import com.tokorumahan.api.users.domain.UserAccount;
import com.tokorumahan.contract.api.PenggunaApi;
import com.tokorumahan.contract.model.AuthLoginPost200ResponseUser;
import com.tokorumahan.contract.model.AuthMeGet200Response;
import com.tokorumahan.contract.model.BootstrapOwnerRequest;
import com.tokorumahan.contract.model.GetOwnerBootstrapStatus200Response;
import com.tokorumahan.contract.model.GetOwnerBootstrapStatus200ResponseData;
import com.tokorumahan.contract.model.UsersGet200Response;
import com.tokorumahan.contract.model.UsersIdPatchRequest;
import com.tokorumahan.contract.model.UsersIdPinPutRequest;
import com.tokorumahan.contract.model.UsersPostRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1")
public class UsersController implements PenggunaApi {

    private final OwnerBootstrapService ownerBootstrapService;

    public UsersController(OwnerBootstrapService ownerBootstrapService) {
        this.ownerBootstrapService = ownerBootstrapService;
    }

    @Override
    public ResponseEntity<GetOwnerBootstrapStatus200Response> getOwnerBootstrapStatus() {
        boolean bootstrapRequired = ownerBootstrapService.isOwnerBootstrapRequired();
        GetOwnerBootstrapStatus200Response response = new GetOwnerBootstrapStatus200Response(
                new GetOwnerBootstrapStatus200ResponseData(bootstrapRequired));
        return ResponseEntity.ok(response);
    }

    @Override
    public ResponseEntity<AuthMeGet200Response> bootstrapOwner(BootstrapOwnerRequest bootstrapOwnerRequest) {
        UserAccount created = ownerBootstrapService.bootstrapOwner(
                bootstrapOwnerRequest.getUsername(),
                bootstrapOwnerRequest.getFullName(),
                bootstrapOwnerRequest.getInitialPin());

        AuthLoginPost200ResponseUser userDto = new AuthLoginPost200ResponseUser(
                created.id(),
                created.username(),
                created.fullName(),
                AuthLoginPost200ResponseUser.RoleEnum.fromValue(created.role().value()))
                .isActive(created.active());

        return ResponseEntity.status(HttpStatus.CREATED).body(new AuthMeGet200Response(userDto));
    }

    @Override
    public ResponseEntity<UsersGet200Response> usersGet(Integer page, Integer perPage) {
        throw new ResponseStatusException(HttpStatus.NOT_IMPLEMENTED, "Administrasi pengguna belum diimplementasikan.");
    }

    @Override
    public ResponseEntity<AuthMeGet200Response> usersIdGet(Long id) {
        throw new ResponseStatusException(HttpStatus.NOT_IMPLEMENTED, "Administrasi pengguna belum diimplementasikan.");
    }

    @Override
    public ResponseEntity<AuthMeGet200Response> usersIdPatch(Long id, UsersIdPatchRequest usersIdPatchRequest) {
        throw new ResponseStatusException(HttpStatus.NOT_IMPLEMENTED, "Administrasi pengguna belum diimplementasikan.");
    }

    @Override
    public ResponseEntity<Void> usersIdPinPut(Long id, UsersIdPinPutRequest usersIdPinPutRequest) {
        throw new ResponseStatusException(HttpStatus.NOT_IMPLEMENTED, "Administrasi pengguna belum diimplementasikan.");
    }

    @Override
    public ResponseEntity<AuthMeGet200Response> usersPost(UsersPostRequest usersPostRequest) {
        throw new ResponseStatusException(HttpStatus.NOT_IMPLEMENTED, "Administrasi pengguna belum diimplementasikan.");
    }
}
