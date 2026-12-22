package com.tokorumahan.api.auth.adapters;

import com.tokorumahan.api.auth.AuthenticatedSession;
import com.tokorumahan.api.auth.application.AuthService;
import com.tokorumahan.api.auth.domain.InvalidCredentialsException;
import com.tokorumahan.api.auth.domain.LoginResult;
import com.tokorumahan.api.users.UserAuthRecord;
import com.tokorumahan.contract.api.AuthApi;
import com.tokorumahan.contract.model.AuthLoginPost200Response;
import com.tokorumahan.contract.model.AuthLoginPost200ResponseUser;
import com.tokorumahan.contract.model.AuthLoginPostRequest;
import com.tokorumahan.contract.model.AuthMeGet200Response;
import com.tokorumahan.contract.model.AuthUnlockPost200Response;
import com.tokorumahan.contract.model.AuthUnlockPostRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class AuthController implements AuthApi {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @Override
    public ResponseEntity<AuthLoginPost200Response> authLoginPost(AuthLoginPostRequest request) {
        LoginResult result = authService.login(
                request.getUsername(),
                request.getPin(),
                request.getDeviceId(),
                request.getDeviceLabel());

        AuthLoginPost200ResponseUser userDto = new AuthLoginPost200ResponseUser(
                result.userId(),
                result.username(),
                result.fullName(),
                AuthLoginPost200ResponseUser.RoleEnum.fromValue(result.role()))
                .isActive(result.active());

        AuthLoginPost200Response response = new AuthLoginPost200Response(result.token(), userDto)
                .expiresIn(result.expiresInSeconds())
                .idleLockSeconds(result.idleLockSeconds());

        return ResponseEntity.ok(response);
    }

    @Override
    public ResponseEntity<AuthMeGet200Response> authMeGet() {
        UserAuthRecord user = authService.getCurrentUser(requireSession());
        AuthLoginPost200ResponseUser userDto = new AuthLoginPost200ResponseUser(
                user.id(),
                user.username(),
                user.fullName(),
                AuthLoginPost200ResponseUser.RoleEnum.fromValue(user.role()))
                .isActive(user.active());

        return ResponseEntity.ok(new AuthMeGet200Response(userDto));
    }

    @Override
    public ResponseEntity<AuthUnlockPost200Response> authUnlockPost(AuthUnlockPostRequest request) {
        String rotatedToken = authService.unlock(requireSession(), request.getPin());
        return ResponseEntity.ok(new AuthUnlockPost200Response(rotatedToken));
    }

    @Override
    public ResponseEntity<Void> authLogoutPost() {
        authService.logout(requireSession());
        return ResponseEntity.noContent().build();
    }

    private static AuthenticatedSession requireSession() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof AuthenticatedSession session) {
            return session;
        }
        throw new InvalidCredentialsException("Silakan masuk dengan PIN Anda.");
    }
}
