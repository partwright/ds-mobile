"""versions.py on synthetic catalogs with a known answer."""

import tempfile
import unittest
from pathlib import Path

from versions import GRADLE, clashes, gradle, pins

CATALOG = """
[versions]
kotlin = "2.1.0"
[libraries]
bom = { group = "androidx.compose", name = "compose-bom", version = "2024.12.01" }
json = { module = "org.jetbrains.kotlinx:kotlinx-serialization-json", version.ref = "kotlin" }
short = "junit:junit:4.13.2"
[plugins]
kotlin = { id = "org.jetbrains.kotlin.android", version.ref = "kotlin" }
"""


class Pins(unittest.TestCase):
    def test_resolves_every_form(self):
        with tempfile.TemporaryDirectory() as d:
            f = Path(d) / "libs.versions.toml"
            f.write_text(CATALOG)
            self.assertEqual(
                pins(f),
                {
                    "androidx.compose:compose-bom": "2024.12.01",
                    "org.jetbrains.kotlinx:kotlinx-serialization-json": "2.1.0",
                    "junit:junit": "4.13.2",
                    "org.jetbrains.kotlin.android": "2.1.0",
                },
            )


class Gradle(unittest.TestCase):
    def test_reads_the_wrapper(self):
        with tempfile.TemporaryDirectory() as d:
            f = Path(d) / "gradle/wrapper/gradle-wrapper.properties"
            f.parent.mkdir(parents=True)
            f.write_text("distributionBase=GRADLE_USER_HOME\n"
                         "distributionUrl=https\\://services.gradle.org/distributions/gradle-9.8.1-bin.zip\n")
            self.assertEqual(gradle(Path(d)), {GRADLE: "9.8.1"})

    def test_no_wrapper_no_pin(self):
        with tempfile.TemporaryDirectory() as d:
            self.assertEqual(gradle(Path(d)), {})

    def test_wrappers_disagreeing_fail(self):
        got = clashes({"a": {GRADLE: "9.8.1"}, "b": {GRADLE: "9.9.4"}}, {})
        self.assertEqual(got, ["gradle: a 9.8.1, b 9.9.4"])


class Clashes(unittest.TestCase):
    def test_compose_takes_no_override(self):
        bom = "androidx.compose:compose-bom"
        got = clashes({"a": {bom: "1"}, "b": {bom: "2"}}, {"b": {bom: "2"}})
        self.assertEqual(got, [f"b: override {bom} = 2, but Compose takes no override", f"{bom}: a 1, b 2"])

    def test_agreement_passes(self):
        self.assertEqual(clashes({"a": {"k": "1"}, "b": {"k": "1"}}, {}), [])

    def test_unshared_pin_passes(self):
        self.assertEqual(clashes({"a": {"k": "1"}, "b": {"j": "2"}}, {}), [])

    def test_disagreement_fails(self):
        self.assertEqual(clashes({"a": {"k": "1"}, "b": {"k": "2"}}, {}), ["k: a 1, b 2"])

    def test_override_steps_aside(self):
        self.assertEqual(clashes({"a": {"k": "1"}, "b": {"k": "2"}}, {"b": {"k": "2"}}), [])

    def test_override_still_holds_the_others_together(self):
        got = clashes({"a": {"k": "1"}, "b": {"k": "2"}, "c": {"k": "3"}}, {"c": {"k": "3"}})
        self.assertEqual(got, ["k: a 1, b 2"])

    def test_stale_override_fails(self):
        got = clashes({"a": {"k": "1"}, "b": {"k": "1"}}, {"b": {"k": "2"}})
        self.assertEqual(got, ["b: override k = 2, but its catalog has 1"])


if __name__ == "__main__":
    unittest.main()
