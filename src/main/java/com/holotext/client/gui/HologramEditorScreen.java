package com.holotext.client.gui;

import com.holotext.HologramConstants;
import com.holotext.client.ClientHolograms;
import com.holotext.client.HologramColors;
import com.holotext.client.HologramLayout;
import com.holotext.client.ImeCompat;
import com.holotext.data.HologramAnimation;
import com.holotext.data.HologramData;
import com.holotext.network.CreateHologramPacket;
import com.holotext.network.DeleteHologramPacket;
import com.holotext.network.ModNetwork;
import com.holotext.network.UpdateHologramPacket;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.DoubleConsumer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

public class HologramEditorScreen extends Screen {
    private final HologramData draft;
    private final boolean creating;
    private final Map<EditBox, Runnable> fieldCommits = new HashMap<>();
    private int tab;
    private boolean statusError;
    private boolean parseFailed;
    private boolean saving;
    private Component status = Component.empty();

    private MultiLineEditBox textArea;
    private EditBox xField;
    private EditBox yField;
    private EditBox zField;
    private EditBox viewDistanceField;
    private EditBox colorField;
    private EditBox bgColorField;
    private EditBox fontField;
    private EditBox sizeField;
    private EditBox brightnessField;
    private EditBox opacityField;
    private EditBox bgOpacityField;
    private EditBox yawField;
    private EditBox pitchField;
    private EditBox followRangeField;
    private EditBox animationDurationField;
    private ValueSlider sizeSlider;
    private ValueSlider brightnessSlider;
    private ValueSlider opacitySlider;
    private ValueSlider bgOpacitySlider;
    private ValueSlider yawSlider;
    private ValueSlider pitchSlider;
    private ValueSlider followRangeSlider;
    private ValueSlider animationDurationSlider;
    private Button followButton;
    private Button facePlayerButton;
    private Button animationInButton;
    private Button animationOutButton;
    private Button boldButton;
    private Button italicButton;
    private Button underlineButton;
    private Button strikethroughButton;
    private Button textColorButton;
    private Button bgColorButton;
    private int orientationHintY = 170;

    public HologramEditorScreen(HologramData data, boolean creating) {
        super(Component.translatable("holotext.gui.title"));
        this.draft = data.copy();
        this.creating = creating;
    }

    public HologramData draft() {
        return this.draft;
    }

    @Override
    protected void init() {
        this.clearWidgets();
        this.fieldCommits.clear();
        this.textArea = null;
        this.xField = null;
        this.yField = null;
        this.zField = null;
        this.viewDistanceField = null;
        this.colorField = null;
        this.bgColorField = null;
        this.fontField = null;
        this.sizeField = null;
        this.brightnessField = null;
        this.opacityField = null;
        this.bgOpacityField = null;
        this.yawField = null;
        this.pitchField = null;
        this.followRangeField = null;
        this.animationDurationField = null;
        this.sizeSlider = null;
        this.brightnessSlider = null;
        this.opacitySlider = null;
        this.bgOpacitySlider = null;
        this.yawSlider = null;
        this.pitchSlider = null;
        this.followRangeSlider = null;
        this.animationDurationSlider = null;
        this.followButton = null;
        this.facePlayerButton = null;
        this.animationInButton = null;
        this.animationOutButton = null;
        this.boldButton = null;
        this.italicButton = null;
        this.underlineButton = null;
        this.strikethroughButton = null;
        this.textColorButton = null;
        this.bgColorButton = null;

        int cx = this.width / 2;
        int contentWidth = this.contentWidth();
        int left = cx - contentWidth / 2;
        int tabY = 22;
        int tabWidth = (contentWidth - 12) / 4;
        for (int i = 0; i < 4; i++) {
            final int index = i;
            this.addRenderableWidget(Button.builder(Component.translatable("holotext.gui.tab." + i), button -> {
                capture();
                this.tab = index;
                this.rebuildWidgets();
            }).bounds(left + i * (tabWidth + 4), tabY, tabWidth, 20).build());
        }

        int footerY = this.footerY();
        if (this.tab == 0) {
            buildContent(left, contentWidth, footerY);
        } else if (this.tab == 1) {
            buildStyle(left, contentWidth);
        } else if (this.tab == 2) {
            buildAnimation(left, contentWidth);
        }

        int saveWidth = Math.min(100, (contentWidth - 16) / 3);
        int cancelWidth = Math.min(80, contentWidth - 2 * saveWidth - 16);
        int total = this.creating ? saveWidth + 8 + cancelWidth : 2 * saveWidth + cancelWidth + 16;
        int start = cx - total / 2;
        this.addRenderableWidget(Button.builder(Component.translatable("holotext.gui.save"), button -> {
            save();
        }).bounds(start, footerY, saveWidth, 20).build());
        this.addRenderableWidget(Button.builder(Component.translatable("holotext.gui.cancel"), button -> {
            this.onClose();
        }).bounds(start + saveWidth + 8, footerY, cancelWidth, 20).build());
        if (!this.creating) {
            this.addRenderableWidget(Button.builder(Component.translatable("holotext.gui.delete"), button -> {
                confirmDelete();
            }).bounds(start + saveWidth + 8 + cancelWidth + 8, footerY, saveWidth, 20).build());
        }
    }

