import importlib.util
import pathlib
import unittest

spec = importlib.util.spec_from_file_location(
    "check_design_link", pathlib.Path(__file__).with_name("check-design-link.py")
)
module = importlib.util.module_from_spec(spec)
spec.loader.exec_module(module)

SCREEN = "frontend/src/pages/director/Courses.jsx"


class DesignLinkCheckTest(unittest.TestCase):
    def test_screen_change_without_link_or_label_fails(self):
        self.assertIn(SCREEN, module.check([SCREEN], "", []))

    def test_short_design_reference_passes(self):
        body = "Diseño: Gabriel030/agustina-bermejo-design#12"
        self.assertIsNone(module.check([SCREEN], body, []))

    def test_design_pull_request_url_passes(self):
        body = "https://github.com/Gabriel030/agustina-bermejo-design/pull/12"
        self.assertIsNone(module.check([SCREEN], body, []))

    def test_reference_inside_template_comment_does_not_count(self):
        body = "<!-- Gabriel030/agustina-bermejo-design#12 -->"
        self.assertIsNotNone(module.check([SCREEN], body, []))

    def test_exempt_label_passes(self):
        self.assertIsNone(module.check([SCREEN], "", [module.EXEMPT_LABEL]))

    def test_non_screen_changes_pass(self):
        paths = [
            "backend/src/main/java/A.java",
            "frontend/src/api/courses.js",
            "frontend/src/pages/director/Courses.test.jsx",
            "frontend/src/test/render.jsx",
            "frontend/src/features/release-notes/fragments/new-course.md",
        ]
        self.assertIsNone(module.check(paths, "", []))


if __name__ == "__main__":
    unittest.main()
