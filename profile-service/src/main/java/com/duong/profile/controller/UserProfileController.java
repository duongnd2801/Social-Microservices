package com.duong.profile.controller;

import com.duong.profile.dto.ApiResponse;
import com.duong.profile.dto.request.SearchUserRequest;
import com.duong.profile.dto.request.UpdateProfileRequest;
import com.duong.profile.dto.response.FollowSuggestionResponse;
import com.duong.profile.dto.response.SimpleUserDtoResponse;
import com.duong.profile.dto.response.UserProfileResponse;
import com.duong.profile.enums.Visibility;
import com.duong.profile.service.UserProfileService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class UserProfileController {

    UserProfileService userProfileService;

    // ===== PROFILE =====
    @GetMapping("/users/{userId}")
    public ApiResponse<UserProfileResponse> getByUserId(@PathVariable String userId) {
        return ApiResponse.<UserProfileResponse>builder()
                .result(userProfileService.getByUserId(userId)) // enforce visibility ở service
                .build();
    }

    @GetMapping("/users/my-profile")
    public ApiResponse<UserProfileResponse> getMyProfile() {
        return ApiResponse.<UserProfileResponse>builder()
                .result(userProfileService.getMyProfile())
                .build();
    }

    @PutMapping("/users/my-profile")
    public ApiResponse<UserProfileResponse> updateMyProfile(@RequestBody UpdateProfileRequest request) {
        return ApiResponse.<UserProfileResponse>builder()
                .result(userProfileService.updateMyProfile(request))
                .build();
    }

    @PatchMapping("/users/my-profile/visibility")
    public ApiResponse<UserProfileResponse> updateMyVisibility(@RequestParam Visibility v) {
        var req = new UpdateProfileRequest();
        req.setVisibility(v);
        return ApiResponse.<UserProfileResponse>builder()
                .result(userProfileService.updateMyProfile(req))
                .build();
    }

    @PutMapping(path = "/users/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<UserProfileResponse> updateAvatar(@RequestPart("file") MultipartFile file) {
        return ApiResponse.<UserProfileResponse>builder()
                .result(userProfileService.updateAvatar(file))
                .build();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/users")
    public ApiResponse<List<UserProfileResponse>> getAllProfiles() {
        return ApiResponse.<List<UserProfileResponse>>builder()
                .result(userProfileService.getAllProfiles())
                .build();
    }

    @PostMapping("/users/search")
    public ApiResponse<List<UserProfileResponse>> search(@RequestBody SearchUserRequest request) {
        return ApiResponse.<List<UserProfileResponse>>builder()
                .result(userProfileService.search(request)) // đã tôn trọng visibility
                .build();
    }

    // ===== FOLLOW / UNFOLLOW =====
    @PostMapping("/users/{targetUserId}/follow")
    public ApiResponse<String> follow(@PathVariable String targetUserId) {
        userProfileService.follow(targetUserId);
        return ApiResponse.<String>builder().message("Followed").result("OK").build();
    }

    @DeleteMapping("/users/{targetUserId}/follow")
    public ApiResponse<String> unfollow(@PathVariable String targetUserId) {
        userProfileService.unfollow(targetUserId);
        return ApiResponse.<String>builder().message("Unfollowed").result("OK").build();
    }

    // ===== LIST followers / following =====
    @GetMapping("/users/{userId}/following")
    public ApiResponse<List<SimpleUserDtoResponse>> following(
            @PathVariable String userId,
            @RequestParam(defaultValue = "0") @PositiveOrZero int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return ApiResponse.<List<SimpleUserDtoResponse>>builder()
                .result(userProfileService.getFollowing(userId, page, size))
                .build();
    }

    @GetMapping("/users/{userId}/followers")
    public ApiResponse<List<SimpleUserDtoResponse>> followers(
            @PathVariable String userId,
            @RequestParam(defaultValue = "0") @PositiveOrZero int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return ApiResponse.<List<SimpleUserDtoResponse>>builder()
                .result(userProfileService.getFollowers(userId, page, size))
                .build();
    }

    // ===== SUGGESTIONS =====
    @GetMapping("/users/suggestions")
    public ApiResponse<List<FollowSuggestionResponse>> suggestions(
            @RequestParam(defaultValue = "0") @PositiveOrZero int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return ApiResponse.<List<FollowSuggestionResponse>>builder()
                .result(userProfileService.suggestFollows(page, size))
                .build();
    }

    @GetMapping("/users/suggestions/count")
    public ApiResponse<Long> suggestionCount() {
        return ApiResponse.<Long>builder()
                .result(userProfileService.countFollowSuggestions())
                .build();
    }

    // ===== QUICK COUNTS (tiện FE) =====
    @GetMapping("/users/{userId}/followers/count")
    public ApiResponse<Long> countFollowers(@PathVariable String userId) {
        return ApiResponse.<Long>builder()
                .result(userProfileService.countFollowers(userId))
                .build();
    }

    @GetMapping("/users/{userId}/following/count")
    public ApiResponse<Long> countFollowing(@PathVariable String userId) {
        return ApiResponse.<Long>builder()
                .result(userProfileService.countFollowing(userId))
                .build();
    }
}