    private int contentWidth() {
        return Math.max(180, Math.min(440, this.width - 20));
    }

    private int left() {
        return this.width / 2 - this.contentWidth() / 2;
    }

    private int footerY() {
        return this.height - 24;
    }

    private void buildContent(int left, int contentWidth, int footerY) {
        int textTop = 46;
        int textHeight = Math.max(40, Math.min(110, footerY - textTop - 108));
        this.textArea = new MultiLineEditBox(this.font, left, textTop, contentWidth, textHeight,
                Component.translatable("holotext.gui.text_hint"), Component.translatable("holotext.gui.text"));
        this.textArea.setCharacterLimit(HologramConstants.MAX_TEXT);
        this.textArea.setValue(this.draft.text == null ? "" : this.draft.text);
        this.addRenderableWidget(this.textArea);

        int fieldY = textTop + textHeight + 18;
        int gap = 6;
        int fieldWidth = (contentWidth - gap * 3) / 4;
        this.xField = new EditBox(this.font, left, fieldY, fieldWidth, 20, Component.translatable("holotext.gui.x"));
        this.xField.setMaxLength(32);
        this.xField.setValue(format(this.draft.x));
        this.addRenderableWidget(this.xField);

        this.yField = new EditBox(this.font, left + (fieldWidth + gap), fieldY, fieldWidth, 20,
                Component.translatable("holotext.gui.y"));
        this.yField.setMaxLength(32);
        this.yField.setValue(format(this.draft.y));
        this.addRenderableWidget(this.yField);

        this.zField = new EditBox(this.font, left + 2 * (fieldWidth + gap), fieldY, fieldWidth, 20,
                Component.translatable("holotext.gui.z"));
        this.zField.setMaxLength(32);
        this.zField.setValue(format(this.draft.z));
        this.addRenderableWidget(this.zField);

        this.viewDistanceField = new EditBox(this.font, left + 3 * (fieldWidth + gap), fieldY, fieldWidth, 20,
                Component.translatable("holotext.gui.view_distance"));
        this.viewDistanceField.setMaxLength(4);
        this.viewDistanceField.setValue(Integer.toString(this.draft.viewDistance));
        this.addRenderableWidget(this.viewDistanceField);

        int buttonY = fieldY + 26;
        int half = (contentWidth - 8) / 2;
        this.followButton = Button.builder(followLabel(), button -> {
            this.draft.follow = !this.draft.follow;
            button.setMessage(followLabel());
            updateOrientationState();
        }).bounds(left, buttonY, half, 20).build();
        this.addRenderableWidget(this.followButton);

        this.facePlayerButton = Button.builder(Component.translatable("holotext.gui.face_player"), button -> {
            if (this.minecraft != null && this.minecraft.player != null) {
                this.draft.follow = false;
                this.draft.faceToward(this.minecraft.player.getEyePosition());
                if (this.followButton != null) {
                    this.followButton.setMessage(followLabel());
                }
                syncOrientationFields();
                updateOrientationState();
            }
        }).bounds(left + half + 8, buttonY, half, 20).build();
        this.addRenderableWidget(this.facePlayerButton);

        int rangeY = buttonY + 26;
        int rangeFieldWidth = 46;
        this.followRangeSlider = new ValueSlider(left, rangeY, contentWidth - rangeFieldWidth - 4, 20,
                HologramConstants.MIN_FOLLOW_RANGE, HologramConstants.MAX_FOLLOW_RANGE, this.draft.followRange,
                value -> Component.translatable("holotext.gui.follow_range_value", format(value)),
                value -> {
                    this.draft.followRange = value.floatValue();
                    syncNumber(this.followRangeField, value);
                });
        this.addRenderableWidget(this.followRangeSlider);
        this.followRangeField = numberField(left + contentWidth - rangeFieldWidth, rangeY, rangeFieldWidth,
                this.draft.followRange);
        this.fieldCommits.put(this.followRangeField,
                () -> applyNumber(this.followRangeField, HologramConstants.MIN_FOLLOW_RANGE,
                        HologramConstants.MAX_FOLLOW_RANGE, this.followRangeSlider,
                        value -> this.draft.followRange = (float) value));
        updateOrientationState();
    }

