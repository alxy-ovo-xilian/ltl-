package com.ltl.runclub.module.activity.dto;

import com.ltl.runclub.module.activity.entity.Activity;
import com.ltl.runclub.module.activity.entity.ActivityGroup;
import lombok.Data;

import java.util.List;

@Data
public class ActivityCreateDTO {
    private Activity activity;
    private List<ActivityGroup> groupQuotas;
}
