package com.duong.profile.dto.response.projection;

public record SuggestedUserRow(
        String userId,
        String username,
        String avatar,
        Long mutuals
) {}
