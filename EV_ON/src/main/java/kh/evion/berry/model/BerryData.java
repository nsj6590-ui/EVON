
package kh.evion.berry.model;

import java.util.List;

public class BerryData {

    public Integer online;
    public Integer visitors;
    public Integer views;
    public List<HourData> hourly;
    public List<Integer> pageViews;

    public static class HourData {
        public Integer hour;
        public Integer count;
    }

    
    
    
    // 데이터 누락, 음수, 합계 불일치 등 검사
    public boolean valid() {
        if (online == null || visitors == null || views == null) {
            return false;
        }
        if (online < 0 || visitors < online || views < visitors) {
            return false;
        }
        if (hourly == null || hourly.size() == 0 || hourly.size() > 9) {
            return false;
        }
        if (pageViews == null || pageViews.size() != 4) {
            return false;
        }

        long visitorSum = 0;
        int lastHour = -1;

        for (HourData item : hourly) {
            if (item == null || item.hour == null || item.count == null) {
                return false;
            }
            if (item.hour < 0 || item.hour > 23 || item.count < 0) {
                return false;
            }
            if (item.hour <= lastHour) {
                return false;
            }

            lastHour = item.hour;
            visitorSum += item.count;
        }

        long viewSum = 0;

        for (Integer count : pageViews) {
            if (count == null || count < 0) {
                return false;
            }

            viewSum += count;
        }

        if (visitorSum > visitors || viewSum != views) {
            return false;
        }

        return true;
        
        
        
    }
}









