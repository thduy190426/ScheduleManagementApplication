package com.clnl.schedulemanager.utils;

import timber.log.Timber;

import com.clnl.schedulemanager.models.Category;
import com.clnl.schedulemanager.models.Priority;
import com.google.mlkit.nl.entityextraction.Entity;
import com.google.mlkit.nl.entityextraction.EntityAnnotation;
import com.google.mlkit.nl.entityextraction.EntityExtraction;
import com.google.mlkit.nl.entityextraction.EntityExtractor;
import com.google.mlkit.nl.entityextraction.EntityExtractorOptions;
import com.google.mlkit.nl.entityextraction.DateTimeEntity;

import java.util.Calendar;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class QuickAddParser {

    public interface OnParseResultListener {
        void onResult(Result result);
        void onError(Exception e);
    }

    public static class Result {
        public String title;
        public Calendar startTime;
        public Calendar endTime;
        public Priority priority;
        public Category category;

        public Result(String title, Calendar startTime, Calendar endTime, Priority priority, Category category) {
            this.title = title;
            this.startTime = startTime;
            this.endTime = endTime;
            this.priority = priority;
            this.category = category;
        }
    }

    public static void parse(String input, String language, OnParseResultListener listener) {
        EntityExtractor extractor = getExtractor(language);

        extractor.downloadModelIfNeeded()
                .addOnSuccessListener(v -> extractor.annotate(input)
                        .addOnSuccessListener(annotations -> {
                            Result result = processAnnotations(input, annotations, language);
                            listener.onResult(result);
                            extractor.close();
                        })
                        .addOnFailureListener(e -> {
                            Timber.e(e, "Entity extraction failed, falling back to regex");
                            listener.onResult(parseWithRegex(input, language));
                            listener.onError(e);
                            extractor.close();
                        }))
                .addOnFailureListener(e -> {
                    Timber.e(e, "Model download failed, falling back to regex");
                    listener.onResult(parseWithRegex(input, language));
                    listener.onError(e);
                    extractor.close();
                });
    }

    private static Result processAnnotations(String input, List<EntityAnnotation> annotations, String language) {
        String title = input;
        Calendar startCal = Calendar.getInstance();
        startCal.set(Calendar.SECOND, 0);
        startCal.set(Calendar.MILLISECOND, 0);
        Calendar endCal = null;
        
        Priority priority = detectPriority(input, language);
        Category category = detectCategory(input, language);

        boolean dateFound = false;
        String dateText = "";

        for (EntityAnnotation annotation : annotations) {
            for (Entity entity : annotation.getEntities()) {
                if (entity.getType() == Entity.TYPE_DATE_TIME) {
                    DateTimeEntity dateTimeEntity = entity.asDateTimeEntity();
                    if (dateTimeEntity != null) {
                        startCal.setTimeInMillis(dateTimeEntity.getTimestampMillis());
                        dateFound = true;
                        dateText = annotation.getAnnotatedText();
                        break;
                    }
                }
            }
            if (dateFound) break;
        }

        if (dateFound) {
            title = title.replace(dateText, "");
        } else {
            Result regexResult = parseWithRegex(input, language);
            startCal = regexResult.startTime;
            endCal = regexResult.endTime;
            title = regexResult.title;
        }

        title = cleanupTitle(title, language);
        
        if (endCal == null) {
            endCal = (Calendar) startCal.clone();
            endCal.add(Calendar.HOUR_OF_DAY, 1);
        }

        return new Result(title, startCal, endCal, priority, category);
    }

    public static Result parseWithRegex(String input, String language) {
        String title = input;
        Calendar startCal = Calendar.getInstance();
        startCal.set(Calendar.SECOND, 0);
        startCal.set(Calendar.MILLISECOND, 0);
        
        Priority priority = detectPriority(input, language);
        Category category = detectCategory(input, language);

        String lowerInput = input.toLowerCase();
        boolean isVietnamese = "vi".equalsIgnoreCase(language);

        Pattern relativePattern = isVietnamese ? 
                Pattern.compile("(\\d+)\\s*(phút|giờ|tiếng|ngày)\\s*(nữa|sau)") :
                Pattern.compile("in\\s*(\\d+)\\s*(minute|min|hour|hr|day)s?");
        
        Matcher relMatcher = relativePattern.matcher(lowerInput);
        if (relMatcher.find()) {
            String amountStr = relMatcher.group(1);
            String unitStr = relMatcher.group(2);
            if (amountStr != null && unitStr != null) {
                int amount = Integer.parseInt(amountStr);
                String unit = unitStr.toLowerCase();
                if (unit.contains("phút") || unit.contains("min")) {
                    startCal.add(Calendar.MINUTE, amount);
                } else if (unit.contains("giờ") || unit.contains("tiếng") || unit.contains("hour") || unit.contains("hr")) {
                    startCal.add(Calendar.HOUR_OF_DAY, amount);
                } else if (unit.contains("ngày") || unit.contains("day")) {
                    startCal.add(Calendar.DAY_OF_YEAR, amount);
                }
                String match = relMatcher.group(0);
                if (match != null) title = title.replace(match, "");
                lowerInput = title.toLowerCase();
            }
        }

        if (isVietnamese) {
            if (lowerInput.contains("mốt") || lowerInput.contains("ngày kia")) {
                startCal.add(Calendar.DAY_OF_YEAR, 2);
            } else if (lowerInput.contains("mai")) {
                startCal.add(Calendar.DAY_OF_YEAR, 1);
            }
            
            Pattern dayPattern = Pattern.compile("(?i)thứ\\s*(\\d|hai|ba|tư|năm|sáu|bảy|chủ nhật|cn)");
            Matcher dayMatcher = dayPattern.matcher(lowerInput);
            if (dayMatcher.find()) {
                String dayGroup = dayMatcher.group(1);
                if (dayGroup != null) {
                    int targetDay = parseVietnameseDay(dayGroup);
                    if (targetDay != -1) {
                        int currentDay = Calendar.getInstance().get(Calendar.DAY_OF_WEEK);
                        int daysToAdd = (targetDay - currentDay + 7) % 7;
                        if (daysToAdd == 0) daysToAdd = 7;
                        startCal.add(Calendar.DAY_OF_YEAR, daysToAdd);
                    }
                }
            }
        } else {
            if (lowerInput.contains("tomorrow")) {
                startCal.add(Calendar.DAY_OF_YEAR, 1);
            }
            Pattern dayPattern = Pattern.compile("(?i)(next\\s+)?(monday|tuesday|wednesday|thursday|friday|saturday|sunday)");
            Matcher dayMatcher = dayPattern.matcher(lowerInput);
            if (dayMatcher.find()) {
                String dayGroup = dayMatcher.group(2);
                if (dayGroup != null) {
                    int targetDay = parseEnglishDay(dayGroup);
                    int currentDay = Calendar.getInstance().get(Calendar.DAY_OF_WEEK);
                    int daysToAdd = (targetDay - currentDay + 7) % 7;
                    if (daysToAdd == 0) daysToAdd = 7;
                    startCal.add(Calendar.DAY_OF_YEAR, daysToAdd);
                }
            }
        }

        Pattern timePattern = Pattern.compile("(\\d{1,2})[:h](\\d{1,2})?");
        Matcher timeMatcher = timePattern.matcher(lowerInput);
        if (timeMatcher.find()) {
            String hourStr = timeMatcher.group(1);
            if (hourStr != null) {
                int hour = Integer.parseInt(hourStr);
                String minGroup = timeMatcher.group(2);
                int min = minGroup != null ? Integer.parseInt(minGroup) : 0;
                startCal.set(Calendar.HOUR_OF_DAY, hour);
                startCal.set(Calendar.MINUTE, min);
            }
        }

        title = cleanupTitle(title, language);
        if (title.isEmpty()) title = isVietnamese ? "Sự kiện mới" : "New Event";

        Calendar endCal = (Calendar) startCal.clone();
        endCal.add(Calendar.HOUR_OF_DAY, 1);

        return new Result(title, startCal, endCal, priority, category);
    }

    private static Priority detectPriority(String input, String language) {
        String lowerInput = input.toLowerCase();
        if ("vi".equalsIgnoreCase(language)) {
            if (lowerInput.matches(".*(gấp|quan trọng|cần thiết|khẩn).*")) return Priority.HIGH;
            if (lowerInput.matches(".*(vừa|trung bình).*")) return Priority.MEDIUM;
        } else {
            if (lowerInput.matches(".*(urgent|important|asap|critical).*")) return Priority.HIGH;
            if (lowerInput.matches(".*(medium|normal).*")) return Priority.MEDIUM;
        }
        return Priority.LOW;
    }

    private static Category detectCategory(String input, String language) {
        String lowerInput = input.toLowerCase();
        if ("vi".equalsIgnoreCase(language)) {
            if (lowerInput.matches(".*(học|trường|lớp|bài tập|thi|ôn tập).*")) return Category.STUDY;
            if (lowerInput.matches(".*(làm việc|họp|công ty|văn phòng|dự án|khách hàng|deadline).*")) return Category.WORK;
            if (lowerInput.matches(".*(gym|chạy bộ|thể dục|bác sĩ|khám|sức khỏe|yoga|bơi).*")) return Category.HEALTH;
            if (lowerInput.matches(".*(mua sắm|đi chợ|siêu thị|phim|hẹn hò|cà phê|cafe|ăn tối).*")) return Category.PERSONAL;
        } else {
            if (lowerInput.matches(".*(study|school|class|homework|exam|test|learn).*")) return Category.STUDY;
            if (lowerInput.matches(".*(work|meeting|office|project|client|deadline|job).*")) return Category.WORK;
            if (lowerInput.matches(".*(gym|run|exercise|doctor|health|yoga|swim|workout).*")) return Category.HEALTH;
            if (lowerInput.matches(".*(shopping|market|movie|date|coffee|cafe|dinner|party).*")) return Category.PERSONAL;
        }
        return Category.OTHER;
    }

    private static String cleanupTitle(String title, String language) {
        String result = title;
        if ("vi".equalsIgnoreCase(language)) {
            result = result.replaceAll("(?i)\\b(lúc|vào|vào lúc|ngày|mai|mốt|ngày kia|thứ|gấp|quan trọng|trung bình|vừa|hôm nay)\\b", "");
            result = result.replaceAll("(?i)\\b(học|làm việc|gym|mua sắm|hẹn hò|cà phê)\\b", "");
        } else {
            result = result.replaceAll("(?i)\\b(at|on|in|next|tomorrow|today|urgent|important|medium|normal)\\b", "");
            result = result.replaceAll("(?i)\\b(study|work|gym|shopping|date|coffee)\\b", "");
        }
        return result.replaceAll("\\s+", " ").trim();
    }

    public static void preDownloadModel(String language) {
        EntityExtractor extractor = getExtractor(language);
        extractor.downloadModelIfNeeded()
                .addOnSuccessListener(v -> {
                    Timber.d("Model downloaded successfully for %s", language);
                    extractor.close();
                })
                .addOnFailureListener(e -> {
                    Timber.e(e, "Model download failed for %s", language);
                    extractor.close();
                });
    }

    private static EntityExtractor getExtractor(String language) {
        String modelIdentifier = "vi".equalsIgnoreCase(language) ?
                EntityExtractorOptions.fromLanguageTag("vi") :
                EntityExtractorOptions.ENGLISH;

        if (modelIdentifier == null) {
            modelIdentifier = EntityExtractorOptions.ENGLISH;
        }

        return EntityExtraction.getClient(
                new EntityExtractorOptions.Builder(modelIdentifier).build());
    }

    private static int parseVietnameseDay(String day) {
        String d = day.toLowerCase();
        if (d.contains("hai") || d.equals("2")) return Calendar.MONDAY;
        if (d.contains("ba") || d.equals("3")) return Calendar.TUESDAY;
        if (d.contains("tư") || d.equals("4")) return Calendar.WEDNESDAY;
        if (d.contains("năm") || d.equals("5")) return Calendar.THURSDAY;
        if (d.contains("sáu") || d.equals("6")) return Calendar.FRIDAY;
        if (d.contains("bảy") || d.equals("7")) return Calendar.SATURDAY;
        if (d.contains("chủ nhật") || d.contains("cn")) return Calendar.SUNDAY;
        return -1;
    }

    private static int parseEnglishDay(String day) {
        String d = day.toLowerCase();
        switch (d) {
            case "monday":
                return Calendar.MONDAY;
            case "tuesday":
                return Calendar.TUESDAY;
            case "wednesday":
                return Calendar.WEDNESDAY;
            case "thursday":
                return Calendar.THURSDAY;
            case "friday":
                return Calendar.FRIDAY;
            case "saturday":
                return Calendar.SATURDAY;
            case "sunday":
                return Calendar.SUNDAY;
        }
        return -1;
    }
}
