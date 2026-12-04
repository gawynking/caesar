package com.caesar.model.code.func;

import com.caesar.model.code.enums.DatePeriod;
import com.caesar.util.DateUtils;

import java.text.ParseException;
import java.util.Date;
import java.util.Calendar;

public class Functions {


    /**
     * 获取dt
     *
     * @return
     */
    public static String getDt(){
        try {
            return DateUtils.dateFormat(DateUtils.dateAdd(new Date(),-1,false),"yyyyMMdd");
        } catch (ParseException e) {
            e.printStackTrace();
        }
        return null;
    }

    public static String getDt(DatePeriod period, Date date){
        String etlDate = getEtlDate();
        if(null == period || null == date){
            return etlDate;
        }
        try {
            switch (period) {
                case DAY:
                    etlDate = DateUtils.dateFormat(date, "yyyyMMdd");
                    break;
                case WEEK:
                    etlDate = DateUtils.dateFormat(weekStart(date), "yyyyMMdd");
                    break;
                case MONTH:
                    etlDate = DateUtils.dateFormat(DateUtils.dateParse(DateUtils.getMonthStart(date),"yyyy-MM-dd"),"yyyyMMdd");
            }
        }catch (Exception e){
            e.printStackTrace();
        }
        return etlDate;
    }


    /**
     * 获取ETL日期
     *
     * @return
     */
    public static String getEtlDate(){
        try {
            return DateUtils.dateFormat(DateUtils.dateAdd(new Date(),-1,false),"yyyy-MM-dd");
        } catch (ParseException e) {
            e.printStackTrace();
        }
        return null;
    }

    public static String getEtlDate(DatePeriod period, Date date){
        String etlDate = getEtlDate();
        if(null == period || null == date){
            return etlDate;
        }
        try {
            switch (period) {
                case DAY:
                    etlDate = DateUtils.dateFormat(date, "yyyy-MM-dd");
                    break;
                case WEEK:
                    etlDate = DateUtils.dateFormat(weekStart(date), "yyyy-MM-dd");
                    break;
                case MONTH:
                    etlDate = DateUtils.getMonthStart(date);
            }
        }catch (Exception e){
            e.printStackTrace();
        }
        return etlDate;
    }


    /**
     * 获取开始日期
     *
     * @return
     */
    public static String getStartDate(){
        try {
            return DateUtils.dateFormat(DateUtils.dateAdd(new Date(),-1,false),"yyyy-MM-dd");
        } catch (ParseException e) {
            e.printStackTrace();
        }
        return null;
    }

    public static String getStartDate(DatePeriod period, Date date){
        String etlDate = getStartDate();
        if(null == period || null == date){
            return etlDate;
        }
        try {
            switch (period) {
                case DAY:
                    etlDate = DateUtils.dateFormat(date, "yyyy-MM-dd");
                    break;
                case WEEK:
                    etlDate = DateUtils.dateFormat(weekStart(date), "yyyy-MM-dd");
                    break;
                case MONTH:
                    etlDate = DateUtils.getMonthStart(date);
            }
        }catch (Exception e){
            e.printStackTrace();
        }
        return etlDate;
    }


    /**
     * 获取结束日期
     *
     * @return
     */
    public static String getEndDate(){
        try {
            return DateUtils.dateFormat(DateUtils.dateAdd(new Date(),-1,false),"yyyy-MM-dd");
        } catch (ParseException e) {
            e.printStackTrace();
        }
        return null;
    }

    public static String getEndDate(DatePeriod period, Date date){
        String etlDate = getStartDate();
        if(null == period || null == date){
            return etlDate;
        }
        try {
            switch (period) {
                case DAY:
                    etlDate = DateUtils.dateFormat(date, "yyyy-MM-dd");
                    break;
                case WEEK:
                    Calendar weekEnd = Calendar.getInstance();
                    weekEnd.setTime(weekStart(date));
                    weekEnd.add(Calendar.DAY_OF_MONTH, 6);
                    etlDate = DateUtils.dateFormat(weekEnd.getTime(), "yyyy-MM-dd");
                    break;
                case MONTH:
                    etlDate = DateUtils.getMonthEnd(date);
            }
        }catch (Exception e){
            e.printStackTrace();
        }
        return etlDate;
    }


    private static Date weekStart(Date date) {
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(date);
        calendar.setFirstDayOfWeek(Calendar.MONDAY);
        int dayOfWeek = calendar.get(Calendar.DAY_OF_WEEK);
        calendar.add(Calendar.DAY_OF_MONTH, -((dayOfWeek + 5) % 7));
        return calendar.getTime();
    }
}
