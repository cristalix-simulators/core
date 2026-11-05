package dev.matswuuu.simulator.event;

import com.google.gson.annotations.SerializedName;

public enum EventState {
    @SerializedName("NEXT")
    NEXT,
    @SerializedName("PREPARING")
    PREPARING,
    @SerializedName("STARTED")
    STARTED
}
