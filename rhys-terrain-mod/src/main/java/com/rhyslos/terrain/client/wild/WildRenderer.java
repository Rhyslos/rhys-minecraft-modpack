package com.rhyslos.terrain.client.wild;

import com.mojang.blaze3d.vertex.PoseStack;
import com.rhyslos.terrain.Terrain;
import com.rhyslos.terrain.wild.WildAnimal;
import com.rhyslos.terrain.wild.WildSpecies;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Supplier;

/** Draws the animals on land. A young deer has a model of its own, and all the other young ones are just smaller. */
public class WildRenderer extends MobRenderer<WildAnimal, WildModel> {
    /** @param scale how big it's drawn, which is decided together with the model */
    public record Shape(Supplier<LayerDefinition> model, float scale) {
    }

    public static final Map<WildSpecies, Shape> SHAPES = new EnumMap<>(Map.ofEntries(
            Map.entry(WildSpecies.STAG, new Shape(StagModel::createModel, StagModel.SCALE)),
            Map.entry(WildSpecies.DOE, new Shape(DoeModel::createModel, DoeModel.SCALE)),
            Map.entry(WildSpecies.BEAVER, new Shape(BeaverModel::createModel, BeaverModel.SCALE)),
            Map.entry(WildSpecies.OTTER, new Shape(OtterModel::createModel, OtterModel.SCALE)),
            Map.entry(WildSpecies.SQUIRREL, new Shape(SquirrelModel::createModel, SquirrelModel.SCALE)),
            Map.entry(WildSpecies.HEDGEHOG, new Shape(HedgehogModel::createModel, HedgehogModel.SCALE)),
            Map.entry(WildSpecies.BADGER, new Shape(BadgerModel::createModel, BadgerModel.SCALE)),
            Map.entry(WildSpecies.RACCOON, new Shape(RaccoonModel::createModel, RaccoonModel.SCALE)),
            Map.entry(WildSpecies.WILD_BOAR, new Shape(WildBoarModel::createModel, WildBoarModel.SCALE)),
            Map.entry(WildSpecies.OWL, new Shape(OwlModel::createModel, OwlModel.SCALE)),
            Map.entry(WildSpecies.SEAGULL, new Shape(SeagullModel::createModel, SeagullModel.SCALE)),
            Map.entry(WildSpecies.CROW, new Shape(CrowModel::createModel, CrowModel.SCALE)),
            Map.entry(WildSpecies.RAVEN, new Shape(RavenModel::createModel, RavenModel.SCALE)),
            Map.entry(WildSpecies.CRANE, new Shape(CraneModel::createModel, CraneModel.SCALE))));
    public static final ModelLayerLocation FAWN = layer("fawn");
    private static final ResourceLocation FAWN_TEXTURE = texture("fawn");

    private final WildModel grown;
    private final WildModel young;
    private final ResourceLocation texture;
    private final float scale;

    public WildRenderer(EntityRendererProvider.Context context, WildSpecies species) {
        super(context, new WildModel(context.bakeLayer(layer(species.id()))), species.wide * 0.5F);
        grown = model;
        young = species.isDeer() ? new WildModel(context.bakeLayer(FAWN)) : grown;
        texture = texture(species.id());
        scale = SHAPES.get(species).scale;
    }

    public static ModelLayerLocation layer(String name) {
        return new ModelLayerLocation(Terrain.id(name), "main");
    }

    private static ResourceLocation texture(String name) {
        return Terrain.id("textures/entity/wild/" + name + ".png");
    }

    @Override
    public ResourceLocation getTextureLocation(WildAnimal animal) {
        return animal.isBaby() && animal.species().isDeer() ? FAWN_TEXTURE : texture;
    }

    @Override
    public void render(WildAnimal animal, float yaw, float partial, PoseStack poses, MultiBufferSource buffers, int light) {
        model = animal.isBaby() ? young : grown;
        super.render(animal, yaw, partial, poses, buffers, light);
    }

    @Override
    protected void scale(WildAnimal animal, PoseStack poses, float partial) {
        float size = !animal.isBaby() ? scale : animal.species().isDeer() ? FawnModel.SCALE : scale * animal.getAgeScale();
        poses.scale(size, size, size);
    }
}
