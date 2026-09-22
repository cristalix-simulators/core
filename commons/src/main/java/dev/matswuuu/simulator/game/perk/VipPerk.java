package dev.matswuuu.simulator.game.perk;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

@EqualsAndHashCode(callSuper = true)
@Data
public class VipPerk extends Perk {

    private static final DateTimeFormatter FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    public static final String TYPE = "vip-perk";

    private long endTime;

    @Override
    public List<String> getExtraDescription() {
        String endDate = Instant.ofEpochMilli(endTime)
                .atZone(ZoneId.of("Europe/Moscow"))
                .format(FORMATTER);
        return Collections.singletonList(String.format("Истекает §a%s МСК", endDate));
    }

}
