package dev.matswuuu.simulator.notification;

import com.google.gson.annotations.SerializedName;
import lombok.Data;
import lombok.experimental.Accessors;

@Accessors(chain = true)
@Data
public class Notification {

    @SerializedName("message")
    private String message;
    @SerializedName("storeInHistory")
    private boolean storeInHistory;
    @SerializedName("duration")
    private double duration = 5;
    @SerializedName("verticalPosition")
    private double verticalPosition = 16;
    @SerializedName("maxWidth")
    private int maxWidth = 200;
    @SerializedName("enableProgressLine")
    private boolean enableProgressLine = true;
    @SerializedName("combineSimilar")
    private boolean combineSimilar = true;
    @SerializedName("createdAt")
    private long createdAt;

    public Notification copy() {
        Notification notification = new Notification();
        notification.message = this.message;
        notification.storeInHistory = this.storeInHistory;
        notification.duration = this.duration;
        notification.verticalPosition = this.verticalPosition;
        notification.maxWidth = this.maxWidth;
        notification.enableProgressLine = this.enableProgressLine;
        notification.combineSimilar = this.combineSimilar;
        notification.createdAt = this.createdAt;
        return notification;
    }

}
