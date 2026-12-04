"""Audit standard Crossroads boards; no game state or assets are modified."""
import json
from pathlib import Path
from functools import lru_cache

ROOT = Path(__file__).resolve().parents[1]
BOARDS = ("woodland_brookside_quick", "woodland_woven_trail", "woodland_cedarwood_long")

def audit(board, catalogue):
    nodes = {n["id"]: n for n in board["nodes"]}
    @lru_cache(None)
    def distance(node):
        if node == board["finish"]:
            return 0
        return 1 + min(distance(n) for n in nodes[node]["next"])
    for fork in board["forks"]:
        for choice in fork["choices"]:
            node, steps, landings = choice["to"], 1, []
            seen = {fork["id"]}
            while True:
                if node in seen:
                    raise ValueError("Unexpected route cycle")
                seen.add(node)
                n = nodes[node]
                if n["kind"] == "event":
                    pool = n.get("eventPool", "all")
                    eligible = [e for e in catalogue["events"] if n["region"] in e["regions"] and pool in e.get("pools", ["all"]) and e["weight"] > 0]
                    total = sum(e["weight"] for e in eligible)
                    landings.append(dict(step=steps, region=n["region"], pool=pool,
                        immediate_roll_remainder_possible=steps <= 6,
                        outcome_weights={kind: sum(e["weight"] for e in eligible if e["effect"]["type"] == kind) for kind in ("advance","retreat","shield","prank")},
                        total_weight=total))
                if len(n.get("next", [])) != 1:
                    break
                node = n["next"][0]
                steps += 1
            yield dict(board=board["id"], fork=fork["id"], route=choice["label"], risk=choice["risk"],
                minimum_finish_distance=1+distance(choice["to"]), next_boundary=node,
                boundary_distance=steps, landing_events=landings)

def main():
    catalogue=json.loads((ROOT/"data/events/woven_events_v02.json").read_text(encoding="utf-8"))
    rows=[]
    for name in BOARDS:
        board=json.loads((ROOT/"data/boards"/(name+".json")).read_text(encoding="utf-8"))
        rows.extend(audit(board,catalogue))
    print(json.dumps(rows, indent=2, ensure_ascii=False))

if __name__=="__main__":
    main()
