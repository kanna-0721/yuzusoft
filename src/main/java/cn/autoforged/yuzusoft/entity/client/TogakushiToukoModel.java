package cn.autoforged.yuzusoft.entity.client;

import cn.autoforged.yuzusoft.entity.custom.TogakushiToukoEntity;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;

/**
 * 户隐憧子模型：原版玩家的「细臂」（Alex / slim）人形骨架，手臂 3px 宽，
 * 网格与 UV 对齐 {@code PlayerModel.createMesh(CubeDeformation.NONE, true)}，贴图为标准 64x64 皮肤布局。
 * <p>
 * 走路摆动、潜行等动作沿用原版 PlayerModel；本类只额外处理坐下姿态，
 * 让双腿折成水平并同步外层衣物（袖 / 裤 / 外套 / 头发）避免错位。
 */
public final class TogakushiToukoModel extends PlayerModel<TogakushiToukoEntity> {

    public TogakushiToukoModel(ModelPart root) {
        super(root, true); // slim=true：细臂（Alex）体型
        // 耳朵与披风是玩家专属部件，憧子不用，隐藏。
        root.getChild("ear").visible = false;
        root.getChild("cloak").visible = false;
    }

    /** 原版细臂（Alex / slim）玩家网格：手臂 3px 宽，64x64 皮肤布局。 */
    public static LayerDefinition createBodyLayer() {
        return LayerDefinition.create(PlayerModel.createMesh(CubeDeformation.NONE, true), 64, 64);
    }

    @Override
    public void prepareMobModel(TogakushiToukoEntity entity, float netHeadYaw, float headPitch, float scale) {
        super.prepareMobModel(entity, netHeadYaw, headPitch, scale);
        this.young = false;
        this.attackTime = entity.getAttackAnim(scale);
    }

    @Override
    public void setupAnim(TogakushiToukoEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {
        this.young = false;
        super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);

        // 原版 setupAnim 不会重置这些 zRot，清零避免上一帧的姿态残留。
        this.head.zRot = 0.0F;
        this.body.zRot = 0.0F;
        this.rightLeg.zRot = 0.0F;
        this.leftLeg.zRot = 0.0F;

        if (entity.isInSittingPose()) {
            animateSitting();
        }

        // 改过姿势后重新同步外层衣物与头发，避免与肢体错位。
        this.hat.copyFrom(this.head);
        this.leftSleeve.copyFrom(this.leftArm);
        this.rightSleeve.copyFrom(this.rightArm);
        this.leftPants.copyFrom(this.leftLeg);
        this.rightPants.copyFrom(this.rightLeg);
        this.jacket.copyFrom(this.body);
    }

    /** 坐姿：双臂自然下垂，双腿折成水平（-90°），由渲染器整体下移 0.625 格贴地。 */
    private void animateSitting() {
        this.rightArm.xRot = -0.5F;
        this.leftArm.xRot = -0.5F;
        this.rightLeg.xRot = -1.5708F;
        this.leftLeg.xRot = -1.5708F;
        this.head.xRot = 0.12F;
    }
}
