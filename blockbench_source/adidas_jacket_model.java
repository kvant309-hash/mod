// Made with Blockbench 5.2.4
// Exported for Minecraft version 1.17 or later with Mojang mappings
// Paste this class into your mod and generate all required imports


public class kypteuka_Converted<T extends Entity> extends EntityModel<T> {
	// This layer location should be baked with EntityRendererProvider.Context in the entity renderer and passed into this model's constructor
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation("modid", "kypteuka_converted"), "main");
	private final ModelPart puzo;
	private final ModelPart лр;
	private final ModelPart пр;

	public kypteuka_Converted(ModelPart root) {
		this.puzo = root.getChild("puzo");
		this.лр = root.getChild("лр");
		this.пр = root.getChild("пр");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition puzo = partdefinition.addOrReplaceChild("puzo", CubeListBuilder.create().texOffs(16, 6).addBox(4.0F, -3.0F, -3.5F, 0.0F, 11.0F, 6.0F, new CubeDeformation(0.0F))
		.texOffs(0, 0).addBox(-4.0F, -3.0F, -3.5F, 8.0F, 11.0F, 0.0F, new CubeDeformation(0.0F))
		.texOffs(0, 0).addBox(-4.0F, -3.0F, 2.5F, 8.0F, 11.0F, 0.0F, new CubeDeformation(0.0F))
		.texOffs(0, 6).addBox(-4.0F, -3.0F, -3.5F, 0.0F, 11.0F, 6.0F, new CubeDeformation(0.0F))
		.texOffs(0, 28).addBox(-4.0F, -3.0F, -3.5F, 8.0F, 0.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 4.25F, 0.5F));

		PartDefinition лр = partdefinition.addOrReplaceChild("лр", CubeListBuilder.create().texOffs(0, 0).addBox(-1.5F, -3.0F, -2.5F, 5.0F, 11.0F, 0.0F, new CubeDeformation(0.0F))
		.texOffs(0, 0).addBox(-1.5F, -3.0F, 2.5F, 5.0F, 11.0F, 0.0F, new CubeDeformation(0.0F))
		.texOffs(6, 5).addBox(3.5F, -3.0F, -2.5F, 0.0F, 11.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(21, 5).mirror().addBox(-1.5F, -3.0F, -2.5F, 0.0F, 11.0F, 5.0F, new CubeDeformation(0.0F)).mirror(false)
		.texOffs(0, 38).addBox(-1.5F, -3.0F, -2.5F, 5.0F, 0.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(0, 39).addBox(-1.5F, 8.0F, -2.5F, 5.0F, 0.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offset(5.5F, 4.25F, 0.0F));

		PartDefinition пр = partdefinition.addOrReplaceChild("пр", CubeListBuilder.create().texOffs(-1, 0).addBox(-3.0F, -3.0F, -2.5F, 5.0F, 11.0F, 0.0F, new CubeDeformation(0.0F))
		.texOffs(-1, 0).addBox(-3.0F, -3.0F, 2.5F, 5.0F, 11.0F, 0.0F, new CubeDeformation(0.0F))
		.texOffs(21, 5).addBox(2.0F, -3.0F, -2.5F, 0.0F, 11.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(27, 5).addBox(-3.0F, -3.0F, -2.5F, 0.0F, 11.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(-1, 21).addBox(-3.0F, -3.0F, -2.5F, 5.0F, 0.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(-1, 5).addBox(-3.0F, 8.0F, -2.5F, 5.0F, 0.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offset(-6.0F, 4.25F, 0.0F));

		return LayerDefinition.create(meshdefinition, 64, 64);
	}

	@Override
	public void setupAnim(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {

	}

	@Override
	public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
		puzo.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
		лр.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
		пр.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
	}
}