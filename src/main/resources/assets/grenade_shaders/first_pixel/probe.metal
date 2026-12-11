// SPDX-License-Identifier: Apache-2.0
#include <metal_stdlib>
using namespace metal;

// Input and output are RGBA8_UNORM carrying display-encoded sRGB values.
// Read the matching pixel in texture coordinates, independent of vertex UVs.
fragment float4 main0(float4 position [[position]],
                      texture2d<float, access::read> scene [[texture(0)]]) {
    const uint2 pixel = uint2(position.xy);
    if (pixel.x >= scene.get_width() || pixel.y >= scene.get_height()) {
        discard_fragment();
    }
    const float4 color = scene.read(pixel);
    const float3 linear = select(color.rgb / 12.92f,
                                pow((color.rgb + 0.055f) / 1.055f, float3(2.4f)),
                                color.rgb > 0.04045f);
    const float3 tinted = clamp(linear * float3(1.20f, 0.65f, 0.85f), 0.0f, 1.0f);
    const float3 srgb = select(12.92f * tinted,
                              1.055f * pow(tinted, float3(1.0f / 2.4f)) - 0.055f,
                              tinted > 0.0031308f);
    return float4(srgb, color.a);
}