    private void buildAnimation(int left, int contentWidth) {
        int top = 46;
        int half = (contentWidth - 8) / 2;
        this.animationInButton = Button.builder(animationLabel(true), button -> {
            this.draft.animation = this.draft.animation.next();
            button.setMessage(animationLabel(true));
        }).bounds(left, top, half, 20).build();
        this.addRenderableWidget(this.animationInButton);

        this.animationOutButton = Button.builder(animationLabel(false), button -> {
            this.draft.animationOut = this.draft.animationOut.next();
            button.setMessage(animationLabel(false));
        }).bounds(left + half + 8, top, half, 20).build();
        this.addRenderableWidget(this.animationOutButton);

        int durationY = top + 36;
        int fieldWidth = 46;
        this.animationDurationSlider = new ValueSlider(left, durationY, contentWidth - fieldWidth - 4, 20,
                HologramConstants.MIN_ANIMATION_DURATION, HologramConstants.MAX_ANIMATION_DURATION,
                this.draft.animationDuration,
                value -> Component.translatable("holotext.gui.animation_duration_value", format(value)),
                value -> {
                    this.draft.animationDuration = value.floatValue();
                    syncNumber(this.animationDurationField, value);
                });
        this.addRenderableWidget(this.animationDurationSlider);
        this.animationDurationField = numberField(left + contentWidth - fieldWidth, durationY, fieldWidth,
                this.draft.animationDuration);
        this.fieldCommits.put(this.animationDurationField,
                () -> applyNumber(this.animationDurationField, HologramConstants.MIN_ANIMATION_DURATION,
                        HologramConstants.MAX_ANIMATION_DURATION, this.animationDurationSlider,
                        value -> this.draft.animationDuration = (float) value));
    }

