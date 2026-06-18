"""Main Agent workflow using LangGraph."""
from typing import TypedDict, Annotated, Sequence
from langchain_core.messages import BaseMessage, HumanMessage, AIMessage, SystemMessage
from langgraph.graph import StateGraph, END
from langgraph.prebuilt import ToolNode
from agent_core.tools.bank_tools import BANK_TOOLS
from agent_core.nodes.chat_node import create_llm

class AgentState(TypedDict):
    messages: Annotated[Sequence[BaseMessage], lambda x, y: list(x) + list(y)]
    should_use_tools: bool

SYSTEM_PROMPT = """You are AgentForge, an intelligent assistant specialized in enterprise banking operations (银企直联).
You can help diagnose payment issues, query bank status, analyze logs, and perform fixes.
When a user describes a payment problem, use your tools to investigate and resolve it.
Always respond in the same language as the user's query."""

def create_agent_workflow():
    llm = create_llm().bind_tools(BANK_TOOLS)
    
    async def agent_node(state: AgentState):
        messages = state["messages"]
        if not any(isinstance(m, SystemMessage) for m in messages):
            messages = [SystemMessage(content=SYSTEM_PROMPT)] + list(messages)
        response = await llm.ainvoke(messages)
        return {"messages": [response]}
    
    def should_continue(state: AgentState):
        last_msg = state["messages"][-1]
        if hasattr(last_msg, "tool_calls") and last_msg.tool_calls:
            return "tools"
        return END
    
    tool_node = ToolNode(BANK_TOOLS)
    
    workflow = StateGraph(AgentState)
    workflow.add_node("agent", agent_node)
    workflow.add_node("tools", tool_node)
    workflow.set_entry_point("agent")
    workflow.add_conditional_edges("agent", should_continue, {"tools": "tools", END: END})
    workflow.add_edge("tools", "agent")
    
    return workflow.compile()

agent_app = None

def get_agent():
    global agent_app
    if agent_app is None:
        agent_app = create_agent_workflow()
    return agent_app
