package com.caesar.entity;

import lombok.Data;

@Data
public class CaesarTaskReviewConfig extends BaseEntity{

    int groupId;
    int taskType;
    int reviewUser;
    String reviewDesc;

}
