package com.example.schedulemanager.utils;

import com.example.schedulemanager.models.Priority;
import java.util.Calendar;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class QuickAddParser {

    public static class Result {
        public String title;
        public Calendar startTime;
        public Calendar endTime;
        public Priority priority;

        public Result(String title, Calendar startTime) {
            this(title, startTime, null, Priority.LOW);
        }

        public Result(String title, Calendar startTime, Calendar endTime, Priority priority) {
            this.title = title;
            this.startTime = startTime;
            this.endTime = endTime;
            this.priority = priority;
        }
    }

    public static Result parse(String input, String language) {
        String title = input;
        Calendar startCal = Calendar.getInstance();
        startCal.set(Calendar.SECOND, 0);
        startCal.set(Calendar.MILLISECOND, 0);
        
        Calendar endCal = null;
        Priority priority = Priority.LOW;

        String lowerInput = input.toLowerCase();
        boolean isVietnamese = "vi".equalsIgnoreCase(language);

        // 1. Priority Detection
        if (isVietnamese) {
            if (lowerInput.contains("gấp") || lowerInput.contains("quan trọng") || lowerInput.contains("ưu tiên cao")) {
                priority = Priority.HIGH;
                title = title.replaceAll("(?i)\\b(gấp|quan trọng|ưu tiên cao)\\b", "");
            } else if (lowerInput.contains("bình thường") || lowerInput.contains("vừa")) {
                priority = Priority.MEDIUM;
                title = title.replaceAll("(?i)\\b(bình thường|vừa)\\b", "");
            }
        } else {
            if (lowerInput.contains("urgent") || lowerInput.contains("high priority") || lowerInput.contains("important")) {
                priority = Priority.HIGH;
                title = title.replaceAll("(?i)\\b(urgent|high priority|important)\\b", "");
            } else if (lowerInput.contains("medium priority")) {
                priority = Priority.MEDIUM;
                title = title.replaceAll("(?i)\\bmedium priority\\b", "");
            }
        }

        // 2. Relative Time (Duration from now)
        Pattern relativePattern;
        if (isVietnamese) {
            relativePattern = Pattern.compile("(\\d+)\\s*(phút|giờ|tiếng|ngày)\\s*(nữa|sau)");
        } else {
            relativePattern = Pattern.compile("in\\s*(\\d+)\\s*(minute|min|hour|hr|day)s?");
        }
        
        lowerInput = title.toLowerCase();
        Matcher relMatcher = relativePattern.matcher(lowerInput);
        if (relMatcher.find()) {
            int amount = Integer.parseInt(relMatcher.group(1));
            String unit = relMatcher.group(2).toLowerCase();
            if (unit.contains("phút") || unit.contains("min")) {
                startCal.add(Calendar.MINUTE, amount);
            } else if (unit.contains("giờ") || unit.contains("tiếng") || unit.contains("hour") || unit.contains("hr")) {
                startCal.add(Calendar.HOUR_OF_DAY, amount);
            } else if (unit.contains("ngày") || unit.contains("day")) {
                startCal.add(Calendar.DAY_OF_YEAR, amount);
            }
            title = title.replace(relMatcher.group(0), "");
            lowerInput = title.toLowerCase();
        }

        // 3. Date Parsing
        if (isVietnamese) {
            if (lowerInput.contains("mốt") || lowerInput.contains("ngày kia")) {
                startCal.add(Calendar.DAY_OF_YEAR, 2);
                title = title.replaceAll("(?i)\\b(mốt|ngày kia)\\b", "");
            } else if (lowerInput.contains("mai")) {
                startCal.add(Calendar.DAY_OF_YEAR, 1);
                title = title.replaceAll("(?i)\\bmai\\b", "");
            } else if (lowerInput.contains("hôm nay")) {
                title = title.replaceAll("(?i)\\bhôm nay\\b", "");
            }
            
            Pattern datePattern = Pattern.compile("(\\d{1,2})[/-](\\d{1,2})");
            Matcher dateMatcher = datePattern.matcher(lowerInput);
            if (dateMatcher.find()) {
                int day = Integer.parseInt(dateMatcher.group(1));
                int month = Integer.parseInt(dateMatcher.group(2)) - 1;
                startCal.set(Calendar.DAY_OF_MONTH, day);
                startCal.set(Calendar.MONTH, month);
                title = title.replace(dateMatcher.group(0), "");
            }

            Pattern dayPattern = Pattern.compile("(?i)thứ\\s*(\\d|hai|ba|tư|năm|sáu|bảy|chủ nhật)\\s*(tuần sau|tới)?");
            Matcher dayMatcher = dayPattern.matcher(lowerInput);
            if (dayMatcher.find()) {
                int targetDay = parseVietnameseDay(dayMatcher.group(1));
                if (targetDay != -1) {
                    int currentDay = startCal.get(Calendar.DAY_OF_WEEK);
                    int daysToAdd = (targetDay - currentDay + 7) % 7;
                    if (daysToAdd == 0 && (lowerInput.contains("sau") || lowerInput.contains("tới"))) daysToAdd = 7;
                    startCal.add(Calendar.DAY_OF_YEAR, daysToAdd);
                    title = title.replace(dayMatcher.group(0), "");
                }
            }
        } else {
            if (lowerInput.contains("day after tomorrow")) {
                startCal.add(Calendar.DAY_OF_YEAR, 2);
                title = title.replaceAll("(?i)\\bday after tomorrow\\b", "");
            } else if (lowerInput.contains("tomorrow")) {
                startCal.add(Calendar.DAY_OF_YEAR, 1);
                title = title.replaceAll("(?i)\\btomorrow\\b", "");
            } else if (lowerInput.contains("today")) {
                title = title.replaceAll("(?i)\\btoday\\b", "");
            }

            Pattern datePattern = Pattern.compile("(\\d{1,2})[/-](\\d{1,2})");
            Matcher dateMatcher = datePattern.matcher(lowerInput);
            if (dateMatcher.find()) {
                int month = Integer.parseInt(dateMatcher.group(1)) - 1;
                int day = Integer.parseInt(dateMatcher.group(2));
                startCal.set(Calendar.MONTH, month);
                startCal.set(Calendar.DAY_OF_MONTH, day);
                title = title.replace(dateMatcher.group(0), "");
            }

            Pattern dayPattern = Pattern.compile("(?i)(next\\s+)?(monday|tuesday|wednesday|thursday|friday|saturday|sunday)");
            Matcher dayMatcher = dayPattern.matcher(lowerInput);
            if (dayMatcher.find()) {
                int targetDay = parseEnglishDay(dayMatcher.group(2));
                int currentDay = startCal.get(Calendar.DAY_OF_WEEK);
                int daysToAdd = (targetDay - currentDay + 7) % 7;
                if (daysToAdd == 0 || dayMatcher.group(1) != null) daysToAdd += 7;
                startCal.add(Calendar.DAY_OF_YEAR, daysToAdd);
                title = title.replace(dayMatcher.group(0), "");
            }
        }

        // 4. Time and Duration Parsing
        lowerInput = title.toLowerCase();
        
        // Duration: "for 2 hours", "trong 30 phút"
        Pattern durationPattern;
        if (isVietnamese) {
            durationPattern = Pattern.compile("(trong|khoảng)\\s*(\\d+)\\s*(phút|giờ|tiếng)");
        } else {
            durationPattern = Pattern.compile("for\\s*(\\d+)\\s*(minute|min|hour|hr)s?");
        }
        
        Matcher durMatcher = durationPattern.matcher(lowerInput);
        int durationMinutes = 60; // Default 1 hour
        if (durMatcher.find()) {
            int amount = Integer.parseInt(durMatcher.group(2));
            String unit = durMatcher.group(3).toLowerCase();
            if (unit.contains("phút") || unit.contains("min")) {
                durationMinutes = amount;
            } else {
                durationMinutes = amount * 60;
            }
            title = title.replace(durMatcher.group(0), "");
            lowerInput = title.toLowerCase();
        }

        // Specific Time
        String timeRegex = "(\\d{1,2})([:h g])?(\\d{1,2})?\\s*(am|pm|sáng|chiều|tối|đêm)?";
        Pattern timePattern = Pattern.compile(timeRegex);
        Matcher matcher = timePattern.matcher(lowerInput);

        int foundHour = -1;
        int foundMinute = 0;
        String fullTimeMatch = "";

        while (matcher.find()) {
            String hourStr = matcher.group(1);
            if (hourStr != null) {
                int h = Integer.parseInt(hourStr);
                if (h >= 0 && h <= 23) {
                    foundHour = h;
                    fullTimeMatch = matcher.group(0);
                    String minStr = matcher.group(3);
                    if (minStr != null) foundMinute = Integer.parseInt(minStr);
                    
                    String period = matcher.group(4);
                    if (period != null) {
                        if ((period.contains("pm") || period.contains("chiều") || period.contains("tối") || period.contains("đêm")) && foundHour < 12) {
                            foundHour += 12;
                        } else if ((period.contains("am") || period.contains("sáng")) && foundHour == 12) {
                            foundHour = 0;
                        }
                    }
                }
            }
        }

        if (foundHour != -1) {
            startCal.set(Calendar.HOUR_OF_DAY, foundHour);
            startCal.set(Calendar.MINUTE, foundMinute);
            title = title.replace(fullTimeMatch, "");
        }
        
        endCal = (Calendar) startCal.clone();
        endCal.add(Calendar.MINUTE, durationMinutes);

        // 5. Final Cleanup
        if (isVietnamese) {
            title = title.replaceAll("(?i)\\b(lúc|vào|vào lúc|chiều|tối|sáng|trưa|đêm|tuần sau|tới|ngày|khoảng|trong)\\b", "");
        } else {
            title = title.replaceAll("(?i)\\b(at|on|in|next|this|morning|afternoon|evening|night|am|pm|for)\\b", "");
        }

        title = title.replaceAll("\\s+", " ").trim();
        if (title.isEmpty()) {
            title = isVietnamese ? "Sự kiện mới" : "New Event";
        }

        return new Result(title, startCal, endCal, priority);
    }

    private static int parseVietnameseDay(String day) {
        day = day.toLowerCase();
        if (day.contains("hai") || day.equals("2")) return Calendar.MONDAY;
        if (day.contains("ba") || day.equals("3")) return Calendar.TUESDAY;
        if (day.contains("tư") || day.equals("4")) return Calendar.WEDNESDAY;
        if (day.contains("năm") || day.equals("5")) return Calendar.THURSDAY;
        if (day.contains("sáu") || day.equals("6")) return Calendar.FRIDAY;
        if (day.contains("bảy") || day.equals("7")) return Calendar.SATURDAY;
        if (day.contains("chủ nhật") || day.contains("cn")) return Calendar.SUNDAY;
        return -1;
    }

    private static int parseEnglishDay(String day) {
        day = day.toLowerCase();
        if (day.equals("monday")) return Calendar.MONDAY;
        if (day.equals("tuesday")) return Calendar.TUESDAY;
        if (day.equals("wednesday")) return Calendar.WEDNESDAY;
        if (day.equals("thursday")) return Calendar.THURSDAY;
        if (day.equals("friday")) return Calendar.FRIDAY;
        if (day.equals("saturday")) return Calendar.SATURDAY;
        if (day.equals("sunday")) return Calendar.SUNDAY;
        return -1;
    }
}
