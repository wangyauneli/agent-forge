"""Output safety filter — removes sensitive internal details before returning to user.

Two-layer defense:
1. System prompt constraints (preventive)
2. Regex-based post-filtering (catch-all)
"""

import re
import logging
from dataclasses import dataclass, field

logger = logging.getLogger(__name__)


# ── Internal terms that must never reach the customer ──
# Add your internal system names, paths, service names here
SENSITIVE_PATTERNS = [
    # Internal system/service names
    r"(?i)\bagent-forge[-\w]*",           # agent-forge-* service names
    r"(?i)\bagentforge\b",                 # AgentForge brand
    r"(?i)\bspring[- ]cloud[- ]gateway\b", # infrastructure
    r"(?i)\blanggraph\b",
    r"(?i)\blangchain\b",
    r"(?i)\bfastapi\b",
    r"(?i)\bspring[- ]boot\b",
    r"(?i)\bmybatis[- ]plus\b",
    r"(?i)\bpgvector\b",
    r"(?i)\bmilvus\b",
    # Internal paths and technical details
    r"(?i)/mcp/tools/\w+/\w+",            # MCP endpoint paths
    r"(?i)/api/knowledge/\w+",             # internal API paths
    r"(?i)\bjava\s*\d+\b",                # Java version mentions
    r"(?i)\bcom\.agentforge\.\w+",         # Java package names
    # Internal error code patterns (example: BANK_TIMEOUT_IMPL_003)
    r"\b[A-Z_]+_IMPL_\d+\b",
    r"\b[A-Z_]+_INT_\d+\b",
    # Internal database/infra references
    r"(?i)\bpostgresql\b",
    r"(?i)\bredis\b",
    r"(?i)\bnginx\b",
    r"(?i)\bdocker\b",
    r"(?i)\bkafka\b",
    r"(?i)\brabbitmq\b",
]

# Replacement mapping for known internal terms
REPLACEMENT_MAP = {
    "银企直联系统": "银企直联系统",       # keep public name
    "银企云服务": "银企云服务",           # keep public name
    "agent-forge-tool-bank": "银企直联诊断服务",
    "agent-forge-knowledge": "知识检索服务",
    "agent-forge-data": "数据查询服务",
}


@dataclass
class SafetyFilter:
    """Post-processing filter that strips sensitive internal details from agent output."""

    patterns: list = field(default_factory=lambda: SENSITIVE_PATTERNS)
    replacements: dict = field(default_factory=lambda: REPLACEMENT_MAP)

    def filter(self, text: str) -> str:
        """Apply all safety filters to the output text."""
        if not text:
            return text

        result = text

        # Step 1: Apply term replacements
        for old, new in self.replacements.items():
            result = result.replace(old, new)

        # Step 2: Apply regex redaction
        for pattern in self.patterns:
            matches = re.findall(pattern, result)
            if matches:
                logger.warning(f"Safety filter redacted: {matches}")
            result = re.sub(pattern, "[已脱敏]", result)

        # Step 3: Clean up artifacts
        result = re.sub(r"\[已脱敏\]\s*[-:：]\s*", "", result)   # remove dangling colons
        result = re.sub(r"(\[已脱敏\]\s*){2,}", "[已脱敏]", result)  # collapse consecutive
        result = re.sub(r"\n{3,}", "\n\n", result)               # collapse blank lines

        return result.strip()


# Singleton
_safety_filter: SafetyFilter | None = None

def get_safety_filter() -> SafetyFilter:
    global _safety_filter
    if _safety_filter is None:
        _safety_filter = SafetyFilter()
    return _safety_filter