    private void buildStyle(int left, int contentWidth) {
        int colWidth = (contentWidth - 8) / 2;
        int right = left + colWidth + 8;
        int top = 46;
        int inputWidth = 46;
        int sliderWidth = Math.max(30, colWidth - inputWidth - 4);

        this.sizeField = numberField(left + sliderWidth + 4, top, inputWidth, this.draft.size);
        this.sizeSlider = new ValueSlider(left, top, sliderWidth, 20, HologramConstants.MIN_SIZE,
                HologramConstants.MAX_SIZE, this.draft.size,
                value -> Component.translatable("holotext.gui.size_value", format(value)),
                value -> {
                    this.draft.size = value.floatValue();
                    syncNumber(this.sizeField, value);
                });
        this.addRenderableWidget(this.sizeSlider);
        this.fieldCommits.put(this.sizeField, () -> applyNumber(this.sizeField, HologramConstants.MIN_SIZE,
                HologramConstants.MAX_SIZE, this.sizeSlider, value -> this.draft.size = (float) value));

        this.brightnessField = numberField(left + sliderWidth + 4, top + 22, inputWidth, this.draft.brightness);
        this.brightnessSlider = new ValueSlider(left, top + 22, sliderWidth, 20,
                HologramConstants.MIN_BRIGHTNESS, HologramConstants.MAX_BRIGHTNESS, this.draft.brightness,
                value -> Component.translatable("holotext.gui.brightness_value", format(value)),
                value -> {
                    this.draft.brightness = value.floatValue();
                    syncNumber(this.brightnessField, value);
                });
        this.addRenderableWidget(this.brightnessSlider);
        this.fieldCommits.put(this.brightnessField, () -> applyNumber(this.brightnessField,
                HologramConstants.MIN_BRIGHTNESS, HologramConstants.MAX_BRIGHTNESS, this.brightnessSlider,
                value -> this.draft.brightness = (float) value));

        this.opacityField = numberField(left + sliderWidth + 4, top + 44, inputWidth, this.draft.opacity);
        this.opacitySlider = new ValueSlider(left, top + 44, sliderWidth, 20, 0.0D, 1.0D, this.draft.opacity,
                value -> Component.translatable("holotext.gui.opacity_value", format(value)),
                value -> {
                    this.draft.opacity = value.floatValue();
                    syncNumber(this.opacityField, value);
                });
        this.addRenderableWidget(this.opacitySlider);
        this.fieldCommits.put(this.opacityField, () -> applyNumber(this.opacityField, 0.0D, 1.0D,
                this.opacitySlider, value -> this.draft.opacity = (float) value));

        this.bgOpacityField = numberField(right + sliderWidth + 4, top, inputWidth, this.draft.bgOpacity);
        this.bgOpacitySlider = new ValueSlider(right, top, sliderWidth, 20, 0.0D, 1.0D, this.draft.bgOpacity,
                value -> Component.translatable("holotext.gui.bg_opacity_value", format(value)),
                value -> {
                    this.draft.bgOpacity = value.floatValue();
                    syncNumber(this.bgOpacityField, value);
                });
        this.addRenderableWidget(this.bgOpacitySlider);
        this.fieldCommits.put(this.bgOpacityField, () -> applyNumber(this.bgOpacityField, 0.0D, 1.0D,
                this.bgOpacitySlider, value -> this.draft.bgOpacity = (float) value));

        this.yawField = numberField(right + sliderWidth + 4, top + 22, inputWidth, this.draft.yaw);
        this.yawSlider = new ValueSlider(right, top + 22, sliderWidth, 20, -180.0D, 180.0D, this.draft.yaw,
                value -> Component.translatable("holotext.gui.yaw_value", format(value)),
                value -> {
                    this.draft.yaw = value.floatValue();
                    syncNumber(this.yawField, value);
                });
        this.addRenderableWidget(this.yawSlider);
        this.fieldCommits.put(this.yawField, () -> applyNumber(this.yawField, -180.0D, 180.0D,
                this.yawSlider, value -> this.draft.yaw = (float) value));

        this.pitchField = numberField(right + sliderWidth + 4, top + 44, inputWidth, this.draft.pitch);
        this.pitchSlider = new ValueSlider(right, top + 44, sliderWidth, 20, -90.0D, 90.0D, this.draft.pitch,
                value -> Component.translatable("holotext.gui.pitch_value", format(value)),
                value -> {
                    this.draft.pitch = value.floatValue();
                    syncNumber(this.pitchField, value);
                });
        this.addRenderableWidget(this.pitchSlider);
        this.fieldCommits.put(this.pitchField, () -> applyNumber(this.pitchField, -90.0D, 90.0D,
                this.pitchSlider, value -> this.draft.pitch = (float) value));

        int colorY = top + 78;
        int swatch = 22;
        int colorFieldWidth = colWidth - swatch - 4;
        this.colorField = new EditBox(this.font, left, colorY, colorFieldWidth, 20,
                Component.translatable("holotext.gui.text_color"));
        this.colorField.setMaxLength(7);
        this.colorField.setValue(hex(this.draft.color));
        this.addRenderableWidget(this.colorField);
        this.textColorButton = Button.builder(Component.empty(), button -> openColorPicker(false))
                .bounds(left + colWidth - swatch, colorY, swatch, 20).build();
        this.addRenderableWidget(this.textColorButton);

        this.bgColorField = new EditBox(this.font, right, colorY, colorFieldWidth, 20,
                Component.translatable("holotext.gui.bg_color"));
        this.bgColorField.setMaxLength(7);
        this.bgColorField.setValue(hex(this.draft.bgColor));
        this.addRenderableWidget(this.bgColorField);
        this.bgColorButton = Button.builder(Component.empty(), button -> openColorPicker(true))
                .bounds(right + colWidth - swatch, colorY, swatch, 20).build();
        this.addRenderableWidget(this.bgColorButton);

        int fontY = colorY + 32;
        this.fontField = new EditBox(this.font, left, fontY, colWidth, 20,
                Component.translatable("holotext.gui.font"));
        this.fontField.setMaxLength(128);
        this.fontField.setValue(this.draft.font);
        this.addRenderableWidget(this.fontField);

        this.addRenderableWidget(Button.builder(Component.translatable("holotext.gui.select_font"), button -> {
            if (this.minecraft != null) {
                this.minecraft.setScreen(new FontSelectScreen(this, this.draft.font, selected -> {
                    this.draft.font = selected;
                    if (this.fontField != null) {
                        this.fontField.setValue(selected);
                    }
                }));
            }
        }).bounds(right, fontY, colWidth, 20).build());

        int toggleY = fontY + 26;
        int toggleWidth = (contentWidth - 18) / 4;
        this.boldButton = Button.builder(styleLabel("B", this.draft.bold), button -> {
            this.draft.bold = !this.draft.bold;
            button.setMessage(styleLabel("B", this.draft.bold));
        }).bounds(left, toggleY, toggleWidth, 18).build();
        this.addRenderableWidget(this.boldButton);
        this.italicButton = Button.builder(styleLabel("I", this.draft.italic), button -> {
            this.draft.italic = !this.draft.italic;
            button.setMessage(styleLabel("I", this.draft.italic));
        }).bounds(left + toggleWidth + 6, toggleY, toggleWidth, 18).build();
        this.addRenderableWidget(this.italicButton);
        this.underlineButton = Button.builder(styleLabel("U", this.draft.underline), button -> {
            this.draft.underline = !this.draft.underline;
            button.setMessage(styleLabel("U", this.draft.underline));
        }).bounds(left + 2 * (toggleWidth + 6), toggleY, toggleWidth, 18).build();
        this.addRenderableWidget(this.underlineButton);
        this.strikethroughButton = Button.builder(styleLabel("S", this.draft.strikethrough), button -> {
            this.draft.strikethrough = !this.draft.strikethrough;
            button.setMessage(styleLabel("S", this.draft.strikethrough));
        }).bounds(left + 3 * (toggleWidth + 6), toggleY, toggleWidth, 18).build();
        this.addRenderableWidget(this.strikethroughButton);

        this.orientationHintY = toggleY + 24;
        updateOrientationState();
    }

