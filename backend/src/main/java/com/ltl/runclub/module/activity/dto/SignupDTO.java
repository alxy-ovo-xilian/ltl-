package com.ltl.runclub.module.activity.dto;

import lombok.Data;

@Data
public class SignupDTO {
    private Long groupId;
    private String emergencyName;
    private String emergencyPhone;
    private Boolean healthPromise;
}
