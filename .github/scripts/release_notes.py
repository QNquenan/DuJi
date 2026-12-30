import re
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

tag = sys.argv[1]
if not re.fullmatch(r"v[1-9][0-9]{0,2}(?:\.(?:0|[1-9][0-9]{0,2})){2}", tag):
    sys.exit("Expected a stable version tag such as v1.0.0")

gradle = Path("app/build.gradle.kts").read_text(encoding="utf-8")
if f'val releaseVersion = "{tag[1:]}"' not in gradle:
    sys.exit("Tag does not match releaseVersion")

resources = ET.parse("app/src/main/res/values-zh/changelog.xml")
key = "changelog_" + tag[1:].replace(".", "_")
items = resources.findall(f"./string-array[@name='{key}']/item")
if not items:
    sys.exit(f"Missing release notes for {tag}")
for item in items:
    print("- " + "".join(item.itertext()).strip())
