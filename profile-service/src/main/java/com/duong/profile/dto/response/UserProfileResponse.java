package com.duong.profile.dto.response;

import com.duong.profile.enums.Visibility;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.time.LocalDate;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class UserProfileResponse {
    String id;
    String userId;
    String username;
    String avatar;
    String email;
    String firstName;
    String lastName;
    LocalDate dob;
    String city;

    Visibility visibility;

    private int followersCount;
    private int followingCount;

    private List<SimpleUserDtoResponse> followers;
    private List<SimpleUserDtoResponse> following;
}
