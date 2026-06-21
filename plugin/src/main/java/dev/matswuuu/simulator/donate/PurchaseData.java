package dev.matswuuu.simulator.donate;

import lombok.Data;
import ru.cristalix.core.invoice.Invoice;

public record PurchaseData(String id,
                           int count,
                           Invoice invoice) {

}
