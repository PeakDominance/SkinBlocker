package me.peakdominance.skinblocker;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import com.terraformersmc.modmenu.gui.widget.ModMenuButtonWidget;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;

import java.awt.*;
import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

public class ModMenuIntegration implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return (ConfigScreenFactory<Screen>) screen -> new SettingsScreen(Minecraft.getInstance().gui.screen());
    }
}

class SettingsScreen extends Screen {
    public Screen parent;

    protected SettingsScreen(Screen parent) {
        super(Component.literal("Skinblocker settings"));
        this.parent = parent;
    }

    String expandedList = "";
    int positionY;
    boolean madeChanges = false;

    int BUTTON_WIDTH = 20;
    int BUTTON_HEIGHT = 20;
    int TEXT_HEIGHT = 15;
    int MARGIN = 5;

    @Override
    public void onClose() {
        if (madeChanges) SkinBlocker.loadConfig();
        this.minecraft.gui.setScreen(null);
    }

    @Override
    protected void init() {
        positionY = 35;
        Button backButton = ModMenuButtonWidget.builder(Component.literal("<- Back"), button -> {
                    if (madeChanges) SkinBlocker.loadConfig();
                    Minecraft.getInstance().gui.setScreen(this.parent);
                })
                .bounds(10, 10, 45, 20)
                .build();
        Button saveButton = ModMenuButtonWidget.builder(Component.literal("Save"), button -> {
                    try {
                        if (madeChanges) {
                            Files.writeString(SkinBlocker.configFilePath, SkinBlocker.generateConfigObject(SkinBlocker.blockedSkinTextures, SkinBlocker.blockedSkinUuids, SkinBlocker.blockedUsernames).toString());
                            madeChanges = false;
                            addRenderableWidget(new Text("Successfully saved!", false, false, 15, 65, -1, 15));
                        } else {
                            addRenderableWidget(new Text("No changes were made.", false, false, 15, 65, -1, 15));
                        }
                    } catch (IOException e) {
                        throw new Error(e);
                    }
                })
                .bounds(10, 35, 45, 20)
                .tooltip(Tooltip.create(Component.literal("Save changes")))
                .build();
        addRenderableWidget(backButton);
        addRenderableWidget(saveButton);

        String[] listsTitles = new String[]{
                "skin textures",
                "skins by UUIDs",
                "usernames"
        };
        for (String listTitle : listsTitles) {
            MutableComponent titleArrow = expandedList.equals(listTitle) ? Component.literal(" ▼ ") : Component.literal(" ▶ ");
            Button listButton = ModMenuButtonWidget.builder(titleArrow.append(Component.literal(String.format("Blocked %s", listTitle))), button -> {
                        if (button.getMessage().getString().startsWith(" ▶ ")) {
                            expandedList = listTitle;
                        } else {
                            expandedList = "";
                        }

                        this.rebuildWidgets();
                    })
                    .bounds(width / 2 - width / 4, positionY, width / 2, BUTTON_HEIGHT)
                    .tooltip(Tooltip.create(Component.literal("Click to expand")))
                    .build();

            positionY += listButton.getHeight()+MARGIN;
            if (expandedList.equals(listTitle)) {
                List<String> blockedItems = switch (listTitle) {
                    case "skin textures" -> SkinBlocker.blockedSkinTextures;
                    case "skins by UUIDs" -> SkinBlocker.blockedSkinUuids;
                    case "usernames" -> SkinBlocker.blockedUsernames;
                    default -> null;
                };

                if (blockedItems != null && minecraft != null) {
                    EditBox editBox = new EditBox(minecraft.font, width / 2 - width / 6-5, positionY, width / 3, 20, Component.literal("Enter"));
                    Button addButton = ModMenuButtonWidget.builder(Component.literal("+").withStyle(ChatFormatting.GREEN), button -> {
                                if (editBox.getValue().isBlank()) return;
                                madeChanges = true;
                                blockedItems.addLast(editBox.getValue().trim());
                                this.rebuildWidgets();
                            })
                            .bounds(width / 2 + width / 6, positionY, BUTTON_WIDTH, BUTTON_HEIGHT)
                            .tooltip(Tooltip.create(Component.literal("Add")))
                            .build();
                    editBox.setFocused(true);
                    editBox.setMaxLength(256);
                    editBox.setResponder((value) -> {
                        addButton.setTooltip(Tooltip.create(Component.literal(String.format("Add %s", value))));
                    });
                    addRenderableWidget(editBox);
                    addRenderableWidget(addButton);
                    positionY += editBox.getHeight()+MARGIN;

                    ScrollArea scrollArea = new ScrollArea(width / 2 - width / 4, positionY, width / 2, 0);
                    positionY += MARGIN*2;

                    listButton.setMessage(Component.literal(String.format(" ▼ Blocked %s (%d)", listTitle, blockedItems.size())));
                    if (!blockedItems.isEmpty()) {
                        for (String item : blockedItems.reversed()) {
                            Button deleteButton = ModMenuButtonWidget.builder(Component.literal("X").withStyle(ChatFormatting.RED), button -> {
                                        madeChanges = true;
                                        blockedItems.remove(item);
                                        this.rebuildWidgets();
                                    })
                                    .bounds(width / 2 + width / 6, positionY / 2, BUTTON_WIDTH, BUTTON_HEIGHT)
                                    .tooltip(Tooltip.create(Component.literal(String.format("Delete %s", item))))
                                    .build();
                            Text text = new Text(item, false, listTitle.equals("usernames"), width / 2 - width / 6, positionY, width / 3-5, TEXT_HEIGHT);

                            scrollArea.children.add(text);
                            scrollArea.buttons.add(deleteButton);
                            positionY += text.getHeight()+MARGIN*2;
                        }
                    } else {
                        Text text = new Text("Nothing there", true, false, width / 2 - width / 6, positionY, width / 3, TEXT_HEIGHT);
                        scrollArea.children.add(text);
                        positionY += text.getHeight()+MARGIN*2;
                    }
                    int lastChildY = scrollArea.children.getLast().getY() - 35;
                    scrollArea.setHeight(lastChildY - scrollArea.getY() <= 200 ? (lastChildY - scrollArea.getY()) + 55 : scrollArea.getY() + 200);
                    addRenderableWidget(scrollArea);
                }
            }
            addRenderableWidget(listButton);
        }
    }
}

