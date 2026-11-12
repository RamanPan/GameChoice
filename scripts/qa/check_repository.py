"""Check Git candidate files, including untracked files, for common secrets and whitespace."""
import re
import subprocess
import sys
import zipfile
from pathlib import Path

tracked = subprocess.check_output(["git", "ls-files", "-z"]).decode().split("\0")
visible = subprocess.check_output(
    ["git", "ls-files", "--cached", "--others", "--exclude-standard", "-z"]
).decode().split("\0")
paths = sorted(set(filter(None, visible)))
patterns = {
    "private-key": r"-----BEGIN (?:RSA |EC |OPENSSH )?PRIVATE KEY-----",
    "aws-access-key": r"\b(?:AKIA|ASIA)[A-Z0-9]{16}\b",
    "github-token": r"\b(?:gh[pousr]_[A-Za-z0-9]{30,}|github_pat_[A-Za-z0-9_]{40,})\b",
    "jwt-token": r"\beyJ[A-Za-z0-9_-]{8,}\.[A-Za-z0-9_-]{8,}\.[A-Za-z0-9_-]{8,}\b",
    "credential-in-url": r"(?:postgres(?:ql)?|https?)://[^\s/:]+:[^\s/@]+@",
}
local_values=[]
if Path('.env').exists():
    for line in Path('.env').read_text(encoding='utf-8').splitlines():
        key,separator,value=line.partition('=')
        if separator and key in {'JWT_SECRET','POSTGRES_PASSWORD','DB_PASSWORD'} and value:
            local_values.append(value)
issues = []
text_count = 0
for name in paths:
    path = Path(name)
    if path.suffix == ".docx":
        with zipfile.ZipFile(path) as document:
            text = document.read("word/document.xml").decode("utf-8")
    else:
        try:
            text = path.read_text(encoding="utf-8")
        except UnicodeDecodeError:
            continue
        text_count += 1
        for number, line in enumerate(text.splitlines(), 1):
            if line.rstrip(" \t") != line:
                issues.append(f"whitespace:{name}:{number}")
        if text and not text.endswith("\n"):
            issues.append(f"missing-final-newline:{name}")
    if any(value in text for value in local_values):
        issues.append(f"actual-local-secret:{name}")
    for label, pattern in patterns.items():
        if re.search(pattern, text):
            issues.append(f"{label}:{name}")
    for number, line in enumerate(text.splitlines(), 1):
        match = re.search(
            r"(?i)^\s*(?:password|secret|jwt[_-]?secret|db[_-]?password)\s*[:=]\s*(\S+)",
            line,
        )
        if match and not match.group(1).startswith(("${", "<", '"${', "'${")):
            issues.append(f"literal-secret:{name}:{number}")

print(f"Tracked files: {len(list(filter(None, tracked)))}")
print(f"Tracked + untracked non-ignored files checked: {len(paths)}")
print(f"Text files checked for whitespace: {text_count}; DOCX scanned as XML")
for issue in issues:
    print(issue)
if issues:
    sys.exit(1)
print("No secret patterns, literal configuration secrets, or whitespace errors found.")
