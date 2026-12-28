package rosaskin;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class RosaSkin implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        Skins.load();
        KeyBinding key = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "RosaSkin", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_R, "RosaSkin"));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            Skins.tick(client);
            while (key.wasPressed()) {
                if (client.player == null) continue;
                ItemStack stack = client.player.getMainHandStack();
                Identifier id = Registries.ITEM.getId(stack.getItem());
                if (stack.isEmpty() || !Skins.supported(client, id)) {
                    client.player.sendMessage(Text.literal("Возьми в руку предмет с плоской иконкой (меч, тотем, яблоко)"), true);
                } else {
                    client.setScreen(new SkinScreen(id));
                }
            }
        });
    }
}