    private static Component styleLabel(String letter, boolean enabled) {
        return Component.literal(enabled ? "[" + letter + "]" : letter);
    }

    private void syncOrientationFields() {
        if (this.yawSlider != null) {
            this.yawSlider.setRealValue(this.draft.yaw);
            this.pitchSlider.setRealValue(this.draft.pitch);
        }
        if (this.yawField != null && !this.yawField.isFocused()) {
            this.yawField.setValue(format(this.draft.yaw));
        }
        if (this.pitchField != null && !this.pitchField.isFocused()) {
            this.pitchField.setValue(format(this.draft.pitch));
        }
    }

    private EditBox numberField(int x, int y, int width, double value) {
        EditBox field = new EditBox(this.font, x, y, width, 20, Component.empty());
        field.setMaxLength(12);
        field.setValue(format(value));
        this.addRenderableWidget(field);
        return field;
    }

    private void updateOrientationState() {
        boolean enabled = !this.draft.follow;
        if (this.yawSlider != null) {
            this.yawSlider.active = enabled;
            this.pitchSlider.active = enabled;
        }
        if (this.yawField != null) {
            this.yawField.setEditable(enabled);
            this.pitchField.setEditable(enabled);
            this.yawField.setTextColor(enabled ? 0xE0E0E0 : 0x666666);
            this.pitchField.setTextColor(enabled ? 0xE0E0E0 : 0x666666);
        }
    }

    private void openColorPicker(boolean background) {
        this.minecraft.setScreen(new ColorPickerScreen(this, this.draft, background));
    }

    public void onColorPicked(boolean background) {
        if (background) {
            if (this.bgColorField != null) {
                this.bgColorField.setValue(hex(this.draft.bgColor));
            }
        } else if (this.colorField != null) {
            this.colorField.setValue(hex(this.draft.color));
        }
    }

    private void capture() {
        if (this.textArea != null) {
            this.draft.text = this.textArea.getValue();
        }
        if (this.xField != null) {
            Double value = parseDouble(this.xField.getValue());
            if (value == null) {
                this.parseFailed = true;
            } else {
                this.draft.x = value;
            }
        }
        if (this.yField != null) {
            Double value = parseDouble(this.yField.getValue());
            if (value == null) {
                this.parseFailed = true;
            } else {
                this.draft.y = value;
            }
        }
        if (this.zField != null) {
            Double value = parseDouble(this.zField.getValue());
            if (value == null) {
                this.parseFailed = true;
            } else {
                this.draft.z = value;
            }
        }
        if (this.viewDistanceField != null) {
            try {
                this.draft.viewDistance = Integer.parseInt(this.viewDistanceField.getValue().trim());
            } catch (NumberFormatException exception) {
                this.parseFailed = true;
            }
        }
        captureNumber(this.sizeField, HologramConstants.MIN_SIZE, HologramConstants.MAX_SIZE);
        captureNumber(this.brightnessField, HologramConstants.MIN_BRIGHTNESS, HologramConstants.MAX_BRIGHTNESS);
        captureNumber(this.opacityField, 0.0D, 1.0D);
        captureNumber(this.bgOpacityField, 0.0D, 1.0D);
        captureNumber(this.followRangeField, HologramConstants.MIN_FOLLOW_RANGE,
                HologramConstants.MAX_FOLLOW_RANGE);
        captureNumber(this.animationDurationField, HologramConstants.MIN_ANIMATION_DURATION,
                HologramConstants.MAX_ANIMATION_DURATION);
        if (!this.draft.follow) {
            captureNumber(this.yawField, -180.0D, 180.0D);
            captureNumber(this.pitchField, -90.0D, 90.0D);
        }
        if (this.colorField != null) {
            Integer color = parseColor(this.colorField.getValue());
            if (color == null) {
                this.parseFailed = true;
            } else {
                this.draft.color = color;
                this.colorField.setValue(hex(color));
            }
        }
        if (this.bgColorField != null) {
            Integer color = parseColor(this.bgColorField.getValue());
            if (color == null) {
                this.parseFailed = true;
            } else {
                this.draft.bgColor = color;
                this.bgColorField.setValue(hex(color));
            }
        }
        if (this.fontField != null) {
            this.draft.font = this.fontField.getValue().trim();
        }
    }

