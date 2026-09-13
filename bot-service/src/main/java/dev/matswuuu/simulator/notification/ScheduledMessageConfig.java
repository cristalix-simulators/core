package dev.matswuuu.simulator.notification;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class ScheduledMessageConfig {

    private List<ScheduledMessage> messages = new ArrayList<>();

}
