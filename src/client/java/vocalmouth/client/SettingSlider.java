package vocalmouth.client;

import java.util.function.IntConsumer;
import java.util.function.IntFunction;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.network.chat.Component;

/** Slider angka bulat dengan langkah tetap. */
final class SettingSlider extends AbstractSliderButton {
    private final int min, max, step;
    private final IntFunction<String> label;
    private final IntConsumer change;

    SettingSlider(int x, int y, int width, int start, int min, int max, int step,
            IntFunction<String> label, IntConsumer change) {
        super(x, y, width, 20, Component.empty(), (start - min) / (double) (max - min));
        this.min = min;
        this.max = max;
        this.step = step;
        this.label = label;
        this.change = change;
        updateMessage();
    }

    private int current() {
        return min + (int) Math.round(value * (max - min) / step) * step;
    }

    @Override
    protected void updateMessage() {
        setMessage(Component.literal(label.apply(current())));
    }

    @Override
    protected void applyValue() {
        change.accept(current());
    }
}