    private void captureNumber(EditBox field, double min, double max) {
        if (field == null) {
            return;
        }
        Double value = parseDouble(field.getValue());
        if (value == null) {
            this.parseFailed = true;
            return;
        }
        double clamped = Mth.clamp(value, min, max);
        setDraftNumber(field, clamped);
        field.setValue(format(clamped));
    }

    private void setDraftNumber(EditBox field, double value) {
        if (field == this.sizeField) {
            this.draft.size = (float) value;
        } else if (field == this.brightnessField) {
            this.draft.brightness = (float) value;
        } else if (field == this.opacityField) {
            this.draft.opacity = (float) value;
        } else if (field == this.bgOpacityField) {
            this.draft.bgOpacity = (float) value;
        } else if (field == this.yawField) {
            this.draft.yaw = (float) value;
        } else if (field == this.pitchField) {
            this.draft.pitch = (float) value;
        } else if (field == this.followRangeField) {
            this.draft.followRange = (float) value;
        } else if (field == this.animationDurationField) {
            this.draft.animationDuration = (float) value;
        }
    }

    private void applyNumber(EditBox field, double min, double max, ValueSlider slider, DoubleConsumer setter) {
        Double parsed = parseDouble(field.getValue());
        if (parsed == null) {
            field.setTextColor(0xFF5555);
            return;
        }
        double value = Mth.clamp(parsed, min, max);
        setter.accept(value);
        if (slider != null) {
            slider.setRealValue(value);
        }
        field.setValue(format(value));
        field.setTextColor(0xE0E0E0);
    }

    private static void syncNumber(EditBox field, double value) {
        if (field != null && !field.isFocused()) {
            field.setValue(format(value));
            field.setTextColor(0xE0E0E0);
        }
    }

    private void save() {
        if (this.saving) {
            return;
        }
        this.parseFailed = false;
        capture();
        if (this.parseFailed) {
            setStatus(Component.translatable("holotext.error.bad_input"), true);
            return;
        }
        this.draft.clamp();
        Component validation = this.draft.validate();
        if (validation != null) {
            setStatus(validation, true);
            return;
        }
        if (!fontExists(this.draft.font)) {
            setStatus(Component.translatable("holotext.error.missing_font", this.draft.font), true);
            return;
        }
        this.saving = true;
        ClientHolograms.setPendingResult(result -> {
            this.saving = false;
            if (result.success()) {
                this.minecraft.setScreen(null);
            } else {
                setStatus(result.message(), true);
            }
        });
        if (this.creating) {
            ModNetwork.CHANNEL.sendToServer(new CreateHologramPacket(this.draft));
        } else {
            ModNetwork.CHANNEL.sendToServer(new UpdateHologramPacket(this.draft));
        }
    }

    private void confirmDelete() {
        if (this.draft.id == null) {
            return;
        }
        this.minecraft.setScreen(new ConfirmScreen(confirmed -> {
            if (!confirmed) {
                this.minecraft.setScreen(this);
                return;
            }
            ClientHolograms.setPendingResult(result -> {
                if (result.success()) {
                    this.minecraft.setScreen(null);
                } else {
                    this.minecraft.setScreen(this);
                    setStatus(result.message(), true);
                }
            });
            ModNetwork.CHANNEL.sendToServer(new DeleteHologramPacket(this.draft.id));
        }, Component.translatable("holotext.gui.delete"), Component.translatable("holotext.gui.delete_confirm")));
    }

    private boolean fontExists(String font) {
        ResourceLocation id = ResourceLocation.tryParse(font == null ? "" : font);
        if (id == null) {
            return false;
        }
        ResourceLocation file = new ResourceLocation(id.getNamespace(), "font/" + id.getPath() + ".json");
        return this.minecraft.getResourceManager().getResource(file).isPresent();
    }

