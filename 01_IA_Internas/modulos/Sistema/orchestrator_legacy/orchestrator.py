import yaml
import os
from typing import Any, Dict, List

class Orchestrator:
    """Simple extensible orchestrator for managing AI agents and tools.
    
    The orchestrator loads a YAML configuration that describes a list of
    *tasks*. Each task is a Python module path with a callable ``run``
    function. The orchestrator imports the module dynamically and executes
    ``run`` in the order defined.
    
    Example ``config.yaml``::
        tasks:
          - module: my_agents.agent_a
            class: AgentA
          - module: my_tools.tool_b
            function: execute
    
    The orchestrator will import ``my_agents.agent_a`` and instantiate
    ``AgentA`` (if a ``class`` key is provided) or call ``run``/``execute``
    directly.
    """

    def __init__(self, config_path: str = None):
        if config_path is None:
            # default location relative to this package
            config_path = os.path.join(os.path.dirname(__file__), "config.yaml")
        self.config_path = config_path
        self.config = self._load_config()
        self.tasks: List[Dict[str, Any]] = self.config.get("tasks", [])

    def _load_config(self) -> Dict[str, Any]:
        if not os.path.exists(self.config_path):
            raise FileNotFoundError(f"Config file not found: {self.config_path}")
        with open(self.config_path, "r", encoding="utf-8") as f:
            return yaml.safe_load(f) or {}

    def _import_module(self, module_path: str):
        import importlib
        return importlib.import_module(module_path)

    def _execute_task(self, task: Dict[str, Any]):
        module_path = task.get("module")
        if not module_path:
            raise ValueError("Task definition must include a 'module' key")
        module = self._import_module(module_path)
        # Prefer a callable defined by 'function' key, otherwise look for 'run'
        func_name = task.get("function") or task.get("class") or "run"
        if not hasattr(module, func_name):
            raise AttributeError(f"Module {module_path} has no attribute {func_name}")
        func = getattr(module, func_name)
        # If it's a class, instantiate and call its 'run' method if present
        if isinstance(func, type):
            instance = func()
            if hasattr(instance, "run"):
                return instance.run()
            else:
                raise AttributeError(f"Class {func_name} in {module_path} has no 'run' method")
        # Otherwise assume it's a callable function
        return func()

    def run_all(self):
        """Execute all tasks defined in the configuration in order.
        Any exception from a task will stop the orchestration and be raised.
        """
        for idx, task in enumerate(self.tasks, start=1):
            print(f"[Orchestrator] Running task {idx}/{len(self.tasks)}: {task.get('module')}")
            self._execute_task(task)
        print("[Orchestrator] All tasks completed.")

if __name__ == "__main__":
    # Simple CLI entry point for manual testing
    orch = Orchestrator()
    orch.run_all()
