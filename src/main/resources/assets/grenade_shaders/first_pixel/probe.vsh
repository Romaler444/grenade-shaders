#version 330
// SPDX-License-Identifier: Apache-2.0

void main() {
    // One oversized triangle covers the entire target.
    vec2 corner = vec2((gl_VertexIndex << 1) & 2, gl_VertexIndex & 2);
    gl_Position = vec4(corner * 2.0 - 1.0, 0.0, 1.0);
}
