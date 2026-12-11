from functools import lru_cache

from langgraph.graph import END, START, StateGraph

from app.graph.state import AgentState
from app.nodes.chitchat import chitchat_node
from app.nodes.clarify import clarify_node
from app.nodes.echo import echo_node
from app.nodes.intent import intent_node
from app.nodes.refuse import refuse_node
from app.nodes.route_stub import route_stub_node
from app.nodes.unknown import unknown_node


def route_from_entry(state: AgentState) -> str:
    return "echo" if state.get("probe_erp") else "classify"


def route_after_intent(state: AgentState) -> str:
    intent = state.get("intent") or "unknown"
    missing = state.get("missing_slots") or []
    confidence = state.get("confidence")
    if confidence is None:
        confidence = 1.0
    if intent == "refuse":
        return "do_refuse"
    if missing:
        return "do_clarify"
    if confidence < 0.5 and intent != "refuse":
        return "do_unknown"
    if intent == "chitchat":
        return "do_chitchat"
    if intent == "unknown":
        return "do_unknown"
    if intent == "clarify":
        return "do_clarify"
    return "route_stub"


async def entry_node(state: AgentState) -> dict:
    del state
    return {}


def build_graph():
    graph = StateGraph(AgentState)
    graph.add_node("entry", entry_node)
    graph.add_node("classify", intent_node)
    graph.add_node("do_refuse", refuse_node)
    graph.add_node("do_clarify", clarify_node)
    graph.add_node("do_chitchat", chitchat_node)
    graph.add_node("do_unknown", unknown_node)
    graph.add_node("route_stub", route_stub_node)
    graph.add_node("echo", echo_node)

    graph.add_edge(START, "entry")
    graph.add_conditional_edges(
        "entry",
        route_from_entry,
        {"echo": "echo", "classify": "classify"},
    )
    graph.add_conditional_edges(
        "classify",
        route_after_intent,
        {
            "do_refuse": "do_refuse",
            "do_clarify": "do_clarify",
            "do_chitchat": "do_chitchat",
            "do_unknown": "do_unknown",
            "route_stub": "route_stub",
        },
    )
    for node in ("do_refuse", "do_clarify", "do_chitchat", "do_unknown", "route_stub", "echo"):
        graph.add_edge(node, END)
    return graph.compile()


@lru_cache
def get_graph():
    return build_graph()


def reset_graph():
    get_graph.cache_clear()
