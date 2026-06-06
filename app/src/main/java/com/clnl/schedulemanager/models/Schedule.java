package com.clnl.schedulemanager.models;

import android.os.Parcel;
import android.os.Parcelable;

import androidx.annotation.NonNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class Schedule implements Parcelable {
    private long id;
    private String title;
    private String description;
    private String date;
    private String startTime;
    private String endTime;
    private Priority priority;
    private Category category;
    private Recurrence recurrence;
    private int recurrenceInterval = 1;
    private String recurrenceDays;
    private boolean isCompleted;
    private int reminderMinutes;
    private String createdAt;
    private String customCategory;
    private int categoryColor;
    private String categoryIcon;
    private String attachmentPath;
    private long calendarEventId = -1;
    private boolean isOverdue;
    private int position;
    private boolean isSpecialDay;
    private List<Attachment> attachments = new ArrayList<>();
    private List<SubTask> subTasks = new ArrayList<>();


    public Schedule() {
    }

    protected Schedule(Parcel in) {
        id = in.readLong();
        title = in.readString();
        description = in.readString();
        date = in.readString();
        startTime = in.readString();
        endTime = in.readString();
        String priorityStr = in.readString();
        try {
            priority = priorityStr != null ? Priority.valueOf(priorityStr) : Priority.LOW;
        } catch (IllegalArgumentException e) {
            priority = Priority.LOW;
        }
        String categoryStr = in.readString();
        try {
            category = categoryStr != null ? Category.valueOf(categoryStr) : Category.OTHER;
        } catch (IllegalArgumentException e) {
            category = Category.OTHER;
        }
        String recurrenceStr = in.readString();
        try {
            recurrence = recurrenceStr != null ? Recurrence.valueOf(recurrenceStr) : Recurrence.NONE;
        } catch (IllegalArgumentException e) {
            recurrence = Recurrence.NONE;
        }
        recurrenceInterval = in.readInt();
        recurrenceDays = in.readString();
        isCompleted = in.readByte() != 0;
        reminderMinutes = in.readInt();
        createdAt = in.readString();
        customCategory = in.readString();
        categoryColor = in.readInt();
        categoryIcon = in.readString();
        attachmentPath = in.readString();
        position = in.readInt();
        isSpecialDay = in.readByte() != 0;
        attachments = in.createTypedArrayList(Attachment.CREATOR);
        subTasks = in.createTypedArrayList(SubTask.CREATOR);
    }


    public static final Creator<Schedule> CREATOR = new Creator<Schedule>() {
        @Override
        public Schedule createFromParcel(Parcel in) {
            return new Schedule(in);
        }

        @Override
        public Schedule[] newArray(int size) {
            return new Schedule[size];
        }
    };

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeLong(id);
        dest.writeString(title);
        dest.writeString(description);
        dest.writeString(date);
        dest.writeString(startTime);
        dest.writeString(endTime);
        dest.writeString(priority != null ? priority.name() : Priority.LOW.name());
        dest.writeString(category != null ? category.name() : Category.OTHER.name());
        dest.writeString(recurrence != null ? recurrence.name() : Recurrence.NONE.name());
        dest.writeInt(recurrenceInterval);
        dest.writeString(recurrenceDays);
        dest.writeByte((byte) (isCompleted ? 1 : 0));
        dest.writeInt(reminderMinutes);
        dest.writeString(createdAt);
        dest.writeString(customCategory);
        dest.writeInt(categoryColor);
        dest.writeString(categoryIcon);
        dest.writeString(attachmentPath);
        dest.writeInt(position);
        dest.writeByte((byte) (isSpecialDay ? 1 : 0));
        dest.writeTypedList(attachments);
        dest.writeTypedList(subTasks);
    }


    @Override
    public int describeContents() {
        return 0;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getDate() { return date; }
    public void setDate(String date) { this.date = date; }

    public String getStartTime() { return startTime; }
    public void setStartTime(String startTime) { this.startTime = startTime; }

    public String getEndTime() { return endTime; }
    public void setEndTime(String endTime) { this.endTime = endTime; }

    public Priority getPriority() { return priority; }
    public void setPriority(Priority priority) { this.priority = priority; }

    public Category getCategory() { return category; }
    public void setCategory(Category category) { this.category = category; }

    public Recurrence getRecurrence() { return recurrence; }
    public void setRecurrence(Recurrence recurrence) { this.recurrence = recurrence; }

    public int getRecurrenceInterval() { return recurrenceInterval; }
    public void setRecurrenceInterval(int recurrenceInterval) { this.recurrenceInterval = recurrenceInterval; }

    public String getRecurrenceDays() { return recurrenceDays; }
    public void setRecurrenceDays(String recurrenceDays) { this.recurrenceDays = recurrenceDays; }

    public boolean isCompleted() { return isCompleted; }
    public void setCompleted(boolean completed) { isCompleted = completed; }

    public int getReminderMinutes() { return reminderMinutes; }
    public void setReminderMinutes(int reminderMinutes) { this.reminderMinutes = reminderMinutes; }

    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }

    public String getCustomCategory() { return customCategory; }
    public void setCustomCategory(String customCategory) { this.customCategory = customCategory; }

    public int getCategoryColor() { return categoryColor; }
    public void setCategoryColor(int categoryColor) { this.categoryColor = categoryColor; }

    public String getCategoryIcon() { return categoryIcon; }
    public void setCategoryIcon(String categoryIcon) { this.categoryIcon = categoryIcon; }

    public String getAttachmentPath() { return attachmentPath; }
    public void setAttachmentPath(String attachmentPath) { this.attachmentPath = attachmentPath; }

    public long getCalendarEventId() { return calendarEventId; }
    public void setCalendarEventId(long calendarEventId) { this.calendarEventId = calendarEventId; }

    public boolean isOverdue() { return isOverdue; }
    public void setOverdue(boolean overdue) { isOverdue = overdue; }

    public int getPosition() { return position; }
    public void setPosition(int position) { this.position = position; }

    public boolean isSpecialDay() { return isSpecialDay; }
    public void setSpecialDay(boolean specialDay) { isSpecialDay = specialDay; }

    public List<Attachment> getAttachments() { return attachments; }

    public void setAttachments(List<Attachment> attachments) { this.attachments = attachments; }

    public List<SubTask> getSubTasks() { return subTasks; }
    public void setSubTasks(List<SubTask> subTasks) { this.subTasks = subTasks; }

    @NonNull
    @Override
    public String toString() {
        return "Schedule{" +
                "id=" + id +
                ", title='" + title + '\'' +
                ", date='" + date + '\'' +
                ", startTime='" + startTime + '\'' +
                ", isCompleted=" + isCompleted +
                '}';
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Schedule schedule = (Schedule) o;
        return id == schedule.id &&
                isCompleted == schedule.isCompleted &&
                reminderMinutes == schedule.reminderMinutes &&
                isSpecialDay == schedule.isSpecialDay &&
                Objects.equals(title, schedule.title) &&
                Objects.equals(description, schedule.description) &&
                Objects.equals(date, schedule.date) &&
                Objects.equals(startTime, schedule.startTime) &&
                Objects.equals(endTime, schedule.endTime) &&
                priority == schedule.priority &&
                category == schedule.category &&
                recurrence == schedule.recurrence &&
                recurrenceInterval == schedule.recurrenceInterval &&
                Objects.equals(recurrenceDays, schedule.recurrenceDays) &&
                Objects.equals(customCategory, schedule.customCategory) &&
                categoryColor == schedule.categoryColor &&
                Objects.equals(categoryIcon, schedule.categoryIcon) &&
                Objects.equals(attachmentPath, schedule.attachmentPath) &&
                Objects.equals(attachments, schedule.attachments) &&
                Objects.equals(subTasks, schedule.subTasks);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, title, description, date, startTime, endTime, priority, category, recurrence, recurrenceInterval, recurrenceDays, isCompleted, reminderMinutes, customCategory, categoryColor, categoryIcon, attachmentPath, attachments, subTasks, isSpecialDay);
    }

    public static class Builder {
        private final Schedule schedule = new Schedule();

        public Builder id(long id) { schedule.id = id; return this; }
        public Builder title(String title) { schedule.title = title; return this; }
        public Builder description(String description) { schedule.description = description; return this; }
        public Builder date(String date) { schedule.date = date; return this; }
        public Builder startTime(String startTime) { schedule.startTime = startTime; return this; }
        public Builder endTime(String endTime) { schedule.endTime = endTime; return this; }
        public Builder priority(Priority priority) { schedule.priority = priority; return this; }
        public Builder category(Category category) { schedule.category = category; return this; }
        public Builder recurrence(Recurrence recurrence) { schedule.recurrence = recurrence; return this; }
        public Builder recurrenceInterval(int interval) { schedule.recurrenceInterval = interval; return this; }
        public Builder recurrenceDays(String days) { schedule.recurrenceDays = days; return this; }
        public Builder isCompleted(boolean isCompleted) { schedule.isCompleted = isCompleted; return this; }
        public Builder reminderMinutes(int reminderMinutes) { schedule.reminderMinutes = reminderMinutes; return this; }
        public Builder createdAt(String createdAt) { schedule.createdAt = createdAt; return this; }
        public Builder customCategory(String customCategory) { schedule.customCategory = customCategory; return this; }
        public Builder categoryColor(int color) { schedule.categoryColor = color; return this; }
        public Builder categoryIcon(String icon) { schedule.categoryIcon = icon; return this; }
        public Builder attachmentPath(String attachmentPath) { schedule.attachmentPath = attachmentPath; return this; }
        public Builder isSpecialDay(boolean isSpecialDay) { schedule.isSpecialDay = isSpecialDay; return this; }
        public Builder attachments(List<Attachment> attachments) { schedule.attachments = attachments; return this; }
        public Builder subTasks(List<SubTask> subTasks) { schedule.subTasks = subTasks; return this; }

        public Schedule build() { return schedule; }
    }
}
