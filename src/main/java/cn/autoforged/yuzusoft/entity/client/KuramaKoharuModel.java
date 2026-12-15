package cn.autoforged.yuzusoft.entity.client;

import cn.autoforged.yuzusoft.entity.custom.KuramaKoharuEntity;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;

/**
 * 鞍马小春模型：原版玩家「细臂」（Alex / slim）人形骨架，与憧子同一套 64x64 皮肤布局。
 * 只额外处理坐下姿态，走路摆动 / 潜行等沿用原版 PlayerModel。
 */
public final class KuramaKoharuModel extends PlayerModel<KuramaKoharuEntity> {

    public KuramaKoharuModel(ModelPart root) {
        super(root, true); // slim=true：细臂（Alex）体型
        root.getChild("ear").visible = false;
        root.getChild("cloak").visible = false;
    }

    public static LayerDefinition createBodyLayer() {
        return LayerDefinition.create(PlayerModel.createMesh(CubeDeformation.NONE, true), 64, 64);
    }

    @Override
    public void prepareMobModel(KuramaKoharuEntity entity, float netHeadYaw, float headPitch, float scale) {
        super.prepareMobModel(entity, netHeadYaw, headPitch, scale);
        this.young = false;
        this.attackTime = entity.getAttackAnim(scale);
    }

    @Override
    public void setupAnim(KuramaKoharuEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {
        this.young = false;
        super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);

        this.head.zRot = 0.0F;
        this.body.zRot = 0.0F;
        this.rightLeg.zRot = 0.0F;
        this.leftLeg.zRot = 0.0F;

        if (entity.isInSittingPose()) {
            animateSitting();
        }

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
