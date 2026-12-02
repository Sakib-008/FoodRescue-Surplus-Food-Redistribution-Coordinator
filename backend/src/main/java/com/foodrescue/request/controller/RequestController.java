package com.foodrescue.request.controller;

import com.foodrescue.common.response.ApiResponse;
import com.foodrescue.request.dto.RequestDtos.CreateRequestBody;
import com.foodrescue.request.dto.RequestDtos.RequestResponse;
import com.foodrescue.request.service.RequestService;
import com.foodrescue.security.context.CurrentUser;
import com.foodrescue.user.entity.Role;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class RequestController {

    private final RequestService requestService;

    @PostMapping("/api/donations/{donationId}/requests")
    @PreAuthorize("hasRole('RECIPIENT')")
    public ResponseEntity<ApiResponse<RequestResponse>> create(@PathVariable Long donationId,
                                                               @Valid @RequestBody CreateRequestBody body) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(requestService.create(CurrentUser.id(), donationId, body)));
    }

    @GetMapping("/api/donations/{donationId}/requests")
    @PreAuthorize("hasRole('DONOR')")
    public ApiResponse<List<RequestResponse>> forDonation(@PathVariable Long donationId) {
        return ApiResponse.ok(requestService.forDonation(CurrentUser.id(), donationId));
    }

    @GetMapping("/api/requests/mine")
    @PreAuthorize("hasRole('RECIPIENT')")
    public ApiResponse<List<RequestResponse>> mine() {
        return ApiResponse.ok(requestService.mine(CurrentUser.id()));
    }

    @GetMapping("/api/requests/{id}")
    public ApiResponse<RequestResponse> get(@PathVariable Long id) {
        return ApiResponse.ok(requestService.get(CurrentUser.id(), CurrentUser.role() == Role.ADMIN, id));
    }

    @PutMapping("/api/requests/{id}")
    @PreAuthorize("hasRole('RECIPIENT')")
    public ApiResponse<RequestResponse> update(@PathVariable Long id, @Valid @RequestBody CreateRequestBody body) {
        return ApiResponse.ok(requestService.update(CurrentUser.id(), id, body));
    }

    @DeleteMapping("/api/requests/{id}")
    @PreAuthorize("hasRole('RECIPIENT')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        requestService.delete(CurrentUser.id(), id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/api/requests/{id}/accept")
    @PreAuthorize("hasRole('DONOR')")
    public ApiResponse<RequestResponse> accept(@PathVariable Long id) {
        return ApiResponse.ok(requestService.accept(CurrentUser.id(), id));
    }

    @PatchMapping("/api/requests/{id}/reject")
    @PreAuthorize("hasRole('DONOR')")
    public ApiResponse<RequestResponse> reject(@PathVariable Long id) {
        return ApiResponse.ok(requestService.reject(CurrentUser.id(), id));
    }

    @PatchMapping("/api/requests/{id}/cancel")
    @PreAuthorize("hasRole('RECIPIENT')")
    public ApiResponse<RequestResponse> cancel(@PathVariable Long id) {
        return ApiResponse.ok(requestService.cancel(CurrentUser.id(), id));
    }
}