class ScrollArea extends AbstractScrollArea {
    private static final Identifier SCROLLER_SPRITE = Identifier.withDefaultNamespace("widget/scroller");
    public List<Text> children;
    public List<Button> buttons;

    public ScrollArea(int x, int y, int width, int height) {
        super(x, y, width, height, Component.empty(), ScrollbarSettings.NO_SCROLL);
        this.children = new ArrayList<>();
        this.buttons = new ArrayList<>();
    }

    @Override
    protected int contentHeight() {
        return this.children.getLast().originalY + 20 - this.getY();
    }

    @Override
    protected double scrollRate() {
        return 24;
    }

    @Override
    protected void extractScrollbar(final GuiGraphicsExtractor guiGraphics, final int mouseX, final int mouseY) {
        if (this.visible) {
            int i = this.scrollBarX();
            int j = this.scrollerHeight();
            int k = this.scrollBarY();
            guiGraphics.blitSprite(RenderPipelines.GUI_TEXTURED, SCROLLER_SPRITE, i, k, 6, j);

        }
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        context.enableScissor(getX(), getY(), getX() + getWidth(), getY() + getHeight());
        context.fill(getX(), getY(), getX() + getWidth(), getHeight(), new Color((float) 0.0, (float) 0.0, (float) 0.0, (float) 0.08).getRGB());
        context.outline(getX(), getY(), getWidth(), getHeight(), new Color((float) 1, (float) 1, (float) 1, (float) 0.5).getRGB());

        for (Text child : children) {
            child.setY((int) (child.originalY - this.scrollAmount()));
            child.extractWidgetRenderState(context, mouseX, mouseY, delta);

            if (!buttons.isEmpty()) {
                Button childButton = buttons.get(children.indexOf(child));
                if (childButton != null) {
                    childButton.setY(child.getY() - 5);
                    childButton.extractRenderState(context, mouseX, mouseY, delta);
                }
            }
        }
        this.extractScrollbar(context, mouseX, mouseY);
        context.disableScissor();
    }

