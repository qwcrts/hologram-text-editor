package com.holotext.client.gui;

import java.util.function.Consumer;
import java.util.function.Function;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.network.chat.Component;

public class ValueSlider extends AbstractSliderButton {
    private final double min;
    private final double max;
    private final Function<Double, Component> formatter;
    private final Consumer<Double> consumer;

    public ValueSlider(int x, int y, int width, int height, double min, double max, double initial,
            Function<Double, Component> formatter, Consumer<Double> consumer) {
        super(x, y, width, height, Component.empty(), normalize(min, max, initial));
        this.min = min;
        this.max = max;
        this.formatter = formatter;
        this.consumer = consumer;
        this.updateMessage();
    }

    private static double normalize(double min, double max, double value) {
        if (max <= min) {
            return 0.0D;
        }
        return Math.max(0.0D, Math.min(1.0D, (value - min) / (max - min)));
    }

    public double realValue() {
        return this.min + this.value * (this.max - this.min);
    }

    public void setRealValue(double value) {
        this.value = normalize(this.min, this.max, value);
        this.updateMessage();
    }

    @Override
    protected void updateMessage() {
        if (this.formatter != null) {
            this.setMessage(this.formatter.apply(this.realValue()));
        }
    }

    @Override
    protected void applyValue() {
        if (this.consumer != null) {
            this.consumer.accept(this.realValue());
        }
    }
}
