package com.example.schedulemanager.models;

import android.os.Parcel;
import android.os.Parcelable;

public class Attachment implements Parcelable {
    private int id;
    private int scheduleId;
    private String filePath;
    private String fileType;

    public Attachment() {}

    public Attachment(String filePath, String fileType) {
        this.filePath = filePath;
        this.fileType = fileType;
    }

    protected Attachment(Parcel in) {
        id = in.readInt();
        scheduleId = in.readInt();
        filePath = in.readString();
        fileType = in.readString();
    }

    public static final Creator<Attachment> CREATOR = new Creator<Attachment>() {
        @Override
        public Attachment createFromParcel(Parcel in) {
            return new Attachment(in);
        }

        @Override
        public Attachment[] newArray(int size) {
            return new Attachment[size];
        }
    };

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeInt(id);
        dest.writeInt(scheduleId);
        dest.writeString(filePath);
        dest.writeString(fileType);
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getScheduleId() { return scheduleId; }
    public void setScheduleId(int scheduleId) { this.scheduleId = scheduleId; }

    public String getFilePath() { return filePath; }
    public void setFilePath(String filePath) { this.filePath = filePath; }

    public String getFileType() { return fileType; }
    public void setFileType(String fileType) { this.fileType = fileType; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Attachment that = (Attachment) o;
        return id == that.id && scheduleId == that.scheduleId && java.util.Objects.equals(filePath, that.filePath) && java.util.Objects.equals(fileType, that.fileType);
    }

    @Override
    public int hashCode() {
        return java.util.Objects.hash(id, scheduleId, filePath, fileType);
    }
}
