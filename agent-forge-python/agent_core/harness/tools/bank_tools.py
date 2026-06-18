"""Bank enterprise direct connection tools — registered declaratively into the Harness.

These tools call Java MCP Server services via HTTP.
To add a new tool: write a function, decorate with @tool, register in setup_tools().
"""

from langchain_core.tools import tool
from mcp_client.bank_tools import BankToolClient
from agent_core.harness.registry import ToolRegistry

_client = BankToolClient()


@tool
async def diagnose_payment(payment_id: str) -> str:
    """诊断付款单问题。当客户报告付款超时、付款失败、付款状态异常时使用此工具。
    输入参数: payment_id - 付款单号，如 PAY20240101001"""
    result = await _client.diagnose_payment(payment_id)
    return str(result)


@tool
async def query_bank_status(bank_code: str) -> str:
    """查询银行系统状态。当需要了解某家银行的银企直联系统是否正常时使用。
    输入参数: bank_code - 银行代码，如 ICBC(工商银行)、CCB(建设银行)、BOC(中国银行)、ABC(农业银行)"""
    result = await _client.query_bank_status(bank_code)
    return str(result)


@tool
async def sync_payment_status(payment_id: str) -> str:
    """强制同步付款状态。当诊断发现付款单状态可能不是最新时，使用此工具从银行重新获取最新状态。
    输入参数: payment_id - 付款单号"""
    result = await _client.sync_payment_status(payment_id)
    return str(result)


@tool
async def resend_failed_payment(payment_id: str) -> str:
    """重发失败的付款请求。当付款因网络或临时故障失败时，使用此工具重新发送。
    输入参数: payment_id - 付款单号"""
    result = await _client.resend_failed_message(payment_id)
    return str(result)


@tool
async def get_payment_details(payment_id: str) -> str:
    """查询付款单详细信息。当需要了解付款单的金额、收付款方、银行等详情时使用。
    输入参数: payment_id - 付款单号"""
    result = await _client.get_payment_details(payment_id)
    return str(result)


@tool
async def analyze_logs(start_time: str, end_time: str, level: str, keyword: str = "") -> str:
    """分析系统日志。当需要查找某个时间段内的错误日志或特定日志时使用。
    输入参数:
    - start_time: 开始时间，格式如 2024-01-15 00:00:00
    - end_time: 结束时间
    - level: 日志级别 ERROR/WARN/INFO
    - keyword: 可选的搜索关键词"""
    result = await _client.analyze_logs(start_time, end_time, level, keyword or None)
    return str(result)


# All bank tools in one list
BANK_TOOLS = [
    diagnose_payment,
    query_bank_status,
    sync_payment_status,
    resend_failed_payment,
    get_payment_details,
    analyze_logs,
]


def register_bank_tools(registry: ToolRegistry) -> None:
    """Register all bank tools into the Harness registry."""
    registry.register_many(BANK_TOOLS)
