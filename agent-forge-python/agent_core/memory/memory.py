"""Conversation memory management using Redis."""
import json
import redis.asyncio as redis
from config.settings import get_settings

class ConversationMemory:
    def __init__(self):
        settings = get_settings()
        self.redis = redis.Redis(host=settings.redis_host, port=settings.redis_port, db=settings.redis_db)
        self.ttl = 3600 * 24  # 24 hours
    
    async def add_message(self, conversation_id: str, role: str, content: str):
        key = f"chat:{conversation_id}:messages"
        message = json.dumps({"role": role, "content": content})
        await self.redis.rpush(key, message)
        await self.redis.expire(key, self.ttl)
    
    async def get_messages(self, conversation_id: str, limit: int = 20) -> list[dict]:
        key = f"chat:{conversation_id}:messages"
        messages = await self.redis.lrange(key, -limit, -1)
        return [json.loads(m) for m in messages]
    
    async def clear(self, conversation_id: str):
        key = f"chat:{conversation_id}:messages"
        await self.redis.delete(key)
    
    async def close(self):
        await self.redis.close()
