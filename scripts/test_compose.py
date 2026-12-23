"""compose.py on synthetic Gradle output with a known answer."""

import unittest

from compose import problems

WANT = {"androidx-compose": "1.13.1", "compose-multiplatform": "1.13.0"}


def line(project: str, config: str, coord: str, version: str) -> str:
    return f"compose-version {project} {config} {coord} {version}"


class Problems(unittest.TestCase):
    def test_pins_pass(self):
        out = "\n".join([
            line(":app", "debugRuntimeClasspath", "androidx.compose.foundation:foundation", "1.13.1"),
            line(":ds", "jvmRuntimeClasspath", "org.jetbrains.compose.ui:ui", "1.13.0"),
        ])
        self.assertEqual(problems(out, WANT), [])

    def test_a_module_compiled_against_older_compose_fails(self):
        out = "\n".join([
            line(":app", "debugRuntimeClasspath", "androidx.compose.foundation:foundation", "1.13.1"),
            line(":filetree", "debugCompileClasspath", "androidx.compose.foundation:foundation", "1.7.6"),
        ])
        self.assertEqual(
            problems(out, WANT),
            ["androidx-compose 1.7.6 where 1.13.1 is pinned: "
             ":filetree debugCompileClasspath androidx.compose.foundation:foundation"],
        )

    def test_desktop_takes_the_multiplatform_version(self):
        out = "\n".join([
            line(":ds", "jvmRuntimeClasspath", "androidx.compose.runtime:runtime", "1.13.0"),
            line(":ds", "jvmCompileClasspath", "androidx.compose.runtime:runtime", "1.13.1"),
        ])
        self.assertEqual(
            problems(out, WANT),
            ["compose-multiplatform 1.13.1 where 1.13.0 is pinned: "
             ":ds jvmCompileClasspath androidx.compose.runtime:runtime"],
        )

    def test_groups_versioned_apart_are_left_alone(self):
        out = line(":app", "debugRuntimeClasspath", "androidx.compose.material3:material3", "1.5.0")
        self.assertEqual(problems(out, WANT), [])

    def test_many_places_are_cut_short(self):
        out = "\n".join(line(f":m{i}", "debugCompileClasspath", "androidx.compose.ui:ui", "1.7.6") for i in range(5))
        self.assertTrue(problems(out, WANT)[0].endswith(" and 2 more"))


if __name__ == "__main__":
    unittest.main()
