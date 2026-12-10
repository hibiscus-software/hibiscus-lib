/*
 * Copyright (C), 2026 Hibiscus Software. Some rights reserved. This work is
 * licensed under the terms of the MIT license which can be found in the
 * root directory of this project.
 */

package software.hibiscus.hibiscuslib.client.gui.widget;

import java.util.function.Consumer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.Component;
import software.hibiscus.hibiscuslib.client.gui.HibiscusTheme;
//? if >=26.4 {
/*import java.nio.FloatBuffer;
import org.lwjgl.sdl.SDLMouse;
*///?}

// Base for the themed buttons: draws the theme's button background for its state (normal, hover/focus, pressed,
// disabled), and runs its action on click, Enter or Space.
public abstract class HibiscusButton extends AbstractButton {
    private final Consumer<HibiscusButton> onPress;
    private Component label;

    protected HibiscusButton(int x, int y, int width, int height, Component message, Consumer<HibiscusButton> onPress) {
        super(x, y, width, height, message);
        this.onPress = onPress;
        this.label = message;
    }

    @Override
    public void setMessage(Component message) {
        super.setMessage(message);
        this.label = message;
    }

    // The label as given, to draw in the theme's colours. (getMessage() is vanilla's, which turns grey while inactive.)
    protected Component label() {
        return label;
    }

    @SuppressWarnings("unchecked")
    public <T extends HibiscusButton> T withTooltip(Component tooltip) {
        setTooltip(Tooltip.create(tooltip));
        return (T) this;
    }

    @Override
    public void onPress(InputWithModifiers input) {
        onPress.accept(this);
    }

    protected static HibiscusTheme theme() {
        return HibiscusTheme.current();
    }

    protected static Font font() {
        return Minecraft.getInstance().font;
    }

    //? if >=26.4 {
    /*// 26.4 reads the mouse and partial tick from graphics; they're passed on here, so subclasses override the same
    // extractContents on every Minecraft version.
    @Override
    protected final void extractContents(GuiGraphicsExtractor graphics) {
        extractContents(graphics, graphics.mouseX(), graphics.mouseY(), graphics.partialTicks());
    }

    protected abstract void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a);
    *///?}

    // Held down: hovered while the left mouse button is down.
    protected boolean isPressed() {
        //? if >=26.4 {
        /*return isHovered() && (SDLMouse.SDL_GetMouseState((FloatBuffer) null, null) & SDLMouse.SDL_BUTTON_LMASK) != 0;
        *///?} else {
        return isHovered() && Minecraft.getInstance().mouseHandler.isLeftPressed();
        //?}
    }

    protected void extractBackground(GuiGraphicsExtractor graphics) {
        theme().button(graphics, getX(), getY(), getWidth(), getHeight(), active, isHighlighted(), isPressed());
    }

    //? if <26.4 {
    // Hovered or focused, under 26.4's name for it, so subclasses use one name on every Minecraft version.
    public boolean isHighlighted() {
        return isHoveredOrFocused();
    }
    //?}

    protected int labelColor() {
        return active ? theme().text() : theme().color(HibiscusTheme.TEXT_DISABLED);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }
}
