"""LangChain-compatible bank tools for Agent use."""
from langchain_core.tools import tool
from mcp_client.bank_tools import BankToolClient

_client = BankToolClient()

@tool
async def diagnose_payment(payment_id: str) -> str:
    """Diagnose a payment order that is timeout or has issues. Input: payment order ID."""
    result = await _client.diagnose_payment(payment_id)
    return str(result)

@tool
async def query_bank_status(bank_code: str) -> str:
    """Query the status of a bank's enterprise direct connection system. Input: bank code."""
    result = await _client.query_bank_status(bank_code)
    return str(result)

@tool
async def sync_payment_status(payment_id: str) -> str:
    """Force sync the latest payment status from bank. Input: payment order ID."""
    result = await _client.sync_payment_status(payment_id)
    return str(result)

@tool
async def resend_failed_message(payment_id: str) -> str:
    """Resend a failed payment request to the bank. Input: payment order ID."""
    result = await _client.resend_failed_message(payment_id)
    return str(result)

@tool
async def get_payment_details(payment_id: str) -> str:
    """Get detailed information of a payment order. Input: payment order ID."""
    result = await _client.get_payment_details(payment_id)
    return str(result)

BANK_TOOLS = [diagnose_payment, query_bank_status, sync_payment_status, resend_failed_message, get_payment_details]