    private void setStatus(Component message, boolean error) {
        this.status = message;
        this.statusError = error;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, 6, 0xFFFFFF);
        if (this.getFocused() == this.textArea && this.textArea != null) {
            ImeCompat.caret(this.textArea.getX() + 4, this.textArea.getY() + 4);
        }

        int contentWidth = this.contentWidth();
        int left = this.left();
        int footerY = this.footerY();
        if (this.tab == 0) {
            int textTop = 46;
            int textHeight = Math.max(40, Math.min(110, footerY - textTop - 108));
            int fieldY = textTop + textHeight + 18;
            int gap = 6;
            int fieldWidth = (contentWidth - gap * 3) / 4;
            int labelY = fieldY - 10;
            graphics.drawString(this.font, Component.translatable("holotext.gui.x"), left, labelY, 0xA0A0A0, false);
            graphics.drawString(this.font, Component.translatable("holotext.gui.y"), left + fieldWidth + gap,
                    labelY, 0xA0A0A0, false);
            graphics.drawString(this.font, Component.translatable("holotext.gui.z"),
                    left + 2 * (fieldWidth + gap), labelY, 0xA0A0A0, false);
            graphics.drawString(this.font, Component.translatable("holotext.gui.view_distance"),
                    left + 3 * (fieldWidth + gap), labelY, 0xA0A0A0, false);
        } else if (this.tab == 1) {
            int colWidth = (contentWidth - 8) / 2;
            int colorY = 46 + 78;
            int fontY = colorY + 32;
            graphics.drawString(this.font, Component.translatable("holotext.gui.text_color"), left, colorY - 10,
                    0xA0A0A0, false);
            graphics.drawString(this.font, Component.translatable("holotext.gui.bg_color"), left + colWidth + 8,
                    colorY - 10, 0xA0A0A0, false);
            graphics.drawString(this.font, Component.translatable("holotext.gui.font"), left, fontY - 10,
                    0xA0A0A0, false);
            graphics.drawString(this.font, Component.translatable("holotext.gui.orientation_hint"), left,
                    this.orientationHintY, 0x808080, false);
            drawColorButton(graphics, this.textColorButton, this.draft.color, this.draft.rainbowText);
            drawColorButton(graphics, this.bgColorButton, this.draft.bgColor, this.draft.rainbowBg);
        } else if (this.tab == 2) {
            graphics.drawString(this.font, Component.translatable("holotext.gui.animation_hint"), left, footerY - 36,
                    0x808080, false);
        } else {
            renderPreview(graphics);
        }

