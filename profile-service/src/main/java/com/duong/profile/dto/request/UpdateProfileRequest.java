package com.duong.profile.dto.request;

import com.duong.profile.enums.Visibility;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class UpdateProfileRequest {
    String email;
    String firstName;
    String lastName;
    LocalDate dob;
    String city;

    private Visibility visibility;
}