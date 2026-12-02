package com.foodrescue.pickup.controller;

import com.foodrescue.common.response.ApiResponse;
import com.foodrescue.pickup.dto.PickupDtos.PickupResponse;
import com.foodrescue.pickup.service.PickupService;
import com.foodrescue.security.context.CurrentUser;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/pickups")
@PreAuthorize("hasRole('VOLUNTEER')")
@RequiredArgsConstructor
public class PickupController {

    private final PickupService pickupService;

    @GetMapping("/open")
    public ApiResponse<List<PickupResponse>> open() {
        return ApiResponse.ok(pickupService.open());
    }

    @GetMapping("/mine")
    public ApiResponse<List<PickupResponse>> mine() {
        return ApiResponse.ok(pickupService.mine(CurrentUser.id()));
    }

    @PatchMapping("/{id}/accept")
    public ApiResponse<PickupResponse> accept(@PathVariable Long id) {
        return ApiResponse.ok(pickupService.accept(CurrentUser.id(), id));
    }

    @PatchMapping("/{id}/decline")
    public ApiResponse<PickupResponse> decline(@PathVariable Long id) {
        return ApiResponse.ok(pickupService.decline(CurrentUser.id(), id));
    }

    @PatchMapping("/{id}/picked-up")
    public ApiResponse<PickupResponse> pickedUp(@PathVariable Long id) {
        return ApiResponse.ok(pickupService.markPickedUp(CurrentUser.id(), id));
    }

    @PatchMapping("/{id}/delivered")
    public ApiResponse<PickupResponse> delivered(@PathVariable Long id) {
        return ApiResponse.ok(pickupService.markDelivered(CurrentUser.id(), id));
    }
}