        if (!this.status.getString().isEmpty()) {
            graphics.drawCenteredString(this.font, this.status, this.width / 2, footerY - 10,
                    this.statusError ? 0xFF5555 : 0x55FF55);
        }
    }

    private void drawColorButton(GuiGraphics graphics, Button button, int color, boolean rainbow) {
        if (button == null) {
            return;
        }
        int rgb = rainbow ? HologramColors.rainbow(System.currentTimeMillis(), 0.0F, 1.0F) : color;
        graphics.fill(button.getX() + 2, button.getY() + 2, button.getX() + button.getWidth() - 2,
                button.getY() + button.getHeight() - 2, 0xFF000000 | (rgb & 0xFFFFFF));
        graphics.renderOutline(button.getX(), button.getY(), button.getWidth(), button.getHeight(), 0xFFFFFFFF);
    }

    private void renderPreview(GuiGraphics graphics) {
        int left = this.left();
        int contentWidth = this.contentWidth();
        int footerY = this.footerY();
        int boxTop = 46;
        int boxBottom = footerY - 22;
        int boxWidth = contentWidth - 8;
        int boxHeight = boxBottom - boxTop;
        int boxLeft = left + 4;
        graphics.fill(boxLeft, boxTop, boxLeft + boxWidth, boxBottom, 0xAA000000);
        HologramLayout layout = HologramLayout.of(this.font, this.draft.text, this.draft);
        if (layout.width() <= 0.0F) {
            graphics.drawCenteredString(this.font, Component.translatable("holotext.gui.text_hint"),
                    this.width / 2, boxTop + boxHeight / 2, 0x808080);
            return;
        }
        float scale = Math.min(1.0F, Math.min((boxWidth - 16.0F) / Math.max(1.0F, layout.width()),
                (boxHeight - 16.0F) / Math.max(1.0F, layout.height())));
        int alpha = Mth.clamp((int) (this.draft.opacity * 255.0F), 0, 255);
        long now = System.currentTimeMillis();
        int color = (alpha << 24) | (this.draft.rainbowText
                ? HologramColors.rainbow(now, 0.0F, this.draft.brightness)
                : HologramColors.brighten(this.draft.color, this.draft.brightness));
        float textHeight = layout.height() * scale;
        float startY = boxTop + (boxHeight - textHeight) / 2.0F;
        int bgAlpha = Mth.clamp((int) (this.draft.bgOpacity * 255.0F), 0, 255);
        if (bgAlpha > 0) {
            int bgRgb = this.draft.rainbowBg ? HologramColors.rainbow(now, 0.0F, 1.0F) : this.draft.bgColor;
            int bg = (bgAlpha << 24) | (bgRgb & 0xFFFFFF);
            int halfWidth = (int) (layout.width() * scale / 2.0F) + 4;
            graphics.fill(this.width / 2 - halfWidth, (int) startY - 4, this.width / 2 + halfWidth,
                    (int) (startY + textHeight) + 4, bg);
        }
        graphics.pose().pushPose();
        graphics.pose().translate(this.width / 2, startY, 0.0F);
        graphics.pose().scale(scale, scale, 1.0F);
        for (int i = 0; i < layout.lines().size(); i++) {
            HologramLayout.Line line = layout.lines().get(i);
            if (line.text().isEmpty()) {
                continue;
            }
            if (this.draft.rainbowText) {
                int x = Math.round(-line.width() / 2.0F);
                for (int offset = 0; offset < line.text().length();) {
                    int codePoint = line.text().codePointAt(offset);
                    String glyphText = new String(Character.toChars(codePoint));
                    Component glyph = Component.literal(glyphText).withStyle(line.component().getStyle());
                    int rgb = HologramColors.rainbow(now, i * 0.07F + offset * 0.045F, this.draft.brightness);
                    graphics.drawString(this.font, glyph, x, i * 9, (alpha << 24) | rgb, false);
                    x += this.font.width(glyph);
                    offset += Character.charCount(codePoint);
                }
            } else {
                graphics.drawString(this.font, line.component(), (int) (-line.width() / 2.0F), i * 9, color, false);
            }
        }
        graphics.pose().popPose();
    }

    @Override
    public void renderBackground(GuiGraphics graphics) {
        graphics.fill(0, 0, this.width, this.height, 0xE6000000);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void setFocused(GuiEventListener listener) {
        GuiEventListener old = this.getFocused();
        if (old != null && old != listener) {
            Runnable commit = this.fieldCommits.get(old);
            if (commit != null) {
                commit.run();
            }
        }
        if (this.textArea != null && old == this.textArea && listener != this.textArea) {
            ImeCompat.close(this.textArea);
        }
        super.setFocused(listener);
        if (this.textArea != null && listener == this.textArea && old != this.textArea) {
            ImeCompat.open(this.textArea, this.textArea.getX() + 4, this.textArea.getY() + 4);
        }
    }

    @Override
    public void removed() {
        if (this.textArea != null) {
            ImeCompat.close(this.textArea);
        }
        super.removed();
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if ((keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER)
                && this.getFocused() instanceof EditBox box) {
            Runnable commit = this.fieldCommits.get(box);
            if (commit != null) {
                commit.run();
                return true;
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private Component followLabel() {
        return Component.translatable("holotext.gui.follow",
                Component.translatable(this.draft.follow ? "holotext.on" : "holotext.off"));
    }

    private Component animationLabel(boolean entrance) {
        HologramAnimation animation = entrance ? this.draft.animation : this.draft.animationOut;
        return Component.translatable(entrance ? "holotext.gui.animation_in" : "holotext.gui.animation_out",
                Component.translatable("holotext.animation." + animation.getSerializedName()));
    }

    private static String format(double value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }

    private static String hex(int color) {
        return String.format(Locale.ROOT, "%06X", color & 0xFFFFFF);
    }

    private static Double parseDouble(String value) {
        try {
            double parsed = Double.parseDouble(value.trim());
            return Double.isFinite(parsed) ? parsed : null;
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    private static Integer parseColor(String value) {
        if (value == null) {
            return null;
        }
        String normalized = value.trim();
        if (normalized.startsWith("#")) {
            normalized = normalized.substring(1);
        }
        if (normalized.length() != 6) {
            return null;
        }
        try {
            return Integer.parseInt(normalized, 16) & 0xFFFFFF;
        } catch (NumberFormatException exception) {
            return null;
        }
    }
}
