#version 330
#extension GL_ARB_separate_shader_objects : require
// SPDX-License-Identifier: Apache-2.0

uniform sampler2D Scene;
layout(location = 0) out vec4 result;

void main() {
    // Identity fallback. A visible tint must come from the MSL override.
    result = texelFetch(Scene, ivec2(gl_FragCoord.xy), 0);
}
