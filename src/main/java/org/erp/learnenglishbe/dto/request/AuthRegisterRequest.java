package org.erp.learnenglishbe.dto.request;
import lombok.Data;

import java.time.LocalDate;
import java.util.Set;

@Data
public class AuthRegisterRequest {
    private String username;
    private String password;
    private String fullName;
    private Boolean gender;
    private String email;
    private String phone;
    private String address;
    private LocalDate birth;
    private Set<String> roleCodes;
}