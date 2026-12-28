package minilumia;

import com.google.gson.Gson;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;

public class MinilumiaHud implements ClientModInitializer {
    public static class Config {
        public int[] pos = new int[6];
        public java.util.Set<String> on = new java.util.HashSet<>(java.util.List.of("FPS", "Ping", "XYZ",
                "Phím WASD", "Nút chuột", "Phím cách", "Giáp", "Hiệu ứng", "Nền chữ", "Đổ bóng", "Vạch màu", "Menu Minilumia"));
    }

    static Config cfg = new Config();
    private Integer oldFov;
    private String death;
    static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("minilumiahud3.json");
    private final ArrayDeque<Long> left = new ArrayDeque<>(), right = new ArrayDeque<>();
    private boolean wasLeft, wasRight;

    static boolean on(String name) {
        return cfg.on.contains(name);
    }

    static int accent() {
        return on("Màu hồng") ? 0xFFEC4899 : on("Màu tím") ? 0xFF8B5CF6 : 0xFF14B8A6;
    }

    static void save() {
        try { Files.writeString(FILE, new Gson().toJson(cfg)); } catch (Exception ignored) { }
    }

    @Override
    public void onInitializeClient() {
        try {
            Config loaded = new Gson().fromJson(Files.readString(FILE), Config.class);
            if (loaded != null) cfg = loaded;
        } catch (Exception ignored) { }

        net.fabricmc.fabric.api.resource.ResourceManagerHelper.registerBuiltinResourcePack(
                Identifier.of("minilumiahud", "bedwars"), FabricLoader.getInstance().getModContainer("minilumiahud").orElseThrow(),
                Text.literal("Minilumia Bedwars FPS"), net.fabricmc.fabric.api.resource.ResourcePackActivationType.DEFAULT_ENABLED);

        DeathButtons.register();

        KeyBinding open = KeyBindingHelper.registerKeyBinding(Keys.create());
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            boolean playing = client.player != null && client.currentScreen == null;
            boolean zoom = playing && on("Zoom (giữ C)")
                    && org.lwjgl.glfw.GLFW.glfwGetKey(client.getWindow().getHandle(), 67) == 1;
            if (zoom && oldFov == null) {
                oldFov = client.options.getFov().getValue();
                client.options.getFov().setValue(30);
            } else if (!zoom && oldFov != null) {
                client.options.getFov().setValue(oldFov);
                oldFov = null;
            }
            if (playing && on("Tự chạy nhanh")) client.options.sprintKey.setPressed(true);
            if (playing && on("Tự khom")) client.options.sneakKey.setPressed(true);
            while (open.wasPressed()) client.setScreen(new ModScreen());
            if (client.currentScreen instanceof net.minecraft.client.gui.screen.TitleScreen && client.getOverlay() == null) {
                client.setScreen(new MainMenu());
            }
        });
        HudElementRegistry.addLast(Identifier.of("minilumiahud", "hud"), (ctx, tick) -> render(ctx));
    }

    private int cps(ArrayDeque<Long> q, boolean click) {
        long now = System.currentTimeMillis();
        if (click) q.add(now);
        while (!q.isEmpty() && now - q.peek() > 1000) q.poll();
        return q.size();
    }

    private void render(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options.hudHidden) return;
        TextRenderer font = mc.textRenderer;
        GameOptions o = mc.options;
        boolean l = o.attackKey.isPressed(), r = o.useKey.isPressed();
        int lc = cps(left, l && !wasLeft), rc = cps(right, r && !wasRight);
        wasLeft = l;
        wasRight = r;

        Modules.leftCps = lc;
        Modules.rightCps = rc;
        boolean rightSide = on("HUD bên phải");
ctx.getMatrices().pushMatrix();
        ctx.getMatrices().translate(cfg.pos[0], cfg.pos[1]);
        int y = 4, col = 0;
        for (var m : Modules.TEXT.entrySet()) {
            if (!on(m.getKey())) continue;
            if (y > ctx.getScaledWindowHeight() - 110) { y = 4; col++; }
            String text = m.getValue().apply(mc);
            int x = rightSide ? ctx.getScaledWindowWidth() - 6 - col * 115 - font.getWidth(text) : 6 + col * 115;
            y = line(ctx, font, text, x, y);
        }
        if (on("Hiệu ứng")) {
            for (StatusEffectInstance e : mc.player.getStatusEffects()) {
                String name = Text.translatable(e.getEffectType().value().getTranslationKey()).getString();
                int s = e.getDuration() / 20;
                String time = e.isInfinite() ? "∞" : String.format("%d:%02d", s / 60, s % 60);
                y = line(ctx, font, name + " " + (e.getAmplifier() + 1) + "  " + time, 6, y);
            }
        }
