package dev.matswuuu.simulator.game;

import dev.matswuuu.simulator.number.BigNumber;
import lombok.Data;

@Data
public class BigNumberDocument {

    private double mantissa;
    private long exponent;

    public BigNumberDocument() {

    }

    public BigNumberDocument(double value) {
        BigNumber bigNumber = new BigNumber(value);
        this.mantissa = bigNumber.getMantissa();
        this.exponent = bigNumber.getExponent();
    }

    public static BigNumberDocument from(BigNumber bigNumber) {
        BigNumberDocument document = new BigNumberDocument();
        document.setMantissa(bigNumber.getMantissa());
        document.setExponent(bigNumber.getExponent());
        return document;
    }

    public static BigNumber to(BigNumberDocument document) {
        return new BigNumber(document.getMantissa(), document.getExponent());
    }

}
