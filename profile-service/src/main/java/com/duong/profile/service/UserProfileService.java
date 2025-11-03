package com.duong.profile.service;

import com.duong.profile.dto.request.ProfileCreationRequest;
import com.duong.profile.dto.request.SearchUserRequest;
import com.duong.profile.dto.request.UpdateProfileRequest;
import com.duong.profile.dto.response.FollowSuggestionResponse;
import com.duong.profile.dto.response.SimpleUserDtoResponse;
import com.duong.profile.dto.response.UserProfileResponse;
import com.duong.profile.entity.UserProfile;
import com.duong.profile.enums.Visibility;
import com.duong.profile.exception.AppException;
import com.duong.profile.exception.ErrorCode;
import com.duong.profile.mapper.UserProfileMapper;
import com.duong.profile.repository.UserProfileRepository;
import com.duong.profile.repository.http.FileClient;
import com.duong.profile.dto.response.projection.SuggestedUserRow;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.AccessLevel;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Transactional(readOnly = true, transactionManager = "transactionManager")
public class UserProfileService {

    UserProfileRepository userProfileRepository;
    UserProfileMapper userProfileMapper;
    FileClient fileClient;

    // ===== Helper =====
    private String currentUserId() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }

    private void ensureExists(String userId) {
        userProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));
    }

    /** Quyền xem profile theo visibility */
    private boolean canViewProfile(String viewerId, UserProfile target) {
        if (viewerId != null && viewerId.equals(target.getUserId())) {
            return true;
        }

        Visibility v = target.getVisibility();
        if (v == null || v == Visibility.PUBLIC) return true;
        if (viewerId == null) return false;
        if (v == Visibility.PRIVATE) return false; // self đã return true ở trên

        // FRIENDS: cần follow 2 chiều
        return userProfileRepository.existsMutualFollow(viewerId, target.getUserId());
    }

    /** Quyền xem các list followers/following: dùng cùng luật như xem profile */
    private void ensureCanViewUserLists(String viewerId, String targetUserId) {
        UserProfile target = userProfileRepository.findByUserId(targetUserId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));
        if (!canViewProfile(viewerId, target)) {
            // dùng mã lỗi phù hợp hệ thống của bạn
            throw new AppException(ErrorCode.UNAUTHORIZED); // hoặc ErrorCode.FORBIDDEN nếu có
        }
    }

    // ===== Create =====
    @Transactional(transactionManager = "transactionManager")
    public UserProfileResponse createProfile(ProfileCreationRequest request) {
        UserProfile saved = userProfileRepository.save(userProfileMapper.toUserProfile(request));
        // trả về profile của chính chủ (viewer = owner) nên luôn xem được
        return getByUserId(saved.getUserId());
    }

    // ===== Get (internal id -> chuyển sang userId để load) =====
    public UserProfileResponse getUserProfile(String id) {
        UserProfile p = userProfileRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));
        return getByUserId(p.getUserId());
    }

    // ===== Get all (nhẹ, không enforce visibility và không load graph) =====
    public List<UserProfileResponse> getAllProfiles() {
        return userProfileRepository.findAll()
                .stream().map(userProfileMapper::toUserProfileResponse).toList();
    }

    // ===== Get by userId (enforce visibility + counts/lists chuẩn) =====
    public UserProfileResponse getByUserId(String targetUserId) {
        String viewer = currentUserId();

        // 1) Lấy node mục tiêu
        UserProfile node = userProfileRepository.findByUserId(targetUserId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));

        // 2) Check quyền xem
        if (!canViewProfile(viewer, node)) {
            throw new AppException(ErrorCode.UNAUTHORIZED); // hoặc FORBIDDEN nếu có
        }

        // 3) Map core
        UserProfileResponse res = userProfileMapper.toUserProfileResponse(node);

        // 4) Count chính xác
        res.setFollowersCount((int) userProfileRepository.countFollowers(targetUserId));
        res.setFollowingCount((int) userProfileRepository.countFollowing(targetUserId));

        // 5) Trả kèm một ít danh sách (top 20)
        var followers = userProfileRepository.findFollowersPage(targetUserId, 0, 20);
        var following = userProfileRepository.findFollowingPage(targetUserId, 0, 20);
        res.setFollowers(userProfileMapper.toSimpleList(followers));
        res.setFollowing(userProfileMapper.toSimpleList(following));

        return res;
    }

    public UserProfileResponse getMyProfile() {
        return getByUserId(currentUserId());
    }

    @Transactional(transactionManager = "transactionManager")
    public UserProfileResponse updateMyProfile(UpdateProfileRequest request) {
        String me = currentUserId();
        UserProfile profile = userProfileRepository.findByUserId(me)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));

        userProfileMapper.update(profile, request);
        // cho phép cập nhật visibility
        if (request.getVisibility() != null) {
            profile.setVisibility(request.getVisibility());
        }

        userProfileRepository.save(profile);
        return getByUserId(me);
    }

    @Transactional(transactionManager = "transactionManager")
    public UserProfileResponse updateAvatar(MultipartFile file) {
        String me = currentUserId();
        UserProfile profile = userProfileRepository.findByUserId(me)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));
        var uploaded = fileClient.uploadMedia(file);
        profile.setAvatar(uploaded.getResult().getUrl());
        userProfileRepository.save(profile);
        return getByUserId(me);
    }

    /** Search tôn trọng visibility: ưu tiên dùng searchVisibleUsers trong repo */
    public List<UserProfileResponse> search(SearchUserRequest request) {
        String me = currentUserId();
        String q = request.getKeyword() == null ? "" : request.getKeyword();
        long skip = 0L, limit = 50L;

        List<UserProfileResponse> visible;
        try {
            // nếu bạn đã thêm method này ở repository:
            visible = userProfileRepository.searchVisibleUsers(me, q, skip, limit)
                    .stream()
                    .filter(u -> !me.equals(u.getUserId()))
                    .map(userProfileMapper::toUserProfileResponse)
                    .toList();
        } catch (Exception ignore) {
            // fallback: method cũ (KHÔNG lọc visibility, chỉ dùng tạm)
            visible = userProfileRepository.findAllByUsernameLike(q)
                    .stream()
                    .filter(u -> !me.equals(u.getUserId()))
                    .map(userProfileMapper::toUserProfileResponse)
                    .toList();
        }
        return visible;
    }

    // ===== FOLLOW / UNFOLLOW =====
    @Transactional(transactionManager = "transactionManager")
    public void follow(String targetUserId) {
        String me = currentUserId();
        if (me.equals(targetUserId)) throw new AppException(ErrorCode.INVALID_KEY); // không tự follow
        ensureExists(me);
        ensureExists(targetUserId);
        userProfileRepository.follow(me, targetUserId); // idempotent
    }

    @Transactional(transactionManager = "transactionManager")
    public void unfollow(String targetUserId) {
        String me = currentUserId();
        if (me.equals(targetUserId)) return; // no-op
        userProfileRepository.unfollow(me, targetUserId); // idempotent
    }

    /** Các list có enforce visibility */
    public List<SimpleUserDtoResponse> getFollowing(String userId, int page, int size) {
        String viewer = currentUserId();
        ensureCanViewUserLists(viewer, userId);

        long skip = (long) Math.max(page, 0) * Math.max(size, 1);
        return userProfileMapper.toSimpleList(userProfileRepository.findFollowingPage(userId, skip, size));
    }

    public List<SimpleUserDtoResponse> getFollowers(String userId, int page, int size) {
        String viewer = currentUserId();
        ensureCanViewUserLists(viewer, userId);

        long skip = (long) Math.max(page, 0) * Math.max(size, 1);
        return userProfileMapper.toSimpleList(userProfileRepository.findFollowersPage(userId, skip, size));
    }

    public long countFollowing(String userId) { return userProfileRepository.countFollowing(userId); }
    public long countFollowers(String userId) { return userProfileRepository.countFollowers(userId); }

    // ===== Suggest follows (đã lọc PRIVATE ở query) =====
    public List<FollowSuggestionResponse> suggestFollows(int page, int size) {
        final String me = currentUserId();
        final int pg = Math.max(page, 0);
        final int sz = Math.max(size, 1);
        final long skip = (long) pg * sz;

        // 1) ưu tiên mutual
        List<SuggestedUserRow> rows = userProfileRepository.suggestByMutuals(me, skip, sz);

        // 2) fallback popular nếu mutual rỗng
        if (rows.isEmpty()) {
            rows = userProfileRepository.suggestPopular(me, skip, sz);
        }

        return rows.stream()
                .map(r -> FollowSuggestionResponse.builder()
                        .user(SimpleUserDtoResponse.builder()
                                .userId(r.userId())
                                .username(r.username())
                                .avatar(r.avatar())
                                .build())
                        .mutualCount(r.mutuals() == null ? 0 : r.mutuals().intValue())
                        .build())
                .toList();
    }

    public long countFollowSuggestions() {
        final String me = currentUserId();
        long mutual = userProfileRepository.countMutualSuggestions(me);
        if (mutual > 0) return mutual;
        return userProfileRepository.countPopularSuggestions(me);
    }
}