    @Override
//    public boolean mouseClicked(double d, double e, int i) {
    public boolean mouseClicked(final MouseButtonEvent event, final boolean doubleClick) {
        if (this.active && this.visible) {
            boolean bl = this.isMouseOver(event.x(), event.y());
            if (bl) {
                if (isValidClickButton(event.buttonInfo())) { // checks if left click
                    for (Button button : buttons) {
                        button.mouseClicked(event, false);
                    }
                } else if (event.input() == 3) { // right click
                    for (Text text : children) {
                        text.mouseClicked(event, false);
                    }
                }
                this.onClick(event, false);
                return true;
            }
        }
        return false;
    }

    @Override
    public void onClick(final MouseButtonEvent event, final boolean doubleClick) {
        this.updateScrolling(event);
    }

    @Override protected void updateWidgetNarration(NarrationElementOutput narrationElementOutput) {}
}

class Text extends AbstractWidget {
    public String text;
    public boolean centered;
    public boolean censored;
    public int originalY;

    public Text(String text, boolean centered, boolean censored, int x, int y, int width, int height) {
        super(x, y, width, height, Component.empty());
        this.text = text;
        this.centered = centered;
        this.censored = censored;
        originalY = y;
        this.width = width == -1 ? Minecraft.getInstance().font.width(text) + 5 : width;
    }

    @Override
    public boolean mouseClicked(final MouseButtonEvent event, final boolean doubleClick) {
        if (this.active && this.visible) {
            boolean bl = this.isMouseOver(event.x(), event.y());
            if (bl && text.matches("https?:\\/\\/\\w+\\.?\\w+\\.\\w+\\/(?:\\w+(?:\\/\\w+)?)")) {
                this.playDownSound(Minecraft.getInstance().getSoundManager());
                ConfirmLinkScreen.confirmLinkNow(Minecraft.getInstance().gui.screen(), URI.create(text));
                return true;
            } else if (bl && !text.matches("https?:\\/\\/\\w+\\.?\\w+\\.\\w+\\/(?:\\w+(?:\\/\\w+)?)")) {
                this.playDownSound(Minecraft.getInstance().getSoundManager());
                Minecraft.getInstance().keyboardHandler.setClipboard(text);
                return true;
            }
        }
        return false;
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        context.fill(getX() - 5, getY() - 5, getX() + getWidth(), getY() + getHeight(), new Color((float) 0.0, (float) 0.0, (float) 0.0, (float) 0.08).getRGB());
        context.outline(getX() - 5, getY() - 5, getWidth() + 5, getHeight() + 5, new Color((float) 1, (float) 1, (float) 1, (float) 0.5).getRGB());

        if (this.centered) {
            context.centeredText(
                    Minecraft.getInstance().font,
                    Component.literal(this.text).withStyle(ChatFormatting.WHITE),
                    context.guiWidth() / 2,
                    this.getY(),
                    0xFFFFFFFF
            );
        } else {
            if (this.censored) {
                this.renderScrollingString(
                        context,
                        isMouseOver(mouseX, mouseY) ? this.text : this.text.replaceAll(".", "#"),
                        this.getX(),
                        this.getY(),
                        this.getWidth() - 5
                );
            } else {
                this.renderScrollingString(
                        context,
                        this.text,
                        this.getX(),
                        this.getY(),
                        this.getWidth() - 5
                );
            }
        }
    }

    public void renderScrollingString(GuiGraphicsExtractor context, String text, int x, int y, int width) {
        int textWidth = Minecraft.getInstance().font.width(text);
        if (textWidth > width) {
            double time = (Util.getMillis() / 1000.0F) + 8;
            double r = (textWidth - width);
            double f = Math.sin((Math.PI / 2D) * Math.cos((Math.PI * 2D) * time / 25)) / (double) 2.0F + (double) 0.5F;
            context.enableScissor(x, y, x + width, y + this.getHeight());
            context.text(Minecraft.getInstance().font, Component.literal(text).withStyle(ChatFormatting.WHITE), x - (int) (f * r), y, 0xFFFFFFFF);
            context.disableScissor();
        } else context.text(Minecraft.getInstance().font, Component.literal(text).withStyle(ChatFormatting.WHITE), x, y, 0xFFFFFFFF);
    }

    @Override protected void updateWidgetNarration(NarrationElementOutput narrationElementOutput) {}
}

