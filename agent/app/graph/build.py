from functools import lru_cache

from langgraph.graph import END, START, StateGraph

from app.graph.state import AgentState
from app.nodes.echo import echo_node


def build_graph():
    graph = StateGraph(AgentState)
    graph.add_node("echo", echo_node)
    graph.add_edge(START, "echo")
    graph.add_edge("echo", END)
    return graph.compile()


@lru_cache
def get_graph():
    return build_graph()
