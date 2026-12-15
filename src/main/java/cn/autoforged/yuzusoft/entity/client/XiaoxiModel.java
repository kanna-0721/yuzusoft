package cn.autoforged.yuzusoft.entity.client;

import cn.autoforged.yuzusoft.balance.XiaoxiBalance;
import cn.autoforged.yuzusoft.entity.custom.XiaoxiEntity;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.util.Mth;

/**
 * 小希模型：直接复用原版玩家的「细臂」（Alex / slim）人形骨架，手臂 3px 宽、枢轴 y=2.5，
 * 网格与 UV 完全对齐 {@code PlayerModel.createMesh(CubeDeformation.NONE, true)}，贴图为标准 64x64 玩家皮肤布局：
 * 内层 head/body/arms/legs 在 0-32 行，外层 hat/jacket/sleeves/pants 在 32-64 行。
 *
 * 走路摆动、潜行、受击等动作由原版 PlayerModel 提供；本类只在其上叠加跳舞与坐下姿态，
 * 保留「驯服舞者」特性。皮肤上的头发画在 hat 层，裙摆/袖口画在 jacket、sleeve 层。
 */
public final class XiaoxiModel extends PlayerModel<XiaoxiEntity> {

    public XiaoxiModel(ModelPart root) {
        super(root, true); // slim=true：细臂（Alex）体型
        // 耳朵与披风是玩家专属部件，小希不用，隐藏；外层衣物部件保留，以便读取皮肤下半张。
        root.getChild("ear").visible = false;
        root.getChild("cloak").visible = false;
    }

    /**
     * 原版细臂（Alex / slim）玩家网格：手臂 3px 宽，64x64 皮肤布局。
     */
    public static LayerDefinition createBodyLayer() {
        return LayerDefinition.create(PlayerModel.createMesh(CubeDeformation.NONE, true), 64, 64);
    }

    @Override
    public void prepareMobModel(XiaoxiEntity entity, float netHeadYaw, float headPitch, float scale) {
        super.prepareMobModel(entity, netHeadYaw, headPitch, scale);
        this.young = false;
        this.attackTime = entity.getAttackAnim(scale);
    }

    @Override
    public void setupAnim(XiaoxiEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {
        this.young = false;
        super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);

        // 原版 setupAnim 只重置 head.yRot/xRot 与 body.yRot，不会重置这些 zRot，需在这里清零，
        // 否则扭腰 / 摇头 / 坐下留下的侧倾残值会泄漏到空闲姿势，表现为头歪、身体与腿对不齐。
        this.head.zRot = 0.0F;
        this.body.zRot = 0.0F;
        this.rightLeg.zRot = 0.0F;
        this.leftLeg.zRot = 0.0F;

        // 播放专属唱片时切换到专属舞步（扭腰 / 疯狂摇头轮流）；否则沿用原来的跳舞 / 坐 / 呼吸分支。
        // 想回退扭腰+摇头：删掉下面第一个分支即可，animateDance 原样保留。
        if (entity.isThemeDiscPlaying()) {
            animateThemeDance(ageInTicks);
        } else if (entity.isDancing()) {
            animateDance(ageInTicks);
        } else if (entity.isInSittingPose()) {
            animateSitting();
        } else {
            animateBreath(ageInTicks);
        }

        if (this.attackTime > 0.0F) {
            float swing = Mth.sin(this.attackTime * (float) Math.PI);
            this.rightArm.xRot = -1.15F * swing + this.rightArm.xRot * 0.4F;
            this.leftArm.xRot = -0.4F * swing + this.leftArm.xRot * 0.4F;
            this.body.yRot += 0.2F * swing;
        }

        // super 只同步过一次外层衣物/头饰，这里改过姿势后需要再同步，避免袖/裤/外套/头发与肢体错位。
        // head 与 hat 在网格里是 root 下的兄弟节点，改过 head 旋转必须重新 copyFrom，否则发饰不跟随头部。
        this.hat.copyFrom(this.head);
        this.leftSleeve.copyFrom(this.leftArm);
        this.rightSleeve.copyFrom(this.rightArm);
        this.leftPants.copyFrom(this.leftLeg);
        this.rightPants.copyFrom(this.rightLeg);
        this.jacket.copyFrom(this.body);
    }

    /**
     * 待机呼吸：站着不动时手臂轻轻起伏，避免站桩太死。
     */
    private void animateBreath(float ageInTicks) {
        float breath = Mth.cos(ageInTicks * 0.11F) * 0.04F;
        this.rightArm.zRot = breath;
        this.leftArm.zRot = -breath;
    }

    private void animateDance(float ageInTicks) {
        float beat = ageInTicks * 0.32F;
        float pulse = Mth.sin(beat);
        float counter = Mth.sin(beat + (float) Math.PI);
        this.body.yRot = pulse * 0.55F;
        this.body.zRot = counter * 0.1F;
        this.head.yRot = pulse * 0.4F;
        this.head.xRot = counter * 0.15F - 0.08F;
        this.rightArm.xRot = -2.1F + pulse * 0.55F;
        this.leftArm.xRot = -2.1F + counter * 0.55F;
        this.rightArm.zRot = -0.8F + counter * 0.2F;
        this.leftArm.zRot = 0.8F + pulse * 0.2F;
        this.rightLeg.xRot = pulse * 0.35F;
        this.leftLeg.xRot = counter * 0.35F;
        this.rightLeg.yRot = 0.005F;
        this.leftLeg.yRot = 0.005F;
    }

