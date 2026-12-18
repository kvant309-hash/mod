// Made with Blockbench 5.2.4
// Exported for Minecraft version 1.17 or later with Mojang mappings
// Paste this class into your mod and generate all required imports


public class kotleto<T extends Entity> extends EntityModel<T> {
	// This layer location should be baked with EntityRendererProvider.Context in the entity renderer and passed into this model's constructor
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation("modid", "kotleto"), "main");
	private final ModelPart котлета;

	public kotleto(ModelPart root) {
		this.котлета = root.getChild("котлета");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition котлета = partdefinition.addOrReplaceChild("котлета", CubeListBuilder.create().texOffs(0, 0).addBox(-20.0F, -19.0F, -19.0F, 39.0F, 39.0F, 39.0F, new CubeDeformation(0.0F))
		.texOffs(156, 0).addBox(19.0F, -19.0F, -19.0F, 5.0F, 39.0F, 39.0F, new CubeDeformation(0.0F))
		.texOffs(0, 166).addBox(-25.0F, -19.0F, -19.0F, 5.0F, 39.0F, 39.0F, new CubeDeformation(0.0F))
		.texOffs(0, 78).addBox(-20.0F, -24.0F, -19.0F, 39.0F, 5.0F, 39.0F, new CubeDeformation(0.0F))
		.texOffs(0, 122).addBox(-20.0F, 20.0F, -19.0F, 39.0F, 5.0F, 39.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -1.0F, 0.0F));

		PartDefinition cube_r1 = котлета.addOrReplaceChild("cube_r1", CubeListBuilder.create().texOffs(156, 156).addBox(1.0F, -15.0F, -18.0F, 5.0F, 39.0F, 39.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-2.0F, -4.0F, 26.0F, 0.0F, 1.5708F, 0.0F));

		PartDefinition cube_r2 = котлета.addOrReplaceChild("cube_r2", CubeListBuilder.create().texOffs(156, 78).addBox(1.0F, -15.0F, -18.0F, 5.0F, 39.0F, 39.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-2.0F, -4.0F, -18.0F, 0.0F, 1.5708F, 0.0F));

		return LayerDefinition.create(meshdefinition, 256, 256);
	}

	@Override
	public void setupAnim(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {

	}

	@Override
	public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
		котлета.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
	}
}