#version 330

#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:dynamictransforms.glsl>

uniform sampler2D Sampler0;

in float sphericalVertexDistance;
in float cylindricalVertexDistance;
in vec2 texCoord0;
in vec4 vertexColor;

out vec4 fragColor;

void main() {
    vec4 tex = texture(Sampler0, texCoord0);
    if (tex.a < 0.02) {
        discard;
    }

    // Собственный шейдер магии: яркое ядро, мягкий ореол и пульсация по UV.
    float radius = distance(texCoord0, vec2(0.5));
    float halo = 1.0 + 0.45 * (1.0 - clamp(radius * 2.0, 0.0, 1.0));
    vec3 glow = pow(tex.rgb, vec3(0.7)) * 1.4 * halo;
    vec4 color = vec4(glow * vertexColor.rgb, tex.a * vertexColor.a) * ColorModulator;

    fragColor = apply_fog(color, sphericalVertexDistance, cylindricalVertexDistance,
            FogEnvironmentalStart, FogEnvironmentalEnd,
            FogRenderDistanceStart, FogRenderDistanceEnd, FogColor);
}
