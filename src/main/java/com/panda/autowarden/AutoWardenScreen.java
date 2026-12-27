package com.panda.autowarden;

import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

public class AutoWardenScreen extends Screen {
    private final Screen parent;
    private TextFieldWidget tpNameField;
    private TextFieldWidget homeNameField;
    private TextFieldWidget chestsField;
    private TextFieldWidget eatField;
    private ButtonWidget recStatusBtn;

    public AutoWardenScreen(Screen parent) {
        super(Text.literal("AutoWarden"));
        this.parent = parent;
    }

    private String tr(String ru, String en) {
        return Config.get().isRu() ? ru : en;
    }

    private void rebuild() {
        this.clearChildren();
        this.init();
    }

    @Override
    protected void init() {
        Config cfg = Config.get();
        int cx = this.width / 2;
        int y = this.height / 4;

        this.addDrawableChild(ButtonWidget.builder(
            Text.literal(tr("Язык: RU", "Lang: EN")),
            b -> { cfg.toggleLang(); cfg.save(); this.rebuild(); }
        ).dimensions(this.width - 90, 10, 80, 20).build());

        this.addDrawableChild(ButtonWidget.builder(
            Text.literal("AutoWarden: " + (cfg.autoWarden ? "ON" : "OFF")),
            b -> { cfg.autoWarden = !cfg.autoWarden; cfg.save(); b.setMessage(Text.literal("AutoWarden: " + (cfg.autoWarden ? "ON" : "OFF"))); }
        ).dimensions(cx - 100, y, 200, 20).build());

        this.addDrawableChild(ButtonWidget.builder(
            Text.literal(tr("Тренер походки: ", "Walk Trainer: ") + (cfg.walkTrainer ? "ON" : "OFF")),
            b -> { cfg.walkTrainer = !cfg.walkTrainer; if (cfg.walkTrainer) WalkTrainer.startPlayback(); else WalkTrainer.stopPlayback(); cfg.save(); b.setMessage(Text.literal(tr("Тренер походки: ", "Walk Trainer: ") + (cfg.walkTrainer ? "ON" : "OFF"))); }
        ).dimensions(cx - 100, y + 24, 200, 20).build());

        this.addDrawableChild(ButtonWidget.builder(
            Text.literal(tr("Записать походку", "Record Walk")),
            b -> WalkTrainer.startRecording()
        ).dimensions(cx - 100, y + 48, 63, 20).build());

        this.addDrawableChild(ButtonWidget.builder(
            Text.literal(tr("Пауза", "Pause")),
            b -> WalkTrainer.pauseRecording()
        ).dimensions(cx - 33, y + 48, 63, 20).build());

        this.addDrawableChild(ButtonWidget.builder(
            Text.literal(tr("Стоп", "Stop")),
            b -> WalkTrainer.stopRecording()
        ).dimensions(cx + 34, y + 48, 63, 20).build());

        recStatusBtn = ButtonWidget.builder(
            Text.literal(tr("Статус: ", "Status: ") + WalkTrainer.getStatus()),
            b -> {}
        ).dimensions(cx - 100, y + 72, 200, 20).build();
        this.addDrawableChild(recStatusBtn);

        this.addDrawableChild(ButtonWidget.builder(
            Text.literal(tr("Авто еда: ", "Auto Eat: ") + (cfg.autoEat ? "ON" : "OFF")),
            b -> { cfg.autoEat = !cfg.autoEat; cfg.save(); b.setMessage(Text.literal(tr("Авто еда: ", "Auto Eat: ") + (cfg.autoEat ? "ON" : "OFF"))); }
        ).dimensions(cx - 100, y + 96, 95, 20).build());

        this.addDrawableChild(ButtonWidget.builder(
            Text.literal(tr("Авто невидимость: ", "Auto Invis: ") + (cfg.autoInvisibility ? "ON" : "OFF")),
            b -> { cfg.autoInvisibility = !cfg.autoInvisibility; cfg.save(); b.setMessage(Text.literal(tr("Авто невидимость: ", "Auto Invis: ") + (cfg.autoInvisibility ? "ON" : "OFF"))); }
        ).dimensions(cx + 5, y + 96, 95, 20).build());

        this.addDrawableChild(ButtonWidget.builder(
            Text.literal(tr("Сброс лута: ", "Auto Dump: ") + (cfg.autoDump ? "ON" : "OFF")),
            b -> { cfg.autoDump = !cfg.autoDump; cfg.save(); b.setMessage(Text.literal(tr("Сброс лута: ", "Auto Dump: ") + (cfg.autoDump ? "ON" : "OFF"))); }
        ).dimensions(cx - 100, y + 120, 95, 20).build());

        this.addDrawableChild(ButtonWidget.builder(
            Text.literal(tr("Команда ТП: ", "TP Cmd: ") + cfg.tpCommand),
            b -> {
                if (cfg.tpCommand.equals("clan home")) cfg.tpCommand = "warp";
                else if (cfg.tpCommand.equals("warp")) cfg.tpCommand = "home";
                else cfg.tpCommand = "clan home";
                cfg.save();
                b.setMessage(Text.literal(tr("Команда ТП: ", "TP Cmd: ") + cfg.tpCommand));
            }
        ).dimensions(cx + 5, y + 120, 95, 20).build());

        this.tpNameField = new TextFieldWidget(this.textRenderer, cx - 100, y + 144, 200, 20, Text.literal("TP Name"));
        this.tpNameField.setText(cfg.tpName);
        this.addDrawableChild(this.tpNameField);

        this.homeNameField = new TextFieldWidget(this.textRenderer, cx - 100, y + 168, 200, 20, Text.literal("Home Name"));
        this.homeNameField.setText(cfg.homeName);
        this.addDrawableChild(this.homeNameField);

        this.chestsField = new TextFieldWidget(this.textRenderer, cx - 100, y + 192, 95, 20, Text.literal("Chests"));
        this.chestsField.setText(String.valueOf(cfg.chestsBeforeReturn));
        this.addDrawableChild(this.chestsField);

        this.eatField = new TextFieldWidget(this.textRenderer, cx + 5, y + 192, 95, 20, Text.literal("Eat"));
        this.eatField.setText(String.valueOf(cfg.eatThreshold));
        this.addDrawableChild(this.eatField);

        this.addDrawableChild(ButtonWidget.builder(
            Text.literal(tr("Сохранить и закрыть", "Save & Close")),
            b -> {
                cfg.tpName = this.tpNameField.getText();
                cfg.homeName = this.homeNameField.getText();
                try { cfg.chestsBeforeReturn = Integer.parseInt(this.chestsField.getText()); } catch (Exception ignored) {}
                try { cfg.eatThreshold = Integer.parseInt(this.eatField.getText()); } catch (Exception ignored) {}
                cfg.save();
                this.close();
            }
        ).dimensions(cx - 100, y + 216, 200, 20).build());
    }

    @Override
    public void render(net.minecraft.client.gui.DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        if (recStatusBtn != null) {
            recStatusBtn.setMessage(Text.literal(tr("Статус: ", "Status: ") + WalkTrainer.getStatus()));
        }
        context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 20, 0xFFFFFF);
    }

    @Override
    public void close() {
        if (this.client != null) this.client.setScreen(parent);
    }
}
