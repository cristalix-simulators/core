package dev.matswuuu.simulator.notification;

import lombok.Data;
import lombok.experimental.Accessors;

@Accessors(chain = true)
@Data
public class Notification {

    private String message;
    private boolean storeInHistory;
    private double duration = 5;
    private double verticalPosition = 16;
    private int maxWidth = 200;
    private boolean enableProgressLine = true;
    private boolean combineSimilar = true;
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
