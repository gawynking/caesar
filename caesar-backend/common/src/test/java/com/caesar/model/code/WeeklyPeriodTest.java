package com.caesar.model.code;

import com.caesar.model.code.enums.DatePeriod;
import junit.framework.TestCase;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Map;

public class WeeklyPeriodTest extends TestCase {
    public void testWeeklyParametersCoverMondayThroughSundayAcrossYearBoundary() throws Exception {
        Date sunday = new SimpleDateFormat("yyyy-MM-dd").parse("2027-01-03");
        Map<String, String> parameters = TemplateUtils.generalRefreshParameter(DatePeriod.WEEK, sunday);

        assertEquals("week", parameters.get("period"));
        assertEquals("2026-12-28", parameters.get("etl_date"));
        assertEquals("2026-12-28", parameters.get("start_date"));
        assertEquals("2027-01-03", parameters.get("end_date"));
    }
}
