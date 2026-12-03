package com.magicalmod.boss;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * Модель босса, перенесённая из Blockbench-файла {@code void_lich_boss.bbmodel}.
 *
 * <p>Координаты Blockbench (Y вверх, стопы в y=0) переведены в пространство моделей Minecraft
 * (Y вниз, стопы в y=24): {@code yMc = 24 - yBb}. Повороты X и Z при этом меняют знак.
 * Пить развёрнута на 180° по Y рендером, ось Z оставлена как в Blockbench.
 */
public final class ArchmageBossModel extends EntityModel<ArchmageBossRenderer.ArchmageRenderState> {
    private static final float DEG_TO_RAD = (float) Math.PI / 180.0F;
    private static final float PI = (float) Math.PI;
    /** Model-space Y corresponding to Blockbench y=0 (feet). */
    private static final float ROOT_Y = 24.0F;

    private final ModelPart root;
    private final ModelPart torso;
    private final ModelPart head;
    private final ModelPart leftArm;
    private final ModelPart rightArm;
    private final ModelPart tailCloak;
    private final ModelPart voidCore;
    private final ModelPart hornL;
    private final ModelPart hornR;

    /** Смена castId с сервера запускает новую анимацию; всё остальное считается локально. */
    private int lastCastId = -1;
    private float castStartTick = 0.0F;

