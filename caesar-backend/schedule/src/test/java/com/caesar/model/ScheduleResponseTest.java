package com.caesar.model;

import com.alibaba.fastjson.JSONObject;
import junit.framework.TestCase;

public class ScheduleResponseTest extends TestCase {
    public void testRepresentsSuccessAndFailureWithoutNullDataAssumptions() {
        ScheduleResponse success = new ScheduleResponse().success("deploy", new JSONObject());
        ScheduleResponse failure = new ScheduleResponse().faild("deploy");

        assertEquals(200, success.getCode().intValue());
        assertEquals(500, failure.getCode().intValue());
        assertEquals("faild", failure.getMessage());
    }
}
