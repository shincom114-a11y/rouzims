package rosaskin;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.texture.SpriteAtlasTexture;
import net.minecraft.util.Identifier;

import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Картинки 16x16 в формате ARGB и их загрузка в атлас игры. */
public class Skins {
    private static final Map<Identifier, int[]> SAVED = new HashMap<>();
    private static final Map<Identifier, Sprite> APPLIED = new HashMap<>();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("rosaskin.txt");

    private static SpriteAtlasTexture atlas(MinecraftClient c) {
        return c.getBakedModelManager().getAtlas(SpriteAtlasTexture.BLOCK_ATLAS_TEXTURE);
    }

    private static Identifier spriteId(Identifier item) {
        return new Identifier(item.getNamespace(), "item/" + item.getPath());
    }

    public static boolean supported(MinecraftClient c, Identifier item) {
        return atlas(c).getSprite(spriteId(item)).getContents().getId().equals(spriteId(item));
    }

    public static int[] current(MinecraftClient c, Identifier item) {
        int[] saved = SAVED.get(item);
        return saved != null ? saved.clone() : original(c, item);
    }

    public static int[] original(MinecraftClient c, Identifier item) {
        int[] px = new int[256];
        Identifier path = new Identifier(item.getNamespace(), "textures/item/" + item.getPath() + ".png");
        try (InputStream in = c.getResourceManager().getResource(path).orElseThrow().getInputStream();
             NativeImage img = NativeImage.read(in)) {
            int w = img.getWidth();
            for (int y = 0; y < 16; y++)
                for (int x = 0; x < 16; x++)
                    px[y * 16 + x] = swap(img.getColor(x * w / 16, y * w / 16));
        } catch (Exception e) {
            e.printStackTrace();
        }
        return px;
    }

    /** ARGB <-> ABGR */
    private static int swap(int c) {
        return (c & 0xFF00FF00) | ((c >> 16) & 0xFF) | ((c & 0xFF) << 16);
    }

    public static void apply(MinecraftClient c, Identifier item, int[] px) {
        SAVED.put(item, px.clone());
        upload(c, item, px);
        save();
    }

    public static void reset(MinecraftClient c, Identifier item) {
        SAVED.remove(item);
        APPLIED.remove(item);
        upload(c, item, original(c, item));
        save();
    }

    private static void upload(MinecraftClient c, Identifier item, int[] px) {
        SpriteAtlasTexture atlas = atlas(c);
        Sprite sprite = atlas.getSprite(spriteId(item));
        int size = sprite.getContents().getWidth();
        int levels = c.options.getMipmapLevels().getValue();
        atlas.bindTexture();
        for (int level = 0; level <= levels && (size >> level) > 0; level++) {
            int s = size >> level;
            NativeImage img = new NativeImage(s, s, false);
            for (int y = 0; y < s; y++)
                for (int x = 0; x < s; x++)
                    img.setColor(x, y, swap(px[(y * 16 / s) * 16 + x * 16 / s]));
            img.upload(level, sprite.getX() >> level, sprite.getY() >> level, true);
        }
        APPLIED.put(item, sprite);
    }

    /** Накладывает сохранённые скины после запуска и после перезагрузки ресурсов. */
    public static void tick(MinecraftClient c) {
        if (c.world == null || c.getOverlay() != null) return;
        SAVED.forEach((item, px) -> {
            if (supported(c, item) && APPLIED.get(item) != atlas(c).getSprite(spriteId(item)))
                upload(c, item, px);
        });
    }

    public static String encode(int[] px) {
        ByteBuffer b = ByteBuffer.allocate(1024);
        for (int p : px) b.putInt(p);
        return Base64.getEncoder().encodeToString(b.array());
    }

    public static int[] decode(String s) {
        try {
            byte[] bytes = Base64.getDecoder().decode(s.trim());
            if (bytes.length != 1024) return null;
            ByteBuffer b = ByteBuffer.wrap(bytes);
            int[] px = new int[256];
            for (int i = 0; i < 256; i++) px[i] = b.getInt();
            return px;
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    public static void load() {
        try {
            if (!Files.exists(FILE)) return;
            for (String line : Files.readAllLines(FILE)) {
                String[] p = line.split(" ", 2);
                if (p.length < 2) continue;
                Identifier id = Identifier.tryParse(p[0]);
                int[] px = decode(p[1]);
                if (id != null && px != null) SAVED.put(id, px);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static void save() {
        try {
            List<String> lines = SAVED.entrySet().stream()
                    .map(e -> e.getKey() + " " + encode(e.getValue())).toList();
            Files.write(FILE, lines);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
