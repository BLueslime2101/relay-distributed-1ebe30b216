"""Simulate a bounded retry queue with deterministic exponential backoff."""


def analyze(rows, limit):
    details = []
    for row in rows:
        if row["state"] == "done":
            action, delay = "Archive", 0
        elif row["state"] == "invalid" or row["attempts"] >= limit:
            action, delay = "Quarantine", 0
        else:
            action = "Retry"
            delay = max(0, min(300, 2 ** row["attempts"]) - row["elapsed"])
        details.append(dict(task=row["id"], action=action, seconds=delay))
    details.sort(key=lambda row: (row["action"], row["seconds"], row["task"]))
    return dict(metric=sum(row["action"] == "Retry" for row in details), unit="retries", details=details,
                summary=f"Retry ceiling: {limit} attempts. Invalid inputs are quarantined. Times are relative to the last attempt.")
