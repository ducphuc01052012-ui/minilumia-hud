package minilumia;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.screen.DeathScreen;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableTextContent;

/** Đổi chữ nút ở màn hình chết, chức năng nút giữ nguyên. */
final class DeathButtons {
    static void register() {
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof DeathScreen)) return;
            // Chỉ đổi khi người chơi tự bật gói Hardcore Hearts
            if (!net.minecraft.client.resource.language.I18n.hasTranslation("minilumia.hardcorehearts")) return;
            // World riêng (kể cả đang mở LAN) thì "Lưu thế giới", còn lại là server
            String quit = client.isIntegratedServerRunning() ? "Lưu thế giới" : "Ngắt kết nối";
            for (ClickableWidget button : Screens.getButtons(screen)) {
                if (!(button.getMessage().getContent() instanceof TranslatableTextContent text)) continue;
                switch (text.getKey()) {
                    case "deathScreen.respawn", "deathScreen.spectate" ->
                            button.setMessage(Text.literal("Theo dõi thế giới"));
                    case "deathScreen.titleScreen" -> button.setMessage(Text.literal(quit));
                    default -> { }
                }
            }
        });
    }
}
