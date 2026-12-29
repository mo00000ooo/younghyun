"""사용자가 보낸 프롬프트를 prompts/prompt-log.md에 덧붙이는 UserPromptSubmit 훅.

표준 출력은 AI의 문맥에 들어가므로 아무것도 출력하지 않는다.
"""
import json
import os
import re
import sys
from datetime import datetime
from pathlib import Path

# 사람이 쓴 프롬프트가 아니라 앱이 자동으로 보내는 메시지
AUTOMATED = ("<task-notification>", "<side-sessions-event>", "<ci-monitor-event>")


def clean(prompt):
    """앱이 붙인 태그를 걷어내고 사용자가 보낸 내용만 남긴다."""
    text = re.sub(r"<system-reminder>.*?</system-reminder>", "", prompt, flags=re.S)
    text = re.sub(r"<pasted_content[^>]*>", "[붙여넣은 내용 시작]", text)
    text = re.sub(r"</pasted_content[^>]*>", "[붙여넣은 내용 끝]", text)
    return text.strip()


def format_entry(prompt, when, note=""):
    # 프롬프트 안에 코드 블록이 있어도 깨지지 않도록 더 긴 울타리를 쓴다.
    longest = max((len(run) for run in re.findall(r"`+", prompt)), default=0)
    fence = "`" * max(3, longest + 1)
    heading = f"## {when:%Y-%m-%d %H:%M:%S}{note}"
    return f"\n{heading}\n\n{fence}text\n{prompt}\n{fence}\n"


def main():
    prompt = clean(json.loads(sys.stdin.buffer.read().decode("utf-8"))["prompt"])
    if not prompt or prompt.startswith(AUTOMATED):
        return
    log = Path(os.environ["CLAUDE_PROJECT_DIR"]) / "prompts" / "prompt-log.md"
    log.parent.mkdir(exist_ok=True)
    with log.open("a", encoding="utf-8") as f:
        f.write(format_entry(prompt, datetime.now()))


if __name__ == "__main__":
    main()
