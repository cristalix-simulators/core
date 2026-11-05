package dev.matswuuu.simulator.game.perk;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;

@EqualsAndHashCode(callSuper = true)
@Data
public class VipPerk extends Perk {

    private static final DateTimeFormatter FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    public static final String TYPE = "vip-perk";

    @SerializedName("endTime")
    private long endTime;

    @Override
    public List<String> getExtraDescription() {
        String endDate = Instant.ofEpochMilli(endTime)
                .atZone(ZoneId.of("Europe/Moscow"))
                .format(FORMATTER);
        return Collections.singletonList(SimulatorI18n.of(SimulatorI18n.PERK_VIP_EXPIRES, endDate));
    }

}
