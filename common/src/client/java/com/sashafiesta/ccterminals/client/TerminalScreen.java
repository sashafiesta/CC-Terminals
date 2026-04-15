package com.sashafiesta.ccterminals.client;

import com.sashafiesta.ccterminals.CCTerminals;
import com.sashafiesta.ccterminals.TerminalMenu;
import dan200.computercraft.client.gui.ClientComputerActions;
import dan200.computercraft.client.gui.GuiSprites;
import dan200.computercraft.client.gui.widgets.TerminalWidget;
import dan200.computercraft.core.input.UserComputerInput;
import dan200.computercraft.shared.computer.core.ComputerFamily;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.jspecify.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import static dan200.computercraft.client.render.ComputerBorderRenderer.BORDER;

/**
 * GUI screen for terminal blocks. Renders a TerminalWidget with a border.
 */
public class TerminalScreen extends AbstractContainerScreen<TerminalMenu> {
    private @Nullable TerminalWidget terminal;
    private final ComputerFamily family;

    public TerminalScreen(TerminalMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.family = menu.isColour() ? ComputerFamily.ADVANCED : ComputerFamily.NORMAL;

        var term = menu.getTerminal();
        imageWidth = TerminalWidget.getWidth(term.getWidth()) + BORDER * 2;
        imageHeight = TerminalWidget.getHeight(term.getHeight()) + BORDER * 2;
    }

    @Override
    protected void init() {
        super.init();

        var terminalData = menu.getTerminal();
        var input = menu.isColour()
            ? new TerminalInputHandler(menu.containerId)
            : new KeyboardOnlyInputHandler(menu.containerId);
        var userInput = new UserComputerInput(input, terminalData);
        var actions = new ClientComputerActions(menu);

        terminal = addRenderableWidget(new TerminalWidget(
            terminalData, userInput, actions,
            leftPos + BORDER, topPos + BORDER
        ));
        setFocused(terminal);
    }

    @Override
    public void containerTick() {
        super.containerTick();
        if (terminal != null) terminal.update();
    }

    @Override
    public boolean keyPressed(int key, int scancode, int modifiers) {
        if (key == GLFW.GLFW_KEY_TAB && getFocused() != null && getFocused() == terminal) {
            return getFocused().keyPressed(key, scancode, modifiers);
        }
        return super.keyPressed(key, scancode, modifiers);
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        setDragging(false);
        var child = getChildAt(x, y);
        if (child.isPresent() && child.get().mouseReleased(x, y, button)) return true;
        return super.mouseReleased(x, y, button);
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double deltaX, double deltaY) {
        return (getFocused() != null && getFocused().mouseDragged(x, y, button, deltaX, deltaY))
            || super.mouseDragged(x, y, button, deltaX, deltaY);
    }

    @Override
    public void setFocused(@Nullable GuiEventListener listener) {
        if (listener != getFocused()) super.setFocused(listener);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        super.render(graphics, mouseX, mouseY, partialTicks);
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTicks, int mouseX, int mouseY) {
        if (terminal == null) return;
        var textures = GuiSprites.getComputerTextures(family);
        graphics.blitSprite(
            textures.border(),
            terminal.getX() - BORDER, terminal.getY() - BORDER,
            terminal.getWidth() + BORDER * 2, terminal.getHeight() + BORDER * 2
        );
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
}
}
