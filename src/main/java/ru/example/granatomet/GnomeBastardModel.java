package ru.example.granatomet;

import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;

// Made with Blockbench 5.2.4
// Exported for Minecraft version 1.17 or later with Mojang mappings
// Paste this class into your mod and generate all required imports


public class GnomeBastardModel extends HierarchicalModel<GnomeBastardEntity> {
	// This layer location should be baked with EntityRendererProvider.Context in the entity renderer and passed into this model's constructor
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation(GranatometMod.MOD_ID, "gnome_bastard"), "main");
	private final ModelPart тело;
	private final ModelPart верз;
	private final ModelPart голова;
	private final ModelPart рука;
	private final ModelPart рука2;
	private final ModelPart нога;
	private final ModelPart нога2;

	public GnomeBastardModel(ModelPart root) {
		this.тело = root.getChild("тело");
		this.верз = this.тело.getChild("верз");
		this.голова = this.верз.getChild("голова");
		this.рука = this.верз.getChild("рука");
		this.рука2 = this.верз.getChild("рука2");
		this.нога = this.тело.getChild("нога");
		this.нога2 = this.тело.getChild("нога2");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition тело = partdefinition.addOrReplaceChild("тело", CubeListBuilder.create(), PartPose.offset(0.0F, 21.0F, 0.0F));

		PartDefinition верз = тело.addOrReplaceChild("верз", CubeListBuilder.create().texOffs(24, 25).addBox(-1.0F, -3.0F, -3.0F, 2.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(0, 14).addBox(-2.0F, -6.0F, -2.0F, 4.0F, 3.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(0, 7).addBox(-3.0F, -3.0F, -2.0F, 6.0F, 3.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 1.0F, 0.0F));

		PartDefinition голова = верз.addOrReplaceChild("голова", CubeListBuilder.create().texOffs(14, 21).addBox(-2.0F, -1.0F, -1.0F, 4.0F, 1.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(20, 11).addBox(-2.0F, -2.0F, -1.0F, 4.0F, 1.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(22, 0).addBox(-1.0F, -2.0F, -4.0F, 2.0F, 2.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -6.0F, 0.0F));

		PartDefinition cube_r1 = голова.addOrReplaceChild("cube_r1", CubeListBuilder.create().texOffs(16, 25).addBox(-1.0F, -2.0F, 0.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -5.75F, 1.75F, -0.829F, 0.0F, 0.0F));

		PartDefinition cube_r2 = голова.addOrReplaceChild("cube_r2", CubeListBuilder.create().texOffs(16, 14).addBox(-2.0F, -4.0F, -1.0F, 4.0F, 4.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -2.0F, 0.5F, -0.48F, 0.0F, 0.0F));

		PartDefinition cube_r3 = голова.addOrReplaceChild("cube_r3", CubeListBuilder.create().texOffs(0, 0).addBox(-3.0F, -2.0F, -2.0F, 6.0F, 2.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -1.25F, 0.0F, -0.48F, 0.0F, 0.0F));

		PartDefinition рука = верз.addOrReplaceChild("рука", CubeListBuilder.create().texOffs(20, 7).addBox(-4.0F, -1.0F, -1.0F, 4.0F, 2.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offset(-2.0F, -5.0F, 0.0F));

		PartDefinition рука2 = верз.addOrReplaceChild("рука2", CubeListBuilder.create().texOffs(1, 21).addBox(0.0F, -1.0F, -1.0F, 4.0F, 2.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offset(2.0F, -5.0F, 0.0F));

		PartDefinition нога = тело.addOrReplaceChild("нога", CubeListBuilder.create().texOffs(0, 25).addBox(-0.75F, -1.0F, -1.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offset(-2.0F, 1.0F, 0.0F));

		PartDefinition нога2 = тело.addOrReplaceChild("нога2", CubeListBuilder.create().texOffs(8, 25).addBox(-1.25F, -1.0F, -1.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offset(2.0F, 1.0F, 0.0F));

		return LayerDefinition.create(meshdefinition, 64, 64);
	}

	@Override
	public void setupAnim(GnomeBastardEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        this.тело.getAllParts().forEach(ModelPart::resetPose);
        this.animate(entity.idleAnimationState, GnomeBastardAnimations.idle, ageInTicks);
        this.animate(entity.walkAnimationState, GnomeBastardAnimations.walk, ageInTicks);
        this.animate(entity.sweepAnimationState, GnomeBastardAnimations.podmetanie, ageInTicks);
        this.голова.yRot += netHeadYaw * ((float)Math.PI / 180F);
        this.голова.xRot += headPitch * ((float)Math.PI / 180F);
    }

    @Override
    public ModelPart root() {
        return this.тело;
    }
}