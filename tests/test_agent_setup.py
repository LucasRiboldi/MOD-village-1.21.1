"""O agente novo acha tudo o que as instruções citam (guia: docs/agentes/Como-trabalhar-com-o-autor.md).

Toda skill que CLAUDE.md (§2.1 e §3) e AGENTS.md (Skills) mandam usar existe no repositório ou vem de um plugin
listado em config/agent/external-skills.txt; o guia e a configuração global versionada existem; e
scripts/agent_setup.sh instala a configuração numa pasta HOME vazia sem apagar nada.
"""
import os
import pathlib
import re
import shutil
import subprocess
import tempfile
import unittest

ROOT = pathlib.Path(__file__).resolve().parent.parent
SKILL_NAME = re.compile(r"`([a-z0-9]+(?:-[a-z0-9]+)+(?::[a-z0-9]+(?:-[a-z0-9]+)*)?|[a-z0-9]+:[a-z0-9]+(?:-[a-z0-9]+)+)`")


def _section(text, start, end):
    """O trecho de {@code text} entre o título {@code start} e o primeiro título {@code end} depois dele."""
    begin = text.index(start)
    stop = text.find(end, begin + len(start))
    return text[begin:stop if stop != -1 else len(text)]


def cited_skills():
    claude = (ROOT / "CLAUDE.md").read_text(encoding="utf-8")
    agents = (ROOT / "AGENTS.md").read_text(encoding="utf-8")
    text = _section(claude, "### 2.1 Workflow por etapa", "### 2.2") \
        + _section(claude, "## 3. Skills a priorizar", "\n@") \
        + _section(agents, "## Skills", "\n# ")
    return sorted(set(SKILL_NAME.findall(text)))


def external_skills():
    lines = (ROOT / "config/agent/external-skills.txt").read_text(encoding="utf-8").splitlines()
    return {line.split()[0] for line in lines if line.strip() and not line.startswith("#")}


def skill_exists(name):
    if name in external_skills():
        return True
    return any((ROOT / folder / name / "SKILL.md").is_file()
               for folder in (".claude/skills", ".agents/skills", "docs/archive/skills"))


class CitedSkillsTest(unittest.TestCase):

    def test_the_instructions_cite_the_skills_of_each_stage(self):
        cited = cited_skills()
        for name in ("minecraft-code-research", "minecraft-testing", "fabric-development", "vc-log-driven-fix"):
            self.assertIn(name, cited)

    def test_every_cited_skill_exists_or_comes_from_a_listed_plugin(self):
        missing = [name for name in cited_skills() if not skill_exists(name)]
        self.assertEqual([], missing, "skills citadas que nenhum agente novo acharia")

    def test_a_skill_that_does_not_exist_is_caught(self):
        self.assertFalse(skill_exists("debugging-strategies"))


class AgentConfigTest(unittest.TestCase):

    def test_the_guide_and_the_global_rules_are_versioned(self):
        for path in ("docs/agentes/Como-trabalhar-com-o-autor.md", "config/agent/claude-global/CLAUDE.md",
                     ".claude/skills/model-effort-router/SKILL.md"):
            self.assertTrue((ROOT / path).is_file(), path)

    def test_every_topic_the_global_rules_point_to_is_versioned(self):
        text = (ROOT / "config/agent/claude-global/CLAUDE.md").read_text(encoding="utf-8")
        topics = set(re.findall(r"~/\.claude/topics/([a-z0-9-]+\.md)", text))
        self.assertTrue(topics)
        for topic in topics:
            self.assertTrue((ROOT / "config/agent/claude-global/topics" / topic).is_file(), topic)

    def test_the_handoff_points_to_the_guide(self):
        for path in ("AGENTS.md", "HANDOFF.md", "CLAUDE.md"):
            self.assertTrue("Como-trabalhar-com-o-autor.md" in (ROOT / path).read_text(encoding="utf-8"), path)


@unittest.skipUnless(shutil.which("bash"), "sem bash")
class AgentSetupScriptTest(unittest.TestCase):

    def run_setup(self, home, *args):
        env = dict(os.environ, HOME=home)
        return subprocess.run([shutil.which("bash"), "scripts/agent_setup.sh", *args], env=env, cwd=ROOT,
                              capture_output=True, text=True, encoding="utf-8", check=True).stdout

    def test_without_apply_nothing_changes(self):
        with tempfile.TemporaryDirectory() as home:
            self.run_setup(home)
            self.assertFalse(pathlib.Path(home, ".claude").exists())

    def test_apply_installs_and_keeps_a_different_file(self):
        with tempfile.TemporaryDirectory() as home:
            self.run_setup(home, "--apply")
            rules = pathlib.Path(home, ".claude/CLAUDE.md")
            self.assertEqual((ROOT / "config/agent/claude-global/CLAUDE.md").read_bytes(), rules.read_bytes())
            self.assertTrue(pathlib.Path(home, ".claude/skills/model-effort-router/SKILL.md").is_file())

            rules.write_text("regra minha\n", encoding="utf-8")
            self.run_setup(home, "--apply")
            self.assertEqual("regra minha\n", rules.read_text(encoding="utf-8"))

            self.run_setup(home, "--apply", "--force")
            self.assertEqual((ROOT / "config/agent/claude-global/CLAUDE.md").read_bytes(), rules.read_bytes())
            self.assertEqual(1, len(list(pathlib.Path(home, ".claude").glob("CLAUDE.md.bak-*"))))


if __name__ == "__main__":
    unittest.main()
