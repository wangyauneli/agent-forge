"""Bank enterprise direct connection tool wrappers."""
from .client import McpClient
from config.settings import get_settings

class BankToolClient:
    def __init__(self):
        settings = get_settings()
        self.client = McpClient(settings.mcp_bank_tool_url)
    
    async def diagnose_payment(self, payment_id: str) -> dict:
        return await self.client.call_tool("/mcp/tools/bank/diagnose/payment", {"paymentId": payment_id})
    
    async def query_bank_status(self, bank_code: str) -> dict:
        return await self.client.call_tool(f"/mcp/tools/bank/status/{bank_code}")
    
    async def analyze_logs(self, start_time: str, end_time: str, level: str, keyword: str = None) -> dict:
        params = {"startTime": start_time, "endTime": end_time, "level": level}
        if keyword:
            params["keyword"] = keyword
        return await self.client.call_tool("/mcp/tools/bank/logs/analyze", params)
    
    async def sync_payment_status(self, payment_id: str) -> dict:
        return await self.client.call_tool("/mcp/tools/bank/payment/sync", {"paymentId": payment_id})
    
    async def resend_failed_message(self, payment_id: str) -> dict:
        return await self.client.call_tool("/mcp/tools/bank/payment/retry", {"paymentId": payment_id})
    
    async def get_payment_details(self, payment_id: str) -> dict:
        return await self.client.call_tool(f"/mcp/tools/bank/payment/{payment_id}")
