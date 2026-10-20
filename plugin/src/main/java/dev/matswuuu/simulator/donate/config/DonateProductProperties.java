package dev.matswuuu.simulator.donate.config;

import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.visual.display.Display;
import jakarta.validation.constraints.*;
import lombok.Data;
import ru.cristalix.core.invoice.TransactionCategory;

import java.util.Map;

@Data
public class DonateProductProperties {

    @NotBlank
    private String id;
    @NotEmpty
    private Map<@Min(1) Integer, @Min(1) @Max(20_000) Integer> price;
    @NotNull
    private TransactionCategory category;
    private boolean allowBonuses = true;
    @NotBlank
    private String humanDescription;
    private int limit = 1;
    private Display display;

    private boolean isSingle() {
        return price.size() == 1;
    }

    private void validateCount(int count) {
        if (!price.containsKey(count)) {
            throw new IllegalStateException("count " + count + " is invalid");
        }
    }

    public int getPrice(int count) {
        validateCount(count);
        return price.get(count);
    }

    public String getDescription(int count) {
        validateCount(count);
        return isSingle() ? id : id + "-" + count;
    }

    public String getHumanDescription(int count) {
        validateCount(count);
        if (isSingle()) {
            return humanDescription;
        }
        if (humanDescription.startsWith("i18n.")) {
            return SimulatorI18n.of(humanDescription + "_count", count);
        }
        return humanDescription + " x" + count;
    }

}
