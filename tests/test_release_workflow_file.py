"""O release.yml publica o JAR que o CI validou, e não outro compilado na hora (critério R4)."""
import re
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]


class ReleaseWorkflowFile(unittest.TestCase):

    def setUp(self):
        self.release = (ROOT / ".github/workflows/release.yml").read_text(encoding="utf-8")
        self.ci = (ROOT / ".github/workflows/ci.yml").read_text(encoding="utf-8")

    def test_the_release_does_not_build(self):
        self.assertNotIn("gradlew", self.release)

    def test_it_downloads_the_artifact_the_ci_uploads_for_this_commit(self):
        self.assertIn("name: village-colony-${{ github.sha }}", self.ci)
        self.assertRegex(self.release, r'gh run download "\$ci_run" --name "village-colony-\$\{GITHUB_SHA\}"')

    def test_the_checksum_file_is_attached(self):
        create = re.search(r"gh release create .*", self.release).group(0)
        self.assertIn('"${jar}.sha256"', create)


if __name__ == "__main__":
    unittest.main()
