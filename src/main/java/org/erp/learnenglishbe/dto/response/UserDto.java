package org.erp.learnenglishbe.dto.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserDto {
    private UUID id;
    private String username;
    private String fullName;
    private Boolean gender;
    private String email;
    private String phone;
    private String address;
    private LocalDate birth;
}