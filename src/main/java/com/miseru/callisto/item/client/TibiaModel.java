package com.miseru.callisto.item.client;

import com.miseru.callisto.MiseruMod;
import com.miseru.callisto.item.TibiaItem;
import net.minecraft.util.Identifier;
import net.minecraft.resource.ResourceManager;
import net.minecraft.resource.ResourceType;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import software.bernie.geckolib.animation.Animation;
import software.bernie.geckolib.loading.FileLoader;
import software.bernie.geckolib.loading.object.BakedAnimations;
import software.bernie.geckolib.model.GeoModel;

public class TibiaModel extends GeoModel<TibiaItem> {
    private static final Identifier MODEL = Identifier.of(MiseruMod.MOD_ID, "geo/item/tibia.geo.json");
    private static final Identifier TEXTURE = Identifier.of(MiseruMod.MOD_ID, "textures/item/tibia.png");
    private static final Identifier ANIMATION = Identifier.of(MiseruMod.MOD_ID, "animations/item/tibia.animation.json");

    private static volatile BakedAnimations clips;

    public static void registerAnimations() {
        ResourceManagerHelper.get(ResourceType.CLIENT_RESOURCES).registerReloadListener(new SimpleSynchronousResourceReloadListener() {
            @Override public Identifier getFabricId() {
                return Identifier.of(MiseruMod.MOD_ID, "tibia_clips");
            }

            @Override public void reload(ResourceManager resources) {
                BakedAnimations loaded = resources.getResource(ANIMATION).isPresent()
                        ? FileLoader.loadAnimationsFile(ANIMATION, resources) : loadBundledAnimations();
                for (String name : new String[]{"grow", "grown", "shrink"}) {
                    if (loaded.getAnimation("animation.tibia." + name) == null)
                        throw new IllegalStateException("Missing Tibia animation " + name + " in " + ANIMATION);
                }
                clips = loaded;
            }
        });
    }

    static BakedAnimations loadBundledAnimations() {
        String path = "/assets/" + ANIMATION.getNamespace() + "/" + ANIMATION.getPath();
        try (var stream = TibiaModel.class.getResourceAsStream(path)) {
            if (stream == null) throw new IllegalStateException("Missing bundled asset " + path);
            var reader = new java.io.InputStreamReader(stream, java.nio.charset.StandardCharsets.UTF_8);
            var tracks = com.google.gson.JsonParser.parseReader(reader).getAsJsonObject().get("animations");
            return software.bernie.geckolib.loading.json.typeadapter.KeyFramesAdapter.GEO_GSON
                    .fromJson(tracks, BakedAnimations.class);
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    @Override public Animation getAnimation(TibiaItem item, String name) {
        BakedAnimations loaded = clips;
        return loaded == null ? super.getAnimation(item, name) : loaded.getAnimation(name);
    }

    // GeckoLib 4.9.3 single-argument model resource API.
    @Override public Identifier getModelResource(TibiaItem animatable) { return MODEL; }
    @Override public Identifier getTextureResource(TibiaItem animatable) { return TEXTURE; }

    @Override public Identifier getAnimationResource(TibiaItem animatable) { return ANIMATION; }
}
