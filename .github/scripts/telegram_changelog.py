"""Prints one version's CHANGELOG.md section as Telegram HTML (max 4096 chars per message).

Usage: python3 telegram_changelog.py <version> <release-url>
"""
import html
import re
import sys

LIMIT = 4000  # Telegram allows 4096; leave room for the link line


def section(text, version):
    """The lines under '## <version> ...' up to the next '## ' heading."""
    lines, inside = [], False
    for line in text.splitlines():
        if line.startswith("## "):
            if inside:
                break
            inside = line[3:].split(" ")[0] == version
            continue
        if inside:
            lines.append(line)
    return "\n".join(lines).strip()


def to_html(markdown):
    out = []
    for line in markdown.splitlines():
        line = html.escape(line, quote=False)
        line = re.sub(r"\[([^\]]+)\]\((https?://[^)\s]+)\)", r'<a href="\2">\1</a>', line)
        line = re.sub(r"\*\*(.+?)\*\*", r"<b>\1</b>", line)
        line = re.sub(r"`([^`]+)`", r"<code>\1</code>", line)
        if line.startswith("### "):
            line = "\n<b>" + line[4:] + "</b>"
        elif line.startswith("- "):
            line = "• " + line[2:]
        out.append(line)
    return re.sub(r"\n{3,}", "\n\n", "\n".join(out)).strip()


def message(changelog, version, url, title):
    body = to_html(section(changelog, version))
    head = "<b>" + html.escape(title, quote=False) + "</b>\n\n"
    tail = '\n\n<a href="' + html.escape(url) + '">Full release notes</a>'
    room = LIMIT - len(head) - len(tail)
    if len(body) > room:
        # cut at a line break, never inside a tag
        body = body[:room].rsplit("\n", 1)[0] + "\n…"
    return head + body + tail


if __name__ == "__main__":
    version, url = sys.argv[1], sys.argv[2]
    title = sys.argv[3] if len(sys.argv) > 3 else "Release " + version
    with open("CHANGELOG.md", encoding="utf-8") as f:
        text = f.read()
    if not section(text, version):
        sys.exit("No CHANGELOG.md section for " + version)
    print(message(text, version, url, title))
