package dev.matswuuu.simulator.booster;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@NoArgsConstructor
@AllArgsConstructor
@Builder
@Data
public class Booster {

    private String name;
    private Type type;
    private UUID buyer;
    @Builder.Default
    private Set<UUID> thxPlayers = new HashSet<>();
    private String buff;
    private float value;

    private String localizedName;
    private String emoji;
    private String description;

    private long startTime;
    private long endTime;

    public Booster(String name, Type type, UUID buyer, String buff, float value, long duration) {
        this.name = name;
        this.type = type;
        this.buyer = buyer;
        this.thxPlayers = new HashSet<>();
        this.buff = buff;
        this.value = value;
        this.startTime = 0;
        this.endTime = duration;
    }

    public String getQueueId() {
        return type == Type.GLOBAL ? name : name + "-" + buyer;
    }

    public long getDuration() {
        return startTime == 0 ? endTime : endTime - startTime;
    }

    public boolean isFinished() {
        return System.currentTimeMillis() > endTime;
    }

    public void start() {
        thxPlayers.add(buyer);
        startTime = System.currentTimeMillis();
        endTime += startTime;
    }

    public void extend(long extendTime) {
        endTime += extendTime;
        thxPlayers.clear();
        thxPlayers.add(buyer);
    }

    public String getLocalizedName() {
        return localizedName == null || localizedName.isEmpty() ? name : localizedName;
    }

    public String getDescription() {
        return description == null || description.isEmpty() ? name : description;
    }

    public String getEmoji() {
        return emoji == null || emoji.isEmpty() ? name : emoji;
    }

    public enum Type {
        LOCAL("CYAN_LIGHT"),
        GLOBAL("BLUE_LIGHT");

        @Getter
        private final String color;

        Type(String color) {
            this.color = color;
        }
    }

}
