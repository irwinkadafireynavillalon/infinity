import asyncio
import json
import time

class TaskEngine:
    def __init__(self, max_concurrent=3):
        self.semaphore = asyncio.Semaphore(max_concurrent)

    async def execute_job(self, task_id, payload):
        async with self.semaphore:
            start_time = time.time()
            proc = await asyncio.create_subprocess_shell(
                payload.get("cmd", "echo done"),
                stdout=asyncio.subprocess.PIPE,
                stderr=asyncio.subprocess.PIPE
            )
            stdout, stderr = await proc.communicate()
            duration = round(time.time() - start_time, 3)
            return {
                "id": task_id,
                "exit_code": proc.returncode,
                "output": stdout.decode().strip() or stderr.decode().strip(),
                "duration_seconds": duration
            }

async def main():
    queue = [
        {"id": "t1", "cmd": "whoami"},
        {"id": "t2", "cmd": "pwd"},
        {"id": "t3", "cmd": "date +%s"},
        {"id": "t4", "cmd": "ls -la | head -n 3"}
    ]
    engine = TaskEngine(max_concurrent=2)
    coros = [engine.execute_job(item["id"], item) for item in queue]
    results = await asyncio.gather(*coros)
    print(json.dumps(results, indent=2))

if __name__ == "__main__":
    asyncio.run(main())
