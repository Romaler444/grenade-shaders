"""CPU oracle for the proposed offscreen MSL probe's RGBA8 sRGB contract."""

import re
import unittest
from pathlib import Path


def decode_srgb(value):
    encoded = value / 255
    if encoded <= 0.04045:
        return encoded / 12.92
    return ((encoded + 0.055) / 1.055) ** 2.4


def encode_srgb(value):
    linear = max(0.0, min(1.0, value))
    if linear <= 0.0031308:
        encoded = 12.92 * linear
    else:
        encoded = 1.055 * linear ** (1 / 2.4) - 0.055
    return round(encoded * 255)


def reference_pixel(rgba, gain):
    red, green, blue, alpha = rgba
    rgb = tuple(
        encode_srgb(decode_srgb(value) * scale)
        for value, scale in zip((red, green, blue), gain, strict=True)
    )
    return (*rgb, alpha)


# Row-major input with distinct corners for detecting orientation errors.
PROBE_PIXELS = (
    (255, 0, 0, 255), (10, 11, 12, 0), (0, 0, 0, 64), (0, 255, 0, 255),
    (40, 100, 200, 255), (128, 128, 128, 128), (250, 250, 250, 255), (64, 32, 16, 255),
    (1, 2, 3, 255), (80, 120, 160, 255), (32, 64, 96, 255), (255, 255, 255, 255),
    (0, 0, 255, 255), (12, 200, 40, 64), (16, 32, 64, 192), (255, 255, 0, 255),
)


class ProbeColorTest(unittest.TestCase):
    def test_first_pixel_shader_gain_and_alpha(self):
        shader = Path(__file__).resolve().parents[1] / (
            "src/main/resources/assets/grenade_shaders/first_pixel/probe.metal"
        )
        source = shader.read_text(encoding="utf-8")
        match = re.search(r"linear \* float3\(([^)]+)\)", source)
        self.assertIsNotNone(match)
        gain = tuple(float(channel.strip().removesuffix("f")) for channel in match[1].split(","))
        self.assertEqual(gain, (1.20, 0.65, 0.85))
        self.assertEqual(reference_pixel((128, 128, 128, 64), gain), (139, 105, 119, 64))
        self.assertEqual(reference_pixel((255, 255, 255, 255), gain), (255, 211, 237, 255))
        self.assertEqual(reference_pixel((10, 11, 12, 0), gain), (12, 7, 10, 0))
        self.assertIn("return float4(srgb, color.a);", source)

    def test_identity_round_trips_every_byte(self):
        for value in range(256):
            pixel = (value, value, value, value)
            self.assertEqual(reference_pixel(pixel, (1, 1, 1)), pixel)

    def test_warm_gain_is_linear_and_keeps_alpha(self):
        self.assertEqual(reference_pixel((128, 128, 128, 64), (1.05, 1, 0.95)), (131, 128, 125, 64))

    def test_warm_gain_clamps_highlights(self):
        self.assertEqual(reference_pixel((255, 255, 255, 255), (1.05, 1, 0.95)), (255, 255, 249, 255))
        self.assertEqual(reference_pixel((0, 0, 0, 0), (1.05, 1, 0.95)), (0, 0, 0, 0))

    def test_probe_corners_distinguish_orientation(self):
        self.assertEqual(len(PROBE_PIXELS), 16)
        corners = (PROBE_PIXELS[index] for index in (0, 3, 12, 15))
        self.assertEqual(len({reference_pixel(pixel, (1.05, 1, 0.95)) for pixel in corners}), 4)