    /**
     * 专属唱片的舞步：把「扭腰」与「疯狂摇头」按固定片段轮流播放，像一段小小的舞蹈编排。
     * 片段长度由 {@link XiaoxiBalance#THEME_DANCE_SEGMENT_TICKS} 控制。
     * 若只想保留其中一个：把下面 if/else 里不需要的那一支删掉即可；想完全回退，删掉 setupAnim 的专属唱片分支。
     */
    private void animateThemeDance(float ageInTicks) {
        int segment = (int) (ageInTicks / XiaoxiBalance.THEME_DANCE_SEGMENT_TICKS) % 2;
        if (segment == 0) {
            animateHipSway(ageInTicks);
        } else {
            animateHeadShake(ageInTicks);
        }
    }

    /**
     * 疯狂摇头：仅在专属唱片播放时出现。以头部高速左右甩动为主，
     * 身体与双手反向小幅摆动做支撑，做出「上头」的疯狂感。
     * 幅度 / 速度取 {@link XiaoxiBalance} 的 HEAD_SHAKE_* 常量，方便微调。
     */
    private void animateHeadShake(float ageInTicks) {
        float t = ageInTicks * XiaoxiBalance.HEAD_SHAKE_SPEED;
        float yaw = Mth.sin(t) * XiaoxiBalance.HEAD_SHAKE_YAW;
        float tilt = Mth.cos(t * 2.0F) * XiaoxiBalance.HEAD_SHAKE_TILT;

        // 头：高频左右甩动 + 侧倾抖动 + 轻微点头。
        this.head.yRot = yaw;
        this.head.zRot = tilt;
        this.head.xRot = -0.12F + Mth.sin(t * 2.0F) * 0.06F;

        // 身体反向小幅摆动，给甩头一个支点。
        this.body.yRot = -yaw * 0.2F;
        this.body.zRot = tilt * 0.3F;
        this.body.xRot = XiaoxiBalance.HIP_SWAY_FORWARD;

        // 双手举高随头摇摆。
        this.rightArm.xRot = -1.9F + Mth.sin(t) * 0.4F;
        this.leftArm.xRot = -1.9F - Mth.sin(t) * 0.4F;
        this.rightArm.zRot = -0.7F + tilt * 0.3F;
        this.leftArm.zRot = 0.7F + tilt * 0.3F;

        // 双腿小幅度交替点地。
        this.rightLeg.xRot = Mth.sin(t) * 0.1F;
        this.leftLeg.xRot = -Mth.sin(t) * 0.1F;
    }

    /**
     * 扭腰舞：仅在专属唱片播放时替换默认跳舞动作。
     * 核心是腰部（body）左右拧转 + 反向侧倾，配合双手叉腰与双腿交替承重，
     * 做出「扭腰」的律动感；所有幅度 / 速度都取自 {@link XiaoxiBalance} 的 HIP_SWAY_* 常量，方便微调。
     * 回退方式：删掉 setupAnim 里 isThemeDiscPlaying() 那一支即可，原 animateDance 未改动。
     */
    private void animateHipSway(float ageInTicks) {
        float t = ageInTicks * XiaoxiBalance.HIP_SWAY_SPEED;
        float twist = Mth.sin(t) * XiaoxiBalance.HIP_SWAY_TWIST;
        float lean = Mth.sin(t + (float) Math.PI * 0.5F) * XiaoxiBalance.HIP_SWAY_LEAN;
        float bob = Mth.cos(t * 2.0F) * XiaoxiBalance.HIP_SWAY_BOB;

        // 腰：绕 Y 轴拧转（肩膀甩向两侧），叠加侧倾与微小前倾，就是「扭」的来源。
        this.body.yRot = twist;
        this.body.zRot = lean;
        this.body.xRot = XiaoxiBalance.HIP_SWAY_FORWARD + bob;

        // 头随腰摆动，慢半拍、幅度略小，看起来更自然。
        this.head.yRot = Mth.sin(t - 0.5F) * XiaoxiBalance.HIP_SWAY_TWIST * 0.6F;
        this.head.zRot = -lean * 0.5F;
        this.head.xRot = -bob * 0.5F - 0.08F;

        // 双手叉腰：手臂前抬并向外张开，随节拍前后推拉。
        this.rightArm.xRot = -1.1F + Mth.sin(t) * 0.3F;
        this.leftArm.xRot = -1.1F - Mth.sin(t) * 0.3F;
        this.rightArm.zRot = -0.55F + lean * 0.5F;
        this.leftArm.zRot = 0.55F + lean * 0.5F;

        // 双腿交替承重：重心偏向一侧时该侧腿绷直，另一侧微屈，腰部拧转同步带到腿上。
        this.rightLeg.xRot = 0.1F - Mth.sin(t) * 0.2F;
        this.leftLeg.xRot = 0.1F + Mth.sin(t) * 0.2F;
        this.rightLeg.zRot = -lean * 0.6F;
        this.leftLeg.zRot = -lean * 0.6F;
        this.rightLeg.yRot = twist * 0.3F;
        this.leftLeg.yRot = twist * 0.3F;
    }

    private void animateSitting() {
        this.rightArm.xRot = -0.5F;
        this.leftArm.xRot = -0.5F;
        // 双腿折成水平（-90°）。若小于 90°（腿往下斜），脚尖会探到髋部以下，
        // 即便渲染层整体下移也会插进地面；水平时腿底恰好是一道平面，配合下移可稳稳贴地。
        this.rightLeg.xRot = -1.5708F;
        this.leftLeg.xRot = -1.5708F;
        this.head.xRot = 0.12F;
    }
}