ctx.getMatrices().popMatrix();
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().translate(cfg.pos[2], cfg.pos[3]);
        int ky = ctx.getScaledWindowHeight() - 90;
        if (on("Phím WASD")) {
            key(ctx, font, "W", 26, ky, 20, o.forwardKey.isPressed());
            key(ctx, font, "A", 4, ky + 22, 20, o.leftKey.isPressed());
            key(ctx, font, "S", 26, ky + 22, 20, o.backKey.isPressed());
            key(ctx, font, "D", 48, ky + 22, 20, o.rightKey.isPressed());
        }
        if (on("Nút chuột")) {
            key(ctx, font, "LMB " + lc, 4, ky + 44, 31, l);
            key(ctx, font, "RMB " + rc, 37, ky + 44, 31, r);
        }
        if (on("Phím cách")) key(ctx, font, "___", 4, ky + 66, 64, o.jumpKey.isPressed());
ctx.getMatrices().popMatrix();
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().translate(cfg.pos[4], cfg.pos[5]);
        int x = ctx.getScaledWindowWidth() - 60, ay = ctx.getScaledWindowHeight() - 100;
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS,
                EquipmentSlot.FEET, EquipmentSlot.MAINHAND}) {
            if (!on(slot == EquipmentSlot.MAINHAND ? "Đồ trên tay" : "Giáp")) continue;
            ItemStack item = mc.player.getEquippedStack(slot);
            if (item.isEmpty()) continue;
            ctx.drawItem(item, x, ay);
            ctx.drawStackOverlay(font, item, x, ay);
            if (item.isDamageable()) {
                int pct = 100 * (item.getMaxDamage() - item.getDamage()) / item.getMaxDamage();
                ctx.drawTextWithShadow(font, pct + "%", x + 20, ay + 4, pct < 20 ? 0xFFFF5555 : 0xFFFFFFFF);
            }
            ay += 18;
        }
ctx.getMatrices().popMatrix();
        if (mc.player.getHealth() <= 0) death = "Chết tại: " + mc.player.getBlockPos().toShortString();
        int mid = ctx.getScaledWindowWidth() / 2;
        if (on("Chỗ chết") && death != null) ctx.drawCenteredTextWithShadow(font, death, mid, 4, 0xFFFFFF55);
        if (on("Cảnh báo giáp")) {
            for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                ItemStack a = mc.player.getEquippedStack(slot);
                if (a.isDamageable() && a.getMaxDamage() - a.getDamage() < a.getMaxDamage() / 10) {
                    ctx.drawCenteredTextWithShadow(font, "GIÁP SẮP HỎNG!", mid, 30, 0xFFFF5555);
                    break;
                }
            }
        }
        if (on("Tâm chấm")) {
            int cx = ctx.getScaledWindowWidth() / 2, cy = ctx.getScaledWindowHeight() / 2;
            ctx.fill(cx - 1, cy - 1, cx + 1, cy + 1, accent());
        }
    }

    static void round(DrawContext ctx, int x, int y, int x2, int y2, int color) {
        ctx.fill(x + 1, y, x2 - 1, y2, color);
        ctx.fill(x, y + 1, x + 1, y2 - 1, color);
        ctx.fill(x2 - 1, y + 1, x2, y2 - 1, color);
    }

    private static int line(DrawContext ctx, TextRenderer font, String s, int x, int y) {
        if (on("Nền chữ")) {
            round(ctx, x - 4, y - 3, x + font.getWidth(s) + 4, y + 11, 0x960B1020);
            ctx.fill(x - 4, y - 2, x - 2, y + 10, 0xFF000000 | (accent() & 0xFFFFFF));
        }
        int cut = s.indexOf(": ") + 1;
        String label = s.substring(0, cut);
        int color = on("Chữ cầu vồng")
                ? java.awt.Color.HSBtoRGB((System.currentTimeMillis() % 4000) / 4000f + y / 400f, 0.6f, 1f) : accent();
        ctx.drawText(font, label, x, y, on("Vạch màu") ? color : 0xFFFFFFFF, on("Đổ bóng"));
        ctx.drawText(font, s.substring(cut), x + font.getWidth(label), y, 0xFFFFFFFF, on("Đổ bóng"));
        return y + 15;
    }

    private static void key(DrawContext ctx, TextRenderer font, String s, int x, int y, int w, boolean down) {
        int acc = accent() & 0xFFFFFF;
        round(ctx, x, y, x + w, y + 20, down ? (0xE0000000 | acc) : 0x960B1020);
        ctx.fill(x + 1, y + 19, x + w - 1, y + 20, down ? 0x50FFFFFF : (0xA0000000 | acc));
        ctx.drawTextWithShadow(font, s, x + (w - font.getWidth(s)) / 2, y + 6, 0xFFFFFFFF);
    }
}