    public ArchmageBossModel(ModelPart root) {
        super(root);
        this.root = root.getChild("root");
        this.torso = this.root.getChild("torso");
        this.head = this.torso.getChild("head");
        this.leftArm = this.torso.getChild("left_arm");
        this.rightArm = this.torso.getChild("right_arm");
        this.tailCloak = this.root.getChild("tail_cloak");
        this.voidCore = this.torso.getChild("void_core");
        this.hornL = this.head.getChild("floating_horn_l");
        this.hornR = this.head.getChild("floating_horn_r");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition meshRoot = mesh.getRoot();

        // Blockbench root bone: pivot (0, 0, 0) -> model (0, 24, 0).
        PartDefinition root = meshRoot.addOrReplaceChild("root", CubeListBuilder.create(),
                PartPose.offset(0.0F, ROOT_Y, 0.0F));

        // Torso: Blockbench pivot (0, 46, 0); offset from root is -46 by Y (flipped).
        PartDefinition torso = root.addOrReplaceChild("torso", CubeListBuilder.create()
                .texOffs(64, 0)
                .addBox(-18.0F, -18.0F, -10.0F, 36.0F, 18.0F, 20.0F, CubeDeformation.NONE),
                PartPose.offset(0.0F, -46.0F, 0.0F));

        // Rotated elements get their own pivot (Blockbench element "origin").
        torso.addOrReplaceChild("void_core", CubeListBuilder.create()
                        .texOffs(0, 32)
                        .addBox(-5.0F, -5.0F, -5.0F, 10.0F, 10.0F, 10.0F, CubeDeformation.NONE),
                PartPose.offsetAndRotation(0.0F, -7.0F, 0.0F,
                        rad(-45.0F), rad(45.0F), 0.0F));
        torso.addOrReplaceChild("rib_plate_l", CubeListBuilder.create()
                        .texOffs(64, 28)
                        .addBox(-3.0F, -8.0F, -2.0F, 6.0F, 15.0F, 4.0F, CubeDeformation.NONE),
                PartPose.offsetAndRotation(11.0F, -6.0F, -10.0F,
                        0.0F, rad(-15.0F), 0.0F));
        torso.addOrReplaceChild("rib_plate_r", CubeListBuilder.create()
                        .texOffs(64, 28)
                        .addBox(-3.0F, -8.0F, -2.0F, 6.0F, 15.0F, 4.0F, CubeDeformation.NONE),
                PartPose.offsetAndRotation(-11.0F, -6.0F, -10.0F,
                        0.0F, rad(15.0F), 0.0F));

        // Head: Blockbench pivot (0, 64, 0), i.e. +18 above the torso pivot.
        PartDefinition head = torso.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 0)
                        .addBox(-7.0F, -16.0F, -7.0F, 14.0F, 16.0F, 14.0F, CubeDeformation.NONE)
                        .texOffs(0, 0)
                        .addBox(-11.0F, -22.0F, -10.0F, 22.0F, 24.0F, 20.0F,
                                new CubeDeformation(0.5F)),
                PartPose.offset(0.0F, -18.0F, 0.0F));

        head.addOrReplaceChild("floating_horn_l", CubeListBuilder.create()
                        .texOffs(48, 0)
                        .addBox(-2.0F, -14.0F, -2.0F, 4.0F, 14.0F, 4.0F, CubeDeformation.NONE),
                PartPose.offsetAndRotation(15.0F, -10.0F, 0.0F,
                        0.0F, 0.0F, rad(12.0F)));
        head.addOrReplaceChild("floating_horn_r", CubeListBuilder.create()
                        .texOffs(48, 0)
                        .addBox(-2.0F, -14.0F, -2.0F, 4.0F, 14.0F, 4.0F, CubeDeformation.NONE),
                PartPose.offsetAndRotation(-15.0F, -10.0F, 0.0F,
                        0.0F, 0.0F, rad(-12.0F)));

        // Arms: Blockbench pivots (+/-22, 60, 0), +14 above the torso pivot.
        PartDefinition leftArm = torso.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(0, 56)
                        .addBox(-4.0F, -6.0F, -8.0F, 16.0F, 16.0F, 16.0F, CubeDeformation.NONE)
                        .texOffs(32, 56)
                        .addBox(-1.0F, 14.0F, -5.0F, 10.0F, 24.0F, 10.0F, CubeDeformation.NONE)
                        .texOffs(0, 80)
                        .addBox(-2.0F, 40.0F, -6.0F, 12.0F, 12.0F, 12.0F, CubeDeformation.NONE)
                        .texOffs(48, 88)
                        .addBox(-2.0F, 52.0F, -5.0F, 3.0F, 8.0F, 3.0F, CubeDeformation.NONE)
                        .addBox(7.0F, 52.0F, -5.0F, 3.0F, 8.0F, 3.0F, CubeDeformation.NONE),
                PartPose.offset(22.0F, -14.0F, 0.0F));

        PartDefinition rightArm = torso.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(0, 56)
                        .addBox(-12.0F, -6.0F, -8.0F, 16.0F, 16.0F, 16.0F, CubeDeformation.NONE)
                        .texOffs(32, 56)
                        .addBox(-9.0F, 14.0F, -5.0F, 10.0F, 24.0F, 10.0F, CubeDeformation.NONE)
                        .texOffs(0, 80)
                        .addBox(-10.0F, 40.0F, -6.0F, 12.0F, 12.0F, 12.0F, CubeDeformation.NONE)
                        .texOffs(48, 88)
                        .addBox(-10.0F, 52.0F, -5.0F, 3.0F, 8.0F, 3.0F, CubeDeformation.NONE)
                        .addBox(-1.0F, 52.0F, -5.0F, 3.0F, 8.0F, 3.0F, CubeDeformation.NONE),
                PartPose.offset(-22.0F, -14.0F, 0.0F));

        // Cloak: Blockbench pivot (0, 46, 0), same height as the torso pivot.
        root.addOrReplaceChild("tail_cloak", CubeListBuilder.create()
                        .texOffs(64, 48)
                        .addBox(-9.0F, 0.0F, -7.0F, 18.0F, 12.0F, 14.0F, CubeDeformation.NONE)
                        .texOffs(64, 64)
                        .addBox(-10.0F, 12.0F, -8.0F, 20.0F, 26.0F, 2.0F, CubeDeformation.NONE)
                        .texOffs(84, 64)
                        .addBox(-12.0F, 12.0F, 6.0F, 24.0F, 28.0F, 2.0F, CubeDeformation.NONE)
                        .texOffs(108, 64)
                        .addBox(8.0F, 12.0F, -7.0F, 2.0F, 24.0F, 14.0F, CubeDeformation.NONE)
                        .addBox(-10.0F, 12.0F, -7.0F, 2.0F, 24.0F, 14.0F, CubeDeformation.NONE),
                PartPose.offset(0.0F, -46.0F, 0.0F));

        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public void setupAnim(ArchmageBossRenderer.ArchmageRenderState state) {
        super.setupAnim(state); // сброс к запечённой позе

        float seconds = state.ageInTicks / 20.0F;
        float time = seconds * (state.phase >= 3 ? 1.5F : 1.0F);

        // Не-ванильный idle: 4-секундный цикл с плавной кривой и парением.
        float idle = time % 4.0F;
        this.root.y = ROOT_Y - curve3(idle, 0.0F, 3.0F) + sin(time * 1.3F) * 0.8F;
        this.torso.xRot = radX(curve3(idle, 2.0F, -2.0F));
        this.leftArm.xRot = radX(curve3(idle, 0.0F, 5.0F));
        this.leftArm.zRot = radZ(curve3(idle, -5.0F, -10.0F));
        this.rightArm.xRot = radX(curve3(idle, 0.0F, 5.0F));
        this.rightArm.zRot = radZ(curve3(idle, 5.0F, 10.0F));
        this.tailCloak.xRot = radX(curve3(idle, 5.0F, 12.0F))
                + radX(sin(time * 1.8F) * (state.phase >= 3 ? 8.0F : 4.0F));

        // Плавающие рога и вращающееся ядро — своя анимация, не ванильная.
        this.hornL.y = -10.0F + sin(time * 2.1F) * 1.6F;
        this.hornR.y = -10.0F + sin(time * 2.1F + 1.7F) * 1.6F;
        this.hornL.zRot += rad(sin(time * 1.1F) * 5.0F);
        this.hornR.zRot -= rad(sin(time * 1.1F + 1.7F) * 5.0F);
        this.voidCore.xRot += rad(time * 22.0F);
        this.voidCore.zRot += rad(time * 13.0F);
        float corePulse = 1.0F + sin(time * (state.phase >= 3 ? 8.0F : 4.0F)) * 0.12F;
        if (state.shieldActive) corePulse += 0.35F;
        this.voidCore.xScale = corePulse;
        this.voidCore.yScale = corePulse;
        this.voidCore.zScale = corePulse;

        // Каст синхронизирован с сервером: id меняется в момент способности.
        if (state.castId != this.lastCastId) {
            this.lastCastId = state.castId;
            this.castStartTick = state.ageInTicks;
        }
        if (state.castId > 0) {
            float castT = (state.ageInTicks - this.castStartTick) / 20.0F;
            float duration = castDuration(state.castKind);
            if (castT >= 0.0F && castT < duration) {
                applyCast(state.castKind, castT / duration);
            }
        }

        this.head.xRot += state.xRot * DEG_TO_RAD;
        this.head.yRot += state.yRot * DEG_TO_RAD;
    }

    /** Разные позы для каждой способности босса. u — нормализованное время 0..1. */
    private void applyCast(int kind, float u) {
        float a = envelope(u, 0.22F, 0.72F);
        float w = wave(u, 3.0F) * a;
        switch (kind) {
            case 1 -> { // стихии: выброс двумя руками
                this.leftArm.xRot += radX(-48.0F * a);
                this.rightArm.xRot += radX(-48.0F * a);
                this.leftArm.zRot += radZ(-42.0F * a);
                this.rightArm.zRot += radZ(42.0F * a);
                this.head.xRot += radX(-18.0F * a);
                this.torso.xRot += radX(-7.0F * a);
                this.root.y += 2.0F * a;
            }
            case 2 -> { // барьер: руки в стороны, грудь вперёд
                this.leftArm.zRot += radZ(-78.0F * a);
                this.rightArm.zRot += radZ(78.0F * a);
                this.leftArm.xRot += radX(-24.0F * a);
                this.rightArm.xRot += radX(-24.0F * a);
                this.torso.xRot += radX(-10.0F * a);
                this.tailCloak.xRot += radX(22.0F * a);
                this.voidCore.xScale *= 1.0F + 0.4F * a;
                this.voidCore.yScale *= 1.0F + 0.4F * a;
                this.voidCore.zScale *= 1.0F + 0.4F * a;
            }
            case 3 -> { // телепорт: одна рука вверх, зависание
                this.leftArm.xRot += radX(-96.0F * a);
                this.rightArm.xRot += radX(30.0F * a);
                this.head.yRot += rad(sin(u * PI * 4.0F) * 18.0F * a);
                this.root.y += 4.0F * a;
                this.tailCloak.zRot += radZ(14.0F * a);
            }
            case 4 -> { // призыв: руки вниз-в стороны, подскок
                this.leftArm.zRot += radZ(-92.0F * a);
                this.rightArm.zRot += radZ(92.0F * a);
                this.head.xRot += radX(26.0F * a);
                this.root.y += -1.5F * a + 2.0F * Math.abs(w);
                this.tailCloak.xRot += radX(18.0F * a);
            }
            case 5 -> { // руна: указательная рука вниз, поворот корпуса
                this.rightArm.xRot += radX(72.0F * a);
                this.torso.yRot += rad(24.0F * a);
                this.head.xRot += radX(16.0F * a);
                this.root.y += 1.5F * a;
            }
            case 6 -> { // смена фазы: widest pose, подъём, вспышки ядра
                this.leftArm.zRot += radZ(-112.0F * a);
                this.rightArm.zRot += radZ(112.0F * a);
                this.leftArm.xRot += radX(-30.0F * a);
                this.rightArm.xRot += radX(-30.0F * a);
                this.head.xRot += radX(-34.0F * a);
                this.tailCloak.xRot += radX(34.0F * a);
                this.root.y += 5.0F * a;
                float flash = 1.0F + Math.abs(w) * 0.8F;
                this.voidCore.xScale *= flash;
                this.voidCore.yScale *= flash;
                this.voidCore.zScale *= flash;
            }
            default -> { }
        }
    }

    private static float castDuration(int kind) {
        return switch (kind) {
            case 1 -> 1.4F;
            case 2 -> 1.2F;
            case 3 -> 1.6F;
            case 4 -> 1.8F;
            case 5 -> 1.4F;
            case 6 -> 2.0F;
            default -> 0.0F;
        };
    }

    /** Плавное появление и затухание позы: a=0 в начале/конце, a=1 в середине. */
    private static float envelope(float u, float rise, float fall) {
        return smoothstep(0.0F, rise, u) * (1.0F - smoothstep(fall, 1.0F, u));
    }

    private static float smoothstep(float edge0, float edge1, float x) {
        float t = Math.max(0.0F, Math.min(1.0F, (x - edge0) / Math.max(0.0001F, edge1 - edge0)));
        return t * t * (3.0F - 2.0F * t);
    }

    private static float wave(float u, float cycles) {
        return sin(u * PI * cycles) * (1.0F - u);
    }

    private static float sin(float x) {
        return (float) Math.sin(x);
    }

    /** Linear interpolation of a 4-second animation with keys at 0, 2 and 4 seconds. */
    private static float curve3(float t, float a, float b) {
        float u = t % 4.0F;
        return u < 2.0F ? a + (b - a) * (u * 0.5F) : b + (a - b) * ((u - 2.0F) * 0.5F);
    }

    private static float rad(float bedrockDegrees) {
        return bedrockDegrees * DEG_TO_RAD;
    }

    /** Mirrored Y inverts rotations around X and Z. */
    private static float radX(float bedrockDegrees) {
        return -rad(bedrockDegrees);
    }

    /** Mirrored Y inverts rotations around X and Z. */
    private static float radZ(float bedrockDegrees) {
        return -rad(bedrockDegrees);
    }
}